"""Recommendation endpoint: real levels, real features, profile-aware caching.

The model may legitimately return identical scores for different profiles, so these tests
assert the feature vectors that are handed to the model rather than the resulting scores.
"""

from __future__ import annotations

import json
from typing import Any

import numpy as np
import pytest
from fastapi.testclient import TestClient

import resources as main
from main import app
from recommendation_features import FEATURE_NAMES, SkillLevel, build_feature_vector
from service import _catalog_skill_names

client = TestClient(app)

ENDPOINT = "/api/v1/recommend-learning-path"


@pytest.fixture()
def captured_features(monkeypatch) -> list[np.ndarray]:
    """Capture the exact feature matrix passed to the ONNX session."""

    captured: list[np.ndarray] = []
    original = main.onnx_session

    class SpySession:
        def run(self, _outputs: Any, feeds: dict[str, np.ndarray]):
            captured.append(np.asarray(feeds[main.onnx_input_name]).copy())
            return original.run(None, feeds)

    monkeypatch.setattr(main, "onnx_session", SpySession())
    return captured


def _payload(**overrides: Any) -> dict[str, Any]:
    base = {
        "learnerId": 101,
        "prioritySkills": [
            {"skillId": 1, "skillName": "Docker", "currentLevel": 2, "targetLevel": 4},
        ],
        # Always explicit: omitting learnerSkills is rejected by the contract.
        "learnerSkills": [],
        "maxRecommendations": 3,
    }
    base.update(overrides)
    return base


# --- feature contract -----------------------------------------------------------------


def test_feature_names_match_training_order() -> None:
    """Order and meaning must match mlops/training/train_recommender.py exactly."""

    assert FEATURE_NAMES == (
        "current_level",
        "target_level",
        "deficit",
        "difficulty_num",
        "bloom_num",
        "prerequisite_met",
        "level_diff_gap",
        "bloom_deficit_ratio",
    )


def test_feature_vector_uses_request_levels() -> None:
    course = {
        "id": 1,
        "difficulty": "INTERMEDIATE",
        "bloom_level": "L3_APPLY",
        "prerequisite_skills": "NONE",
    }
    skill = SkillLevel(skill_id=1, current_level=2, target_level=5)

    features = build_feature_vector(skill, course, learner_skills=set())

    assert features == [2.0, 5.0, 3.0, 2.0, 3.0, 1.0, 0.0, 1.0]
    assert len(features) == len(FEATURE_NAMES)


def test_different_profiles_produce_different_feature_vectors() -> None:
    course = {
        "id": 1,
        "difficulty": "BEGINNER",
        "bloom_level": "L2_UNDERSTAND",
        "prerequisite_skills": "NONE",
    }

    a = build_feature_vector(SkillLevel(1, 1, 5), course, learner_skills=set())
    b = build_feature_vector(SkillLevel(1, 4, 5), course, learner_skills=set())

    assert a[:3] == [1.0, 5.0, 4.0]
    assert b[:3] == [4.0, 5.0, 1.0]
    assert a != b


def test_ratio_denominator_never_divides_by_zero() -> None:
    course = {
        "id": 1,
        "difficulty": "ADVANCED",
        "bloom_level": "L5_EVALUATE",
        "prerequisite_skills": "NONE",
    }
    features = build_feature_vector(SkillLevel(1, 5, 5), course, learner_skills=set())

    assert features[FEATURE_NAMES.index("deficit")] == 0.0
    assert features[FEATURE_NAMES.index("bloom_deficit_ratio")] == 5.0


def test_prerequisite_met_uses_learner_skills() -> None:
    course = {
        "id": 1,
        "difficulty": "INTERMEDIATE",
        "bloom_level": "L3_APPLY",
        "prerequisite_skills": "Linux Administration;Git & Testing",
    }
    met = build_feature_vector(SkillLevel(1, 2, 4), course, {"Git & Testing"})
    unmet = build_feature_vector(SkillLevel(1, 2, 4), course, {"Docker"})

    assert met[FEATURE_NAMES.index("prerequisite_met")] == 1.0
    assert unmet[FEATURE_NAMES.index("prerequisite_met")] == 0.0


