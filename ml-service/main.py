import logging
import os
import asyncio
from contextlib import asynccontextmanager
from datetime import datetime, timezone
from typing import AsyncGenerator

from fastapi import FastAPI
from redis import asyncio as aioredis

from skillgap_ml.cache import GAP_CACHE_TTL_SECONDS, PATH_CACHE_TTL_SECONDS, InferenceCache
from skillgap_ml.gap_analysis import MODEL_VERSION, Assessment, compute_gaps, readiness_index
from skillgap_ml.relevance_model import CandidateSkill, RelevanceModel, ResourceCandidate
from skillgap_ml.schemas import (
    GapPredictionRequest,
    GapPredictionResponse,
    HealthStatus,
    LearningPathRequest,
    LearningPathResponse,
    ModuleRecommendation,
    PriorityGapResponse,
    SkillAssessment,
)

logging.basicConfig(level=logging.INFO)
logger = logging.getLogger(__name__)

REDIS_URL = os.getenv("REDIS_URL", "redis://localhost:6379/0")

inference_cache = InferenceCache()


@asynccontextmanager
async def lifespan(app: FastAPI) -> AsyncGenerator[None, None]:
    try:
        client = aioredis.from_url(
            REDIS_URL,
            decode_responses=True,
            socket_connect_timeout=1,
            socket_timeout=1,
        )
        await asyncio.wait_for(client.ping(), timeout=2)
        inference_cache.client = client
        logger.info("Connected to inference cache at %s", REDIS_URL)
    except Exception as error:
        inference_cache.client = None
        logger.warning("Inference cache unavailable (%s); serving uncached responses", error)
    yield
    if inference_cache.client is not None:
        await inference_cache.client.aclose()


app = FastAPI(
    title="SkillGap ML Service",
    description="Machine learning service for skill gap prediction and learning recommendations",
    version="1.1.0",
    lifespan=lifespan,
)


def _to_candidates(request: LearningPathRequest) -> list[ResourceCandidate]:
    return [
        ResourceCandidate(
            resource_id=item.resourceId,
            title=item.title,
            provider=item.provider,
            url=item.url,
            description=item.description,
            resource_type=item.type,
            difficulty=item.difficulty,
            language=item.language,
            access_type=item.accessType,
            estimated_hours=item.estimatedHours,
            skills=tuple(
                CandidateSkill(skill_id=skill.skillId, name=skill.name) for skill in item.skills
            ),
        )
        for item in request.resourceCandidates
    ]


def _to_assessments(request: GapPredictionRequest) -> list[Assessment]:
    return [
        Assessment(
            skill_id=item.skillId,
            skill_name=item.skillName,
            current_level=item.currentLevel,
            target_level=item.targetLevel,
        )
        for item in request.skillAssessments
    ]


def _gap_assessments(request: LearningPathRequest) -> list[Assessment]:
    return [
        Assessment(
            skill_id=item.skillId,
            skill_name=item.skillName,
            current_level=item.currentLevel,
            target_level=item.targetLevel,
        )
        for item in request.priorityGaps
    ]


@app.get("/api/v1/health", response_model=HealthStatus)
async def check_health() -> HealthStatus:
    return HealthStatus(status="healthy", modelVersion=MODEL_VERSION)


@app.post("/api/v1/predict-gaps", response_model=GapPredictionResponse)
async def predict_gaps(request: GapPredictionRequest) -> GapPredictionResponse:
    cache_payload = [
        {"skillId": item.skillId, "currentLevel": item.currentLevel, "targetLevel": item.targetLevel}
        for item in request.skillAssessments
    ]
    key = inference_cache.gaps_key(request.targetJobId, cache_payload, MODEL_VERSION)

    cached = await inference_cache.get(key)
    if cached is not None:
        return GapPredictionResponse.model_validate_json(cached)

    assessments = _to_assessments(request)
    gaps = compute_gaps(assessments)
    response = GapPredictionResponse(
        learnerId=request.learnerId,
        targetJobId=request.targetJobId,
        overallReadinessIndex=readiness_index(assessments),
        priorityGaps=[
            PriorityGapResponse(
                skillId=gap.skill_id,
                skillName=gap.skill_name,
                currentLevel=gap.current_level,
                targetLevel=gap.target_level,
                deficit=gap.deficit,
                severity=gap.severity,
                gapScore=gap.gap_score,
            )
            for gap in gaps
        ],
    )
    await inference_cache.set(key, response.model_dump_json(), GAP_CACHE_TTL_SECONDS)
    return response


@app.post("/api/v1/recommend-learning-path", response_model=LearningPathResponse)
async def recommend_learning_path(request: LearningPathRequest) -> LearningPathResponse:
    model = RelevanceModel(_to_candidates(request))
    gaps = compute_gaps(_gap_assessments(request))
    ranked = model.rank(gaps, request.maxRecommendations)

    response = LearningPathResponse(
        learnerId=request.learnerId,
        targetJobId=request.targetJobId,
        recommendationSource="ML_MODEL",
        modelStatus="ONLINE",
        modelVersion=model.version,
        modelArtifactFingerprint=model.fingerprint,
        generatedAt=datetime.now(timezone.utc),
        recommendations=[
            ModuleRecommendation(
                resourceId=module.resource.resource_id,
                title=module.resource.title,
                provider=module.resource.provider,
                url=module.resource.url,
                resourceType=module.resource.resource_type,
                difficulty=module.resource.difficulty,
                language=module.resource.language,
                accessType=module.resource.access_type,
                targetSkillId=module.target_skill_id,
                targetSkillName=module.target_skill_name,
                estimatedHours=module.resource.estimated_hours,
                relevanceScore=module.relevance_score,
                confidenceScore=module.confidence_score,
                justification=module.justification,
            )
            for module in ranked
        ],
    )

    key = inference_cache.path_key(
        request.targetJobId,
        [item.skillId for item in request.priorityGaps],
        request.maxRecommendations,
        model.version,
    )
    await inference_cache.set(key, response.model_dump_json(), PATH_CACHE_TTL_SECONDS)
    return response