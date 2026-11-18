import csv
import json
import os
from contextlib import asynccontextmanager
from pathlib import Path
from typing import Any, AsyncGenerator

import numpy as np
import onnxruntime as ort
import redis.asyncio as aioredis
from fastapi import FastAPI, HTTPException
from pydantic import BaseModel, Field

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

DIFFICULTY_MAP = {"BEGINNER": 1.0, "INTERMEDIATE": 2.0, "ADVANCED": 3.0}
BLOOM_MAP = {
    "L1_REMEMBER": 1.0,
    "L2_UNDERSTAND": 2.0,
    "L3_APPLY": 3.0,
    "L4_ANALYZE": 4.0,
    "L5_EVALUATE": 5.0,
}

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


class LearningPathRequest(BaseModel):
    learnerId: int
    prioritySkillIds: list[int]
    maxRecommendations: int = 5


class CourseRecommendation(BaseModel):
    courseId: str
    title: str
    targetSkillId: int
    estimatedHours: int
    difficulty: str
    confidenceScore: float


class LearningPathResponse(BaseModel):
    learnerId: int
    recommendations: list[CourseRecommendation]


@app.get("/api/v1/health", response_model=HealthStatus)
async def check_health() -> HealthStatus:
    if redis_client is not None:
        try:
            await redis_client.ping()
        except Exception:
            pass
    return HealthStatus(status="healthy", modelVersion="v1.0.0")


@app.post("/api/v1/predict-gaps", response_model=GapPredictionResponse)
async def predict_skill_gaps(request: GapPredictionRequest) -> GapPredictionResponse:
    cache_key = f"gaps:{request.learnerId}:{request.targetJobId}"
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
        except Exception:
            pass

    return response


@app.post("/api/v1/recommend-learning-path", response_model=LearningPathResponse)
async def recommend_learning_path(request: LearningPathRequest) -> LearningPathResponse:
    if not request.prioritySkillIds:
        return LearningPathResponse(learnerId=request.learnerId, recommendations=[])

    sorted_skills = ",".join(str(s) for s in sorted(request.prioritySkillIds))
    cache_key = f"recs:{request.learnerId}:{sorted_skills}:{request.maxRecommendations}"

    if redis_client is not None:
        try:
            cached_json = await redis_client.get(cache_key)
            if cached_json is not None:
                return LearningPathResponse(**json.loads(cached_json))
        except Exception:
            pass

    target_skill_names = {SKILL_ID_TO_NAME.get(sid, "").lower(): sid for sid in request.prioritySkillIds}
    candidate_courses: list[tuple[dict[str, Any], int, list[float]]] = []

    for course in cached_catalog:
        course_skills = [s.strip().lower() for s in course.get("target_skills", "").split(";") if s.strip()]
        matched_sid: int | None = None
        for s in course_skills:
            if s in target_skill_names:
                matched_sid = target_skill_names[s]
                break

        if matched_sid is None:
            continue

        cur = 2.0
        tgt = 4.0
        deficit = 2.0
        diff = DIFFICULTY_MAP.get(course.get("difficulty", "INTERMEDIATE"), 2.0)
        bloom = BLOOM_MAP.get(course.get("bloom_level", "L2_UNDERSTAND"), 2.0)
        prereq = 1.0 if course.get("prerequisite_level") != "ADVANCED" else 0.0

        gap = abs(cur - diff)
        ratio = bloom / max(1.0, deficit)
        feat = [cur, tgt, deficit, diff, bloom, prereq, gap, ratio]

        candidate_courses.append((course, matched_sid, feat))

    if not candidate_courses:
        return LearningPathResponse(learnerId=request.learnerId, recommendations=[])

    if onnx_session is not None:
        feats_matrix = np.array([c[2] for c in candidate_courses], dtype=np.float32)
        outputs = onnx_session.run(None, {onnx_input_name: feats_matrix})
        probs_list = outputs[1]
        scores = [float(p.get(1, 0.5)) for p in probs_list]
    else:
        scores = [0.85 - (abs(c[2][3] - 2.0) * 0.2) for c in candidate_courses]

    scored_courses: list[CourseRecommendation] = []
    for idx, (course, sid, _) in enumerate(candidate_courses):
        scored_courses.append(CourseRecommendation(
            courseId=str(course.get("id")),
            title=course.get("title", ""),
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
    )

    if redis_client is not None:
        try:
            await redis_client.setex(cache_key, 3600, response.model_dump_json())
        except Exception:
            pass

    return response