def test_missing_prerequisites_are_met_by_definition() -> None:
    course = {
        "id": 1,
        "difficulty": "BEGINNER",
        "bloom_level": "L1_REMEMBER",
        "prerequisite_skills": "NONE",
    }
    features = build_feature_vector(SkillLevel(1, 1, 2), course, learner_skills=set())
    assert features[FEATURE_NAMES.index("prerequisite_met")] == 1.0


@pytest.mark.parametrize(
    "course",
    [
        {"id": 9, "difficulty": "EXPERT", "bloom_level": "L3_APPLY", "prerequisite_skills": "NONE"},
        {"id": 9, "difficulty": "BEGINNER", "bloom_level": "L9_UNKNOWN", "prerequisite_skills": "NONE"},
    ],
)
def test_unsupported_catalog_metadata_is_rejected(course: dict[str, Any]) -> None:
    """A silent default would feed the model a value it was never trained on."""

    with pytest.raises(ValueError):
        build_feature_vector(SkillLevel(1, 2, 4), course, learner_skills=set())


# --- levels really reach the model ----------------------------------------------------


def test_levels_are_forwarded_to_the_model(captured_features: list[np.ndarray]) -> None:
    response = client.post(
        ENDPOINT,
        json=_payload(prioritySkills=[{"skillId": 1, "skillName": "Docker", "currentLevel": 2, "targetLevel": 5}]),
    )
    assert response.status_code == 200
    assert len(captured_features) == 1

    matrix = captured_features[0]
    assert matrix.shape[1] == len(FEATURE_NAMES)
    assert set(matrix[:, FEATURE_NAMES.index("current_level")].tolist()) == {2.0}
    assert set(matrix[:, FEATURE_NAMES.index("target_level")].tolist()) == {5.0}
    assert set(matrix[:, FEATURE_NAMES.index("deficit")].tolist()) == {3.0}


def test_two_profiles_send_two_distinct_feature_sets(captured_features: list[np.ndarray]) -> None:
    client.post(ENDPOINT, json=_payload(prioritySkills=[{"skillId": 1, "skillName": "Docker", "currentLevel": 1, "targetLevel": 5}]))
    client.post(ENDPOINT, json=_payload(prioritySkills=[{"skillId": 1, "skillName": "Docker", "currentLevel": 4, "targetLevel": 5}]))

    first, second = captured_features
    assert first[0][FEATURE_NAMES.index("current_level")] == 1.0
    assert second[0][FEATURE_NAMES.index("current_level")] == 4.0
    assert not np.array_equal(first, second)


# --- response contract ----------------------------------------------------------------


def test_recommendations_include_provider_from_catalog() -> None:
    """`provider` must come from the catalog row, not from a placeholder."""

    response = client.post(ENDPOINT, json=_payload(prioritySkills=[{"skillId": 1, "skillName": "Docker", "currentLevel": 2, "targetLevel": 4}]))
    assert response.status_code == 200

    import csv
    from pathlib import Path

    catalog = {
        row["id"]: row["provider"]
        for row in csv.DictReader(
            (Path(main.__file__).resolve().parent.parent / "datasets" / "enriched_catalog.csv").open(
                encoding="utf-8"
            )
        )
    }
    recs = response.json()["recommendations"]
    assert recs
    for item in recs:
        assert item["provider"] == catalog[item["courseId"]]
        assert item["provider"].strip() != ""


def test_course_without_provider_is_reported(monkeypatch) -> None:
    """A catalog row with no provider must fail loudly, not emit an empty string."""

    broken = [{"id": "1", "title": "X", "provider": "", "difficulty": "BEGINNER",
               "bloom_level": "L1_REMEMBER", "prerequisite_skills": "NONE",
               "target_skills": "Docker", "estimated_hours": "5"}]
    monkeypatch.setattr(main, "cached_catalog", broken)

    response = client.post(ENDPOINT, json=_payload())

    assert response.status_code == 500
    assert "provider" in response.json()["detail"].lower()


# --- provenance ----------------------------------------------------------------------


