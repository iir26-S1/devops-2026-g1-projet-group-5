import csv
import hashlib
import json
import logging
import os
from contextlib import asynccontextmanager
from pathlib import Path
from typing import Any, AsyncGenerator

import numpy as np
import onnxruntime as ort
import redis.asyncio as aioredis
from fastapi import FastAPI, HTTPException
from pydantic import BaseModel, Field, model_validator

from recommendation_features import (
    BLOOM_MAP,
    DIFFICULTY_MAP,
    MAX_LEVEL,
    MIN_LEVEL,
    FeatureConstructionError,
    SkillLevel,
    build_feature_vector,
)
from model_provenance import ModelProvenance, build_provenance

logger = logging.getLogger(__name__)

REDIS_URL = os.getenv("REDIS_URL", "redis://localhost:6379/0")
BASE_DIR = Path(__file__).resolve().parent
CATALOG_PATH = BASE_DIR.parent / "datasets" / "enriched_catalog.csv"
MODEL_ONNX_PATH = BASE_DIR / "model.onnx"

SKILL_ID_TO_NAME: dict[int, str] = {
    1: "Docker",
    2: "Kubernetes",
    3: "CI/CD Pipelines",
    4: "Linux Administration",
    5: "Terraform",
    6: "Cloud Infrastructure",
    7: "Networking & Security",
    8: "Microservices Architecture",
    9: "Cost Optimization",
    10: "Java / Spring Boot",
    11: "Angular / TypeScript",
    12: "Relational Databases / SQL",
    13: "REST API Design",
    14: "Git & Testing",
}

SKILL_NAME_TO_ID: dict[str, int] = {v.lower(): k for k, v in SKILL_ID_TO_NAME.items()}


redis_client: aioredis.Redis | None = None
onnx_session: ort.InferenceSession | None = None
onnx_input_name: str = "float_input"
cached_catalog: list[dict[str, Any]] = []


def init_resources() -> None:
    global onnx_session, onnx_input_name, cached_catalog
    if onnx_session is None and MODEL_ONNX_PATH.exists():
        try:
            onnx_session = ort.InferenceSession(str(MODEL_ONNX_PATH))
            onnx_input_name = onnx_session.get_inputs()[0].name
        except Exception:
            logger.exception("Failed to load ONNX recommendation model from %s", MODEL_ONNX_PATH)
            onnx_session = None

    if not cached_catalog and CATALOG_PATH.exists():
        with CATALOG_PATH.open("r", encoding="utf-8") as f:
            cached_catalog = list(csv.DictReader(f))


init_resources()


@asynccontextmanager
async def lifespan(app: FastAPI) -> AsyncGenerator[None, None]:
    global redis_client
    init_resources()
    try:
        redis_client = aioredis.from_url(REDIS_URL, decode_responses=True)
    except Exception:
        redis_client = None

    yield

    if redis_client is not None:
        try:
            await redis_client.aclose()
        except Exception:
            pass


app = FastAPI(
    title="SkillGap ML Service",
    description="Machine learning service for skill gap prediction and learning recommendations",
    version="1.0.0",
    lifespan=lifespan,
)


class HealthStatus(BaseModel):
    status: str
    modelVersion: str


class SkillInput(BaseModel):
    skillId: int
    skillName: str | None = None
    currentScore: float = Field(..., ge=0.0, le=100.0)
    requiredScore: float = Field(..., ge=0.0, le=100.0)


class PriorityGapItem(BaseModel):
    skillId: int
    skillName: str
    severity: str
    gapScore: float


class GapPredictionRequest(BaseModel):
    learnerId: int
    targetJobId: int
    skillAssessments: list[SkillInput]


class GapPredictionResponse(BaseModel):
    learnerId: int
    targetJobId: int
    overallReadinessIndex: float
    priorityGaps: list[PriorityGapItem]


class SkillLevelInput(BaseModel):
    """A priority competency with the learner's measured and target levels (1-5)."""

    skillId: int = Field(..., gt=0)
    currentLevel: int = Field(..., ge=MIN_LEVEL, le=MAX_LEVEL)
    targetLevel: int = Field(..., ge=MIN_LEVEL, le=MAX_LEVEL)


