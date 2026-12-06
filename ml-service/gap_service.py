import hashlib
import json
import logging

from fastapi import HTTPException

import resources
from model_provenance import build_provenance
from schemas import GapPredictionRequest, GapPredictionResponse, HealthStatus, PriorityGapItem

logger = logging.getLogger(__name__)

async def check_health() -> HealthStatus:
    if resources.redis_client is not None:
        try:
            await resources.redis_client.ping()
        except Exception:
            logger.exception("Redis health check failed")
    provenance = build_provenance(session_active=resources.onnx_session is not None, artifact_path=resources.MODEL_ONNX_PATH)
    status = "healthy" if resources.onnx_session is not None else "unhealthy"
    return HealthStatus(status=status, modelVersion=provenance.model_version)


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
    if resources.redis_client is not None:
        try:
            cached_data = await resources.redis_client.get(cache_key)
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

        name = assessment.skillName or resources.SKILL_ID_TO_NAME.get(assessment.skillId, f"Skill {assessment.skillId}")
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

    if resources.redis_client is not None:
        try:
            await resources.redis_client.setex(cache_key, 3600, response.model_dump_json())
        except Exception as error:
            raise HTTPException(
                status_code=503,
                detail=f"Recommendation computed but could not be cached: {error}",
            ) from error

    return response


