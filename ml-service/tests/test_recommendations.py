from fastapi.testclient import TestClient
from main import app

client = TestClient(app)


def test_predict_gaps_success() -> None:
    payload = {
        "learnerId": 101,
        "targetJobId": 1,
        "skillAssessments": [
            {
                "skillId": 1,
                "skillName": "Docker",
                "currentScore": 30.0,
                "requiredScore": 80.0,
            },
            {
                "skillId": 2,
                "skillName": "Kubernetes",
                "currentScore": 60.0,
                "requiredScore": 80.0,
            },
            {
                "skillId": 4,
                "skillName": "Linux Administration",
                "currentScore": 70.0,
                "requiredScore": 75.0,
            },
        ],
    }
    response = client.post("/api/v1/predict-gaps", json=payload)
    assert response.status_code == 200
    data = response.json()

    assert data["learnerId"] == 101
    assert data["targetJobId"] == 1
    assert 0.0 <= data["overallReadinessIndex"] <= 1.0
    assert len(data["priorityGaps"]) == 3

    top_gap = data["priorityGaps"][0]
    assert top_gap["skillId"] == 1
    assert top_gap["severity"] == "CRITICAL"
    assert top_gap["gapScore"] == 50.0


def test_recommend_learning_path_with_model() -> None:
    payload = {
        "learnerId": 101,
        "prioritySkillIds": [1, 2],
        "maxRecommendations": 3,
    }
    response = client.post("/api/v1/recommend-learning-path", json=payload)
    assert response.status_code == 200
    data = response.json()

    assert data["learnerId"] == 101
    recs = data["recommendations"]
    assert 0 < len(recs) <= 3

    for item in recs:
        assert "courseId" in item
        assert "title" in item
        assert item["targetSkillId"] in [1, 2]
        assert item["difficulty"] in ["BEGINNER", "INTERMEDIATE", "ADVANCED"]
        assert 0.0 <= item["confidenceScore"] <= 1.0

    scores = [r["confidenceScore"] for r in recs]
    assert scores == sorted(scores, reverse=True)


def test_recommend_learning_path_empty_skills() -> None:
    payload = {
        "learnerId": 102,
        "prioritySkillIds": [],
        "maxRecommendations": 5,
    }
    response = client.post("/api/v1/recommend-learning-path", json=payload)
    assert response.status_code == 200
    data = response.json()
    assert data["learnerId"] == 102
    assert data["recommendations"] == []


def test_recommend_learning_path_unknown_skills() -> None:
    payload = {
        "learnerId": 103,
        "prioritySkillIds": [9999, 8888],
        "maxRecommendations": 5,
    }
    response = client.post("/api/v1/recommend-learning-path", json=payload)
    assert response.status_code == 200
    data = response.json()
    assert data["learnerId"] == 103
    assert data["recommendations"] == []


def test_recommend_learning_path_redis_caching(monkeypatch) -> None:
    from unittest.mock import AsyncMock
    import main

    mock_redis = AsyncMock()
    mock_redis.get.return_value = None
    mock_redis.setex = AsyncMock()
    monkeypatch.setattr(main, "redis_client", mock_redis)

    payload = {
        "learnerId": 200,
        "prioritySkillIds": [1],
        "maxRecommendations": 2,
    }
    response = client.post("/api/v1/recommend-learning-path", json=payload)
    assert response.status_code == 200
    assert mock_redis.get.called
    assert mock_redis.setex.called
    args = mock_redis.setex.call_args[0]
    assert args[0] == "recs:200:1:2"
    assert args[1] == 3600
