from fastapi.testclient import TestClient

from main import app

client = TestClient(app)


def _candidate(resource_id: int, title: str, difficulty: str, hours: int, skills: list[dict]) -> dict:
    return {
        "resourceId": resource_id,
        "title": title,
        "provider": f"Provider {resource_id}",
        "url": f"https://example.org/resource/{resource_id}",
        "description": "Production engineering material for containers and infrastructure automation.",
        "type": "DOCUMENTATION",
        "difficulty": difficulty,
        "language": "en",
        "accessType": "FREE",
        "estimatedHours": hours,
        "skills": skills,
    }


def _path_request() -> dict:
    return {
        "learnerId": 42,
        "targetJobId": 1,
        "priorityGaps": [
            {
                "skillId": 10,
                "skillName": "Kubernetes",
                "currentLevel": 1,
                "targetLevel": 5,
                "severity": "CRITICAL",
                "gapScore": 1.0,
            },
            {
                "skillId": 11,
                "skillName": "Terraform",
                "currentLevel": 3,
                "targetLevel": 4,
                "severity": "MODERATE",
                "gapScore": 0.25,
            },
        ],
        "resourceCandidates": [
            _candidate(1, "Kubernetes Basics", "BEGINNER", 4, [{"skillId": 10, "name": "Kubernetes"}]),
            _candidate(2, "Terraform Tutorials", "INTERMEDIATE", 8, [{"skillId": 11, "name": "Terraform"}]),
        ],
        "maxRecommendations": 5,
    }


def test_predict_gaps_returns_priority_gaps_and_readiness() -> None:
    response = client.post(
        "/api/v1/predict-gaps",
        json={
            "learnerId": 42,
            "targetJobId": 1,
            "skillAssessments": [
                {"skillId": 10, "skillName": "Kubernetes", "currentLevel": 1, "targetLevel": 5},
                {"skillId": 11, "skillName": "Terraform", "currentLevel": 4, "targetLevel": 4},
            ],
        },
    )

    assert response.status_code == 200
    body = response.json()
    assert body["learnerId"] == 42
    assert body["targetJobId"] == 1
    assert body["overallReadinessIndex"] == round((1 + 4) / (5 + 4), 4)
    assert len(body["priorityGaps"]) == 1
    assert body["priorityGaps"][0]["skillId"] == 10
    assert body["priorityGaps"][0]["severity"] == "CRITICAL"
    assert body["priorityGaps"][0]["deficit"] == 4


def test_predict_gaps_rejects_levels_outside_the_scale() -> None:
    response = client.post(
        "/api/v1/predict-gaps",
        json={
            "learnerId": 42,
            "targetJobId": 1,
            "skillAssessments": [
                {"skillId": 10, "currentLevel": 0, "targetLevel": 9},
            ],
        },
    )

    assert response.status_code == 422


def test_recommend_learning_path_exposes_model_provenance() -> None:
    response = client.post("/api/v1/recommend-learning-path", json=_path_request())

    assert response.status_code == 200
    body = response.json()
    assert body["recommendationSource"] == "ML_MODEL"
    assert body["modelStatus"] == "ONLINE"
    assert body["modelVersion"] == "content-tfidf-1.1.0"
    assert len(body["modelArtifactFingerprint"]) == 64
    assert body["recommendations"]


def test_recommendation_fields_match_the_contract() -> None:
    body = client.post("/api/v1/recommend-learning-path", json=_path_request()).json()
    module = body["recommendations"][0]

    assert set(module) >= {
        "resourceId",
        "title",
        "provider",
        "url",
        "resourceType",
        "difficulty",
        "language",
        "accessType",
        "targetSkillId",
        "estimatedHours",
        "relevanceScore",
        "confidenceScore",
        "justification",
    }
    assert 0.0 <= module["confidenceScore"] <= 1.0
    assert 0.0 <= module["relevanceScore"] <= 1.0
    assert module["estimatedHours"] >= 1


def test_critical_gap_is_ranked_before_moderate_gap() -> None:
    body = client.post("/api/v1/recommend-learning-path", json=_path_request()).json()

    assert body["recommendations"][0]["targetSkillId"] == 10


def test_recommendations_never_include_unknown_resources() -> None:
    request = _path_request()
    supplied = {item["resourceId"] for item in request["resourceCandidates"]}

    body = client.post("/api/v1/recommend-learning-path", json=request).json()

    assert {module["resourceId"] for module in body["recommendations"]} <= supplied


def test_max_recommendations_is_enforced() -> None:
    request = _path_request()
    request["maxRecommendations"] = 1

    body = client.post("/api/v1/recommend-learning-path", json=request).json()

    assert len(body["recommendations"]) == 1


def test_empty_gap_list_is_rejected() -> None:
    request = _path_request()
    request["priorityGaps"] = []

    assert client.post("/api/v1/recommend-learning-path", json=request).status_code == 422


def test_empty_catalog_is_rejected() -> None:
    request = _path_request()
    request["resourceCandidates"] = []

    assert client.post("/api/v1/recommend-learning-path", json=request).status_code == 422