class LearningPathRequest(BaseModel):
    learnerId: int = Field(..., gt=0)
    prioritySkills: list[SkillLevelInput] = Field(
        ...,
        description=(
            "Priority competencies with measured and target levels. Required: a "
            "recommendation cannot be produced without knowing the learner's profile."
        ),
    )
    learnerSkills: list[int] = Field(
        ...,
        description=(
            "Skill ids the learner already holds. Required and explicit: an empty list "
            "means the learner holds none, which is different from not knowing. Omitting "
            "it is rejected because prerequisite_met would otherwise be fabricated."
        ),
    )
    maxRecommendations: int = Field(default=5, ge=1, le=50)

    @model_validator(mode="after")
    def validate_skills(self) -> "LearningPathRequest":
        seen: set[int] = set()
        duplicates: list[int] = []
        for entry in self.prioritySkills:
            if entry.skillId in seen:
                duplicates.append(entry.skillId)
            seen.add(entry.skillId)
            if entry.currentLevel > entry.targetLevel:
                raise ValueError(
                    f"Skill {entry.skillId}: currentLevel {entry.currentLevel} cannot exceed "
                    f"targetLevel {entry.targetLevel}"
                )
        if duplicates:
            raise ValueError(f"Duplicate priority skills: {sorted(set(duplicates))}")

        unknown = sorted(sid for sid in seen if sid not in SKILL_ID_TO_NAME)
        if unknown:
            raise ValueError(f"Unknown skill ids: {unknown}")

        unknown_learner = sorted(sid for sid in self.learnerSkills if sid not in SKILL_ID_TO_NAME)
        if unknown_learner:
            raise ValueError(f"Unknown learner skill ids: {unknown_learner}")

        return self


class CourseRecommendation(BaseModel):
    courseId: str
    title: str
    provider: str
    targetSkillId: int
    estimatedHours: int
    difficulty: str
    confidenceScore: float


class LearningPathResponse(BaseModel):
    learnerId: int
    recommendationSource: str
    modelStatus: str
    modelVersion: str
    recommendations: list[CourseRecommendation]


@app.get("/api/v1/health", response_model=HealthStatus)
async def check_health() -> HealthStatus:
    if redis_client is not None:
        try:
            await redis_client.ping()
        except Exception:
            logger.exception("Redis health check failed")
    provenance = build_provenance(session_active=onnx_session is not None, artifact_path=MODEL_ONNX_PATH)
    status = "healthy" if onnx_session is not None else "unhealthy"
    return HealthStatus(status=status, modelVersion=provenance.model_version)


@app.post("/api/v1/predict-gaps", response_model=GapPredictionResponse)
async def predict_skill_gaps(request: GapPredictionRequest) -> GapPredictionResponse:
    assessment_signature = json.dumps(
        [
            assessment.model_dump(mode="json")
            for assessment in sorted(request.skillAssessments, key=lambda item: item.skillId)
        ],
        sort_keys=True,
        separators=(",", ":"),
    )
    assessment_hash = hashlib.sha256(assessment_signature.encode("utf-8")).hexdigest()[:16]
    cache_key = f"gaps:{request.learnerId}:{request.targetJobId}:{assessment_hash}:v2"
    if redis_client is not None:
        try:
            cached_data = await redis_client.get(cache_key)
            if cached_data is not None:
                return GapPredictionResponse(**json.loads(cached_data))
        except Exception:
            pass

    priority_gaps: list[PriorityGapItem] = []
    total_acquired = 0.0
    total_required = 0.0

    for assessment in request.skillAssessments:
        gap = max(0.0, assessment.requiredScore - assessment.currentScore)
        total_acquired += min(assessment.currentScore, assessment.requiredScore)
        total_required += assessment.requiredScore

        if gap >= 30.0 or (assessment.requiredScore >= 75.0 and gap >= 20.0):
            severity = "CRITICAL"
        elif gap >= 15.0:
            severity = "MODERATE"
        else:
            severity = "LOW"

        name = assessment.skillName or SKILL_ID_TO_NAME.get(assessment.skillId, f"Skill {assessment.skillId}")
        priority_gaps.append(PriorityGapItem(
            skillId=assessment.skillId,
            skillName=name,
            severity=severity,
            gapScore=round(gap, 2),
        ))

    priority_gaps.sort(key=lambda x: x.gapScore, reverse=True)
    overall_readiness = round(total_acquired / max(1.0, total_required), 4)

    response = GapPredictionResponse(
        learnerId=request.learnerId,
        targetJobId=request.targetJobId,
        overallReadinessIndex=min(1.0, max(0.0, overall_readiness)),
        priorityGaps=priority_gaps,
    )

    if redis_client is not None:
        try:
            await redis_client.setex(cache_key, 3600, response.model_dump_json())
        except Exception as error:
            raise HTTPException(
                status_code=503,
                detail=f"Recommendation computed but could not be cached: {error}",
            ) from error

    return response


def _provenance_record() -> dict[str, str]:
    """Live provenance for this response, derived from the active session and artifact."""

    provenance: ModelProvenance = build_provenance(
        session_active=onnx_session is not None,
        artifact_path=MODEL_ONNX_PATH,
    )
    return provenance.to_record()


def _empty_path(learner_id: int) -> LearningPathResponse:
    """Return an empty path that still carries honest provenance."""

    return LearningPathResponse(
        learnerId=learner_id,
        recommendations=[],
        **_provenance_record(),
    )