def test_response_declares_observable_provenance() -> None:
    response = client.post(ENDPOINT, json=_payload())
    assert response.status_code == 200

    body = response.json()
    assert body["recommendationSource"] == "ML_MODEL"
    assert body["modelStatus"] == "ONLINE"
    # Version identifies the actual served artifact bytes, not a hardcoded string.
    import hashlib
    from pathlib import Path

    artifact = Path(main.MODEL_ONNX_PATH)
    expected = "sha256:" + hashlib.sha256(artifact.read_bytes()).hexdigest()[:12]
    assert body["modelVersion"] == expected
    assert body["modelVersion"] != "v1.0.0"


def test_model_version_tracks_artifact_content() -> None:
    from model_provenance import artifact_version

    assert artifact_version(main.MODEL_ONNX_PATH) == "sha256:" + __import__("hashlib").sha256(
        __import__("pathlib").Path(main.MODEL_ONNX_PATH).read_bytes()
    ).hexdigest()[:12]


def test_model_status_offline_when_session_missing(monkeypatch) -> None:
    from model_provenance import build_provenance

    provenance = build_provenance(session_active=False, artifact_path=main.MODEL_ONNX_PATH)
    assert provenance.model_status == "UNAVAILABLE"


def test_missing_artifact_with_active_session_is_reported(tmp_path) -> None:
    from model_provenance import build_provenance

    with pytest.raises(RuntimeError, match="cannot be identified"):
        build_provenance(session_active=True, artifact_path=tmp_path / "absent.onnx")


def test_empty_result_still_carries_provenance() -> None:
    response = client.post(ENDPOINT, json=_payload(prioritySkills=[]))
    assert response.status_code == 200

    body = response.json()
    assert body["recommendations"] == []
    assert body["recommendationSource"] == "ML_MODEL"
    assert body["modelVersion"].startswith("sha256:")


def test_rule_engine_source_is_never_emitted_here() -> None:
    """RULE_ENGINE belongs to US-09; this endpoint must not claim it."""

    body = client.post(ENDPOINT, json=_payload()).json()
    assert body["recommendationSource"] != "RULE_ENGINE"


def test_recommendations_are_sorted_by_score() -> None:
    response = client.post(
        ENDPOINT,
        json=_payload(
            prioritySkills=[
                {"skillId": 1, "skillName": "Docker", "currentLevel": 2, "targetLevel": 4},
                {"skillId": 2, "skillName": "Kubernetes", "currentLevel": 1, "targetLevel": 5},
            ],
            maxRecommendations=5,
        ),
    )
    assert response.status_code == 200
    recs = response.json()["recommendations"]
    assert 0 < len(recs) <= 5

    scores = [r["confidenceScore"] for r in recs]
    assert scores == sorted(scores, reverse=True)
    for item in recs:
        assert item["targetSkillId"] in {1, 2}
        assert 0.0 <= item["confidenceScore"] <= 1.0
        assert item["difficulty"] in {"BEGINNER", "INTERMEDIATE", "ADVANCED"}
        assert isinstance(item["targetSkills"], list)


def test_recommendations_carry_the_target_skills_declared_by_their_catalog_row() -> None:
    """The list identifies the competencies a course covers; it is not a prerequisite order."""

    response = client.post(
        ENDPOINT,
        json=_payload(
            prioritySkills=[
                {"skillId": 1, "skillName": "Docker", "currentLevel": 1, "targetLevel": 4},
                {"skillId": 2, "skillName": "Kubernetes", "currentLevel": 1, "targetLevel": 4},
            ],
            maxRecommendations=5,
        ),
    )
    assert response.status_code == 200
    recs = response.json()["recommendations"]
    assert recs

    catalog = {
        str(course["id"]): _catalog_skill_names(course)
        for course in main.cached_catalog
    }
    for item in recs:
        assert item["targetSkills"] == catalog[item["courseId"]]
        assert item["targetSkills"], "every recommended row declares its target skills"
        assert any(
            item["targetSkills"][0].lower() in name.lower()
            or name.lower() in item["targetSkills"][0].lower()
            for name in ["Docker", "Kubernetes"]
        )


