from fastapi.testclient import TestClient
from main import app

client = TestClient(app)


def test_health_check() -> None:
    response = client.get("/api/v1/health")
    assert response.status_code == 200
    data = response.json()
    assert data["status"] == "healthy"
    assert data["modelVersion"] == "content-tfidf-1.1.0"

