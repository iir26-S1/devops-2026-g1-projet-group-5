import hashlib
import json
from typing import Any

import numpy as np
from fastapi import HTTPException

import resources
from model_provenance import ModelProvenance, build_provenance
from recommendation_features import FeatureConstructionError, SkillLevel, build_feature_vector
from schemas import CourseRecommendation, LearningPathRequest, LearningPathResponse

def _catalog_skill_names(course: dict[str, Any]) -> list[str]:
    """Competency names the catalog declares for a course, in catalog order."""

    raw = str(course.get("target_skills") or "")
    names: list[str] = []
    for part in raw.split(";"):
        name = part.strip()
        if name and name not in names:
            names.append(name)
    return names


def _provenance_record() -> dict[str, str]:
    """Live provenance for this response, derived from the active session and artifact."""

    provenance: ModelProvenance = build_provenance(
        session_active=resources.onnx_session is not None,
        artifact_path=resources.MODEL_ONNX_PATH,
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

    if resources.redis_client is None:
        return None
    try:
        cached_json = await resources.redis_client.get(cache_key)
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


async def recommend_learning_path(request: LearningPathRequest) -> LearningPathResponse:
    if not request.prioritySkills:
        return _empty_path(request.learnerId)

    # Cache identity must cover the whole profile. `prioritySkills` alone is not enough:
    # `learnerSkills` changes `prerequisite_met`, so two learners with identical priority
    # levels but different prior skills must not share an entry.
    skills_signature = ",".join(
        f"{s.skillId}:{s.skillName}:{s.currentLevel}:{s.targetLevel}"
        for s in sorted(request.prioritySkills, key=lambda s: s.skillId)
    )
    learner_signature = ",".join(str(sid) for sid in sorted(set(request.learnerSkills)))
    if resources.onnx_session is None or not resources.MODEL_ONNX_PATH.is_file():
        raise HTTPException(status_code=503, detail="Recommendation model is unavailable.")
    model_digest = hashlib.sha256(resources.MODEL_ONNX_PATH.read_bytes()).hexdigest()
    catalog_digest = hashlib.sha256(
        json.dumps(resources.cached_catalog, sort_keys=True, separators=(",", ":")).encode("utf-8")
    ).hexdigest()
    cache_key = (
        f"recs:{request.learnerId}:{skills_signature}:"
        f"learner[{learner_signature}]:{request.maxRecommendations}:{model_digest}:{catalog_digest}:v4"
    )

    if resources.redis_client is not None:
        cached = await _read_cached_path(cache_key)
        if cached is not None:
            return cached

    learner_skill_names = {
        name.strip() for name in request.learnerSkills
    }

    candidate_courses: list[tuple[dict[str, Any], int, list[float]]] = []

    for course in resources.cached_catalog:
        course_skills = {
            name.strip().lower()
            for name in str(course.get("target_skills", "")).split(";")
            if name.strip()
        }

        matched = next(
            (
                s for s in request.prioritySkills
                if s.skillName.strip().lower() in course_skills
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

    if resources.onnx_session is None:
        raise HTTPException(
            status_code=503,
            detail="Recommendation model is unavailable; recommendations cannot be produced.",
        )

    feats_matrix = np.array([c[2] for c in candidate_courses], dtype=np.float32)
    outputs = resources.onnx_session.run(None, {resources.onnx_input_name: feats_matrix})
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
            targetSkills=_catalog_skill_names(course),
        ))

    scored_courses.sort(key=lambda x: x.confidenceScore, reverse=True)
    recommendations = scored_courses[: request.maxRecommendations]

    response = LearningPathResponse(
        learnerId=request.learnerId,
        recommendations=recommendations,
        **_provenance_record(),
    )

    if resources.redis_client is not None:
        try:
            await resources.redis_client.setex(cache_key, 3600, response.model_dump_json())
        except Exception:
            pass

    return response