def test_helper_splits_catalog_skills_and_drops_duplicates() -> None:
    course = {"target_skills": "Docker; Kubernetes ;;Docker; CI/CD Pipelines"}
    assert _catalog_skill_names(course) == ["Docker", "Kubernetes", "CI/CD Pipelines"]


def test_helper_returns_empty_list_when_catalog_declares_no_skill() -> None:
    assert _catalog_skill_names({"target_skills": ""}) == []
    assert _catalog_skill_names({}) == []


def test_empty_priority_skills_returns_no_recommendations() -> None:
    response = client.post(ENDPOINT, json=_payload(prioritySkills=[]))
    assert response.status_code == 200
    assert response.json()["recommendations"] == []


# --- validation ------------------------------------------------------------------------


@pytest.mark.parametrize(
    "skills, fragment",
    [
        ([{"skillId": 1, "skillName": "Docker", "currentLevel": 0, "targetLevel": 3}], "greater than or equal to 1"),
        ([{"skillId": 1, "skillName": "Docker", "currentLevel": 2, "targetLevel": 6}], "less than or equal to 5"),
        ([{"skillId": 1, "skillName": "Docker", "currentLevel": 1, "targetLevel": 5},
          {"skillId": 1, "skillName": "Docker", "currentLevel": 2, "targetLevel": 4}], "Duplicate priority skills"),
    ],
)
def test_invalid_requests_are_rejected(skills: list[dict[str, int]], fragment: str) -> None:
    response = client.post(ENDPOINT, json=_payload(prioritySkills=skills))
    assert response.status_code == 422
    assert fragment in json.dumps(response.json())


def test_level_inversion_is_rejected() -> None:
    response = client.post(
        ENDPOINT,
        json=_payload(prioritySkills=[{"skillId": 1, "skillName": "Docker", "currentLevel": 5, "targetLevel": 2}]),
    )
    assert response.status_code == 422
    assert "cannot exceed" in json.dumps(response.json())


def test_blank_learner_skills_are_rejected() -> None:
    response = client.post(ENDPOINT, json=_payload(learnerSkills=[" "]))
    assert response.status_code == 422
    assert "Skill names must not be blank" in json.dumps(response.json())


def test_database_skill_id_is_preserved_when_matching_by_name() -> None:
    response = client.post(ENDPOINT, json=_payload(prioritySkills=[
        {"skillId": 999, "skillName": "Docker", "currentLevel": 2, "targetLevel": 4}
    ]))
    assert response.status_code == 200
    assert response.json()["recommendations"]
    assert all(course["targetSkillId"] == 999 for course in response.json()["recommendations"])


def test_legacy_payload_without_levels_is_rejected() -> None:
    """The old contract (prioritySkillIds only) must not silently score a made-up profile."""

    response = client.post(ENDPOINT, json={"learnerId": 1, "prioritySkillIds": [1, 2]})
    assert response.status_code == 422


def test_missing_learner_skills_is_rejected() -> None:
    """Omitted learnerSkills is unknown, not empty: prerequisite_met cannot be inferred."""

    payload = {
        "learnerId": 1,
        "prioritySkills": [{"skillId": 1, "skillName": "Docker", "currentLevel": 2, "targetLevel": 4}],
        "maxRecommendations": 3,
    }
    response = client.post(ENDPOINT, json=payload)

    assert response.status_code == 422
    assert "learnerSkills" in json.dumps(response.json())


def test_explicit_empty_learner_skills_is_accepted() -> None:
    """An explicit empty list means "holds none" and must remain valid."""

    response = client.post(ENDPOINT, json=_payload(learnerSkills=[]))
    assert response.status_code == 200


def test_explicit_empty_and_missing_learner_skills_are_distinguishable() -> None:
    from schemas import LearningPathRequest

    base = {
        "learnerId": 1,
        "prioritySkills": [{"skillId": 1, "skillName": "Docker", "currentLevel": 2, "targetLevel": 4}],
    }
    explicit = LearningPathRequest(**base, learnerSkills=[])
    assert explicit.learnerSkills == []

    with pytest.raises(Exception) as error:
        LearningPathRequest(**base)
    assert "learnerSkills" in str(error.value)


