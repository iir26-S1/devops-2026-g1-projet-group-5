from fastapi.testclient import TestClient
from main import app

client = TestClient(app)


def test_health_check() -> None:
    response = client.get("/api/v1/health")
    assert response.status_code == 200
    data = response.json()
    assert data["status"] == "healthy"


def test_health_reports_unhealthy_when_model_is_unavailable(monkeypatch) -> None:
    import resources as main

    monkeypatch.setattr(main, "onnx_session", None)

    response = client.get("/api/v1/health")

    assert response.status_code == 200
    assert response.json()["status"] == "unhealthy"


def test_health_reports_the_real_artifact_fingerprint() -> None:
    """The health endpoint must never publish a hardcoded version."""

    import resources as main
    from model_provenance import artifact_version

    body = client.get("/api/v1/health").json()

    assert body["modelVersion"] == artifact_version(main.MODEL_ONNX_PATH)
    assert body["modelVersion"].startswith("sha256:")
    assert body["modelVersion"] != "v1.0.0"


def test_health_and_recommendations_agree_on_model_version() -> None:
    """Both endpoints must describe the same served artifact, not two different identifiers."""

    health_version = client.get("/api/v1/health").json()["modelVersion"]
    recommendation = client.post(
        "/api/v1/recommend-learning-path",
        json={
            "learnerId": 1,
            "prioritySkills": [{"skillId": 4, "skillName": "Linux Administration", "currentLevel": 1, "targetLevel": 5}],
            "learnerSkills": [],
            "maxRecommendations": 3,
        },
    )
    assert recommendation.status_code == 200

    assert recommendation.json()["modelVersion"] == health_version


def test_health_version_is_not_a_semantic_mlflow_version() -> None:
    """The service has no registry link, so it must not claim an MLflow-style version."""

    import re

    version = client.get("/api/v1/health").json()["modelVersion"]

    assert re.fullmatch(r"sha256:[0-9a-f]{12}", version)
    assert not re.fullmatch(r"\d+\.\d+\.\d+", version)