async def _read_cached_path(cache_key: str) -> LearningPathResponse | None:
    """Read a cached recommendations payload, reporting corruption instead of ignoring it."""

    if redis_client is None:
        return None
    try:
        cached_json = await redis_client.get(cache_key)
    except Exception as error:
        raise HTTPException(
            status_code=503,
            detail=f"Recommendation cache is unavailable: {error}",
        ) from error

    if cached_json is None:
        return None
    try:
        return LearningPathResponse(**json.loads(cached_json))
    except (ValueError, TypeError) as error:
        raise HTTPException(
            status_code=500,
            detail=f"Cached recommendation payload is corrupt for key {cache_key}: {error}",
        ) from error


@app.post("/api/v1/recommend-learning-path", response_model=LearningPathResponse)
async def recommend_learning_path(request: LearningPathRequest) -> LearningPathResponse:
    if not request.prioritySkills:
        return _empty_path(request.learnerId)

    # Cache identity must cover the whole profile. `prioritySkills` alone is not enough:
    # `learnerSkills` changes `prerequisite_met`, so two learners with identical priority
    # levels but different prior skills must not share an entry.
    skills_signature = ",".join(
        f"{s.skillId}:{s.currentLevel}:{s.targetLevel}"
        for s in sorted(request.prioritySkills, key=lambda s: s.skillId)
    )
    learner_signature = ",".join(str(sid) for sid in sorted(set(request.learnerSkills)))
    if onnx_session is None or not MODEL_ONNX_PATH.is_file():
        raise HTTPException(status_code=503, detail="Recommendation model is unavailable.")
    model_digest = hashlib.sha256(MODEL_ONNX_PATH.read_bytes()).hexdigest()
    catalog_digest = hashlib.sha256(
        json.dumps(cached_catalog, sort_keys=True, separators=(",", ":")).encode("utf-8")
    ).hexdigest()
    cache_key = (
        f"recs:{request.learnerId}:{skills_signature}:"
        f"learner[{learner_signature}]:{request.maxRecommendations}:{model_digest}:{catalog_digest}:v4"
    )

    if redis_client is not None:
        cached = await _read_cached_path(cache_key)
        if cached is not None:
            return cached

    learner_skill_names = {
        SKILL_ID_TO_NAME[sid] for sid in request.learnerSkills if sid in SKILL_ID_TO_NAME
    }

    candidate_courses: list[tuple[dict[str, Any], int, list[float]]] = []

    for course in cached_catalog:
        course_skills = {
            name.strip().lower()
            for name in str(course.get("target_skills", "")).split(";")
            if name.strip()
        }

        matched = next(
            (
                s for s in request.prioritySkills
                if SKILL_ID_TO_NAME[s.skillId].lower() in course_skills
            ),
            None,
        )
        if matched is None:
            continue

        try:
            feature = build_feature_vector(
                SkillLevel(
                    skill_id=matched.skillId,
                    current_level=matched.currentLevel,
                    target_level=matched.targetLevel,
                ),
                course,
                learner_skill_names,
            )
        except FeatureConstructionError as error:
            raise HTTPException(status_code=422, detail=str(error)) from error

        candidate_courses.append((course, matched.skillId, feature))

    if not candidate_courses:
        return _empty_path(request.learnerId)

    if onnx_session is None:
        raise HTTPException(
            status_code=503,
            detail="Recommendation model is unavailable; recommendations cannot be produced.",
        )

    feats_matrix = np.array([c[2] for c in candidate_courses], dtype=np.float32)
    outputs = onnx_session.run(None, {onnx_input_name: feats_matrix})
    probs_list = outputs[1]
    scores = [float(p.get(1, 0.0)) for p in probs_list]

    scored_courses: list[CourseRecommendation] = []
    for idx, (course, sid, _) in enumerate(candidate_courses):
        provider = str(course.get("provider") or "").strip()
        if not provider:
            raise HTTPException(
                status_code=500,
                detail=(
                    f"Course {course.get('id')} has no provider in the catalog; "
                    "a recommendation cannot be returned without its provider."
                ),
            )

        scored_courses.append(CourseRecommendation(
            courseId=str(course.get("id")),
            title=course.get("title", ""),
            provider=provider,
            targetSkillId=sid,
            estimatedHours=int(course.get("estimated_hours", 10)),
            difficulty=course.get("difficulty", "INTERMEDIATE"),
            confidenceScore=round(scores[idx], 4),
        ))

    scored_courses.sort(key=lambda x: x.confidenceScore, reverse=True)
    recommendations = scored_courses[: request.maxRecommendations]

    response = LearningPathResponse(
        learnerId=request.learnerId,
        recommendations=recommendations,
        **_provenance_record(),
    )

    if redis_client is not None:
        try:
            await redis_client.setex(cache_key, 3600, response.model_dump_json())
        except Exception:
            pass

    return response