# --- caching ---------------------------------------------------------------------------


def test_cache_key_changes_with_catalog(monkeypatch) -> None:
    from unittest.mock import AsyncMock

    mock_redis = AsyncMock()
    mock_redis.get.return_value = None
    monkeypatch.setattr(main, "redis_client", mock_redis)
    payload = _payload(prioritySkills=[{"skillId": 1, "skillName": "Docker", "currentLevel": 2, "targetLevel": 4}])
    client.post(ENDPOINT, json=payload)
    original_key = mock_redis.get.call_args[0][0]
    monkeypatch.setattr(main, "cached_catalog", main.cached_catalog + [{"id": "new"}])
    client.post(ENDPOINT, json=payload)
    assert mock_redis.get.call_args[0][0] != original_key


def test_cache_key_distinguishes_profiles(monkeypatch) -> None:
    from unittest.mock import AsyncMock

    mock_redis = AsyncMock()
    mock_redis.get.return_value = None
    monkeypatch.setattr(main, "redis_client", mock_redis)

    client.post(ENDPOINT, json=_payload(prioritySkills=[{"skillId": 1, "skillName": "Docker", "currentLevel": 2, "targetLevel": 4}]))
    low_key = mock_redis.setex.call_args[0][0]

    mock_redis.reset_mock()
    mock_redis.get.return_value = None
    client.post(ENDPOINT, json=_payload(prioritySkills=[{"skillId": 1, "skillName": "Docker", "currentLevel": 3, "targetLevel": 4}]))
    high_key = mock_redis.setex.call_args[0][0]

    assert low_key != high_key
    assert "1:Docker:2:4" in low_key
    assert "1:Docker:3:4" in high_key


def test_cache_key_distinguishes_learner_skills(monkeypatch) -> None:
    """Identical priority levels, different prior skills, must not share a cache entry.

    ``learnerSkills`` feeds ``prerequisite_met``, so a shared key would serve one
    learner's recommendations to a profile with genuinely different prerequisites.
    """

    from unittest.mock import AsyncMock

    mock_redis = AsyncMock()
    mock_redis.get.return_value = None
    monkeypatch.setattr(main, "redis_client", mock_redis)

    client.post(ENDPOINT, json=_payload(learnerSkills=["Linux Administration"]))
    with_skills_key = mock_redis.setex.call_args[0][0]

    mock_redis.reset_mock()
    mock_redis.get.return_value = None
    client.post(ENDPOINT, json=_payload(learnerSkills=[]))
    without_skills_key = mock_redis.setex.call_args[0][0]

    assert with_skills_key != without_skills_key
    assert "learner[Linux Administration]" in with_skills_key
    assert "learner[]" in without_skills_key


def test_cache_key_learner_skills_order_does_not_matter(monkeypatch) -> None:
    from unittest.mock import AsyncMock

    mock_redis = AsyncMock()
    mock_redis.get.return_value = None
    monkeypatch.setattr(main, "redis_client", mock_redis)

    client.post(ENDPOINT, json=_payload(learnerSkills=["Linux Administration", "Git & Testing"]))
    first = mock_redis.setex.call_args[0][0]

    mock_redis.reset_mock()
    mock_redis.get.return_value = None
    client.post(ENDPOINT, json=_payload(learnerSkills=["Git & Testing", "Linux Administration"]))
    second = mock_redis.setex.call_args[0][0]

    assert first == second
    assert "learner[Git & Testing,Linux Administration]" in first


def test_learner_skills_actually_change_the_feature_matrix(captured_features) -> None:
    """The distinguishing test: same profile except learnerSkills -> different features."""

    client.post(ENDPOINT, json=_payload(learnerSkills=["Linux Administration"]))
    client.post(ENDPOINT, json=_payload(learnerSkills=[]))

    with_skills, without_skills = captured_features
    assert not np.array_equal(with_skills, without_skills)


def test_cache_key_is_stable_for_the_same_profile(monkeypatch) -> None:
    from unittest.mock import AsyncMock

    mock_redis = AsyncMock()
    mock_redis.get.return_value = None
    monkeypatch.setattr(main, "redis_client", mock_redis)

    payload = _payload(
        prioritySkills=[
            {"skillId": 2, "skillName": "Kubernetes", "currentLevel": 1, "targetLevel": 5},
            {"skillId": 1, "skillName": "Docker", "currentLevel": 2, "targetLevel": 4},
        ]
    )
    client.post(ENDPOINT, json=payload)
    first_key = mock_redis.setex.call_args[0][0]

    mock_redis.reset_mock()
    mock_redis.get.return_value = None
    payload["prioritySkills"] = list(reversed(payload["prioritySkills"]))
    client.post(ENDPOINT, json=payload)
    second_key = mock_redis.setex.call_args[0][0]

    assert first_key == second_key


def test_cached_payload_is_reused(monkeypatch) -> None:
    from unittest.mock import AsyncMock

    cached = {
        "learnerId": 101,
        "recommendationSource": "ML_MODEL",
        "modelStatus": "ONLINE",
        "modelVersion": "sha256:cached000000",
        "recommendations": [
            {
                "courseId": "7",
                "title": "Cached course",
                "provider": "Cached Provider",
                "targetSkillId": 1,
                "estimatedHours": 4,
                "difficulty": "BEGINNER",
                "confidenceScore": 0.91,
                "targetSkills": ["Docker"],
            }
        ],
    }
    mock_redis = AsyncMock()
    mock_redis.get.return_value = json.dumps(cached)
    monkeypatch.setattr(main, "redis_client", mock_redis)

    response = client.post(ENDPOINT, json=_payload())

    assert response.status_code == 200
    assert response.json()["recommendations"][0]["title"] == "Cached course"
    assert not mock_redis.setex.called


def test_corrupt_cache_entry_is_reported(monkeypatch) -> None:
    from unittest.mock import AsyncMock

    mock_redis = AsyncMock()
    mock_redis.get.return_value = "{not valid json"
    monkeypatch.setattr(main, "redis_client", mock_redis)

    response = client.post(ENDPOINT, json=_payload())

    assert response.status_code == 500
    assert "corrupt" in response.json()["detail"].lower()


@pytest.mark.parametrize("name", [None, "", "   "])
def test_gap_prediction_requires_a_skill_name(name) -> None:
    skill = {"skillId": 999, "currentScore": 20, "requiredScore": 80}
    if name is not None:
        skill["skillName"] = name
    response = client.post("/api/v1/predict-gaps", json={
        "learnerId": 1, "targetJobId": 1, "skillAssessments": [skill]
    })
    assert response.status_code == 422


def test_gap_prediction_uses_supplied_name_for_any_id() -> None:
    response = client.post("/api/v1/predict-gaps", json={
        "learnerId": 1, "targetJobId": 1, "skillAssessments": [
            {"skillId": 999, "skillName": "Custom competency", "currentScore": 20, "requiredScore": 80}
        ]
    })
    assert response.status_code == 200
    assert response.json()["priorityGaps"][0]["skillName"] == "Custom competency"


def test_gap_cache_key_changes_when_assessment_scores_change(monkeypatch) -> None:
    from unittest.mock import AsyncMock

    mock_redis = AsyncMock()
    mock_redis.get.return_value = None
    monkeypatch.setattr(main, "redis_client", mock_redis)

    base = {
        "learnerId": 101,
        "targetJobId": 8,
        "skillAssessments": [
            {"skillId": 1, "skillName": "Docker", "currentScore": 20, "requiredScore": 80}
        ],
    }
    first = client.post("/api/v1/predict-gaps", json=base)
    first_key = mock_redis.setex.call_args[0][0]

    mock_redis.reset_mock()
    mock_redis.get.return_value = None
    changed = {
        **base,
        "skillAssessments": [
            {"skillId": 1, "skillName": "Docker", "currentScore": 60, "requiredScore": 80}
        ],
    }
    second = client.post("/api/v1/predict-gaps", json=changed)
    second_key = mock_redis.setex.call_args[0][0]

    assert first.status_code == 200
    assert second.status_code == 200
    assert first_key != second_key
