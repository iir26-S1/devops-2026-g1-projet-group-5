from fastapi import FastAPI

from resources import lifespan
from schemas import GapPredictionResponse, HealthStatus, LearningPathResponse
from gap_service import check_health, predict_skill_gaps
from service import recommend_learning_path

app = FastAPI(
    title="SkillGap ML Service",
    description="Machine learning service for skill gap prediction and learning recommendations",
    version="1.0.0",
    lifespan=lifespan,
)

app.get("/api/v1/health", response_model=HealthStatus)(check_health)
app.post("/api/v1/predict-gaps", response_model=GapPredictionResponse)(predict_skill_gaps)
app.post("/api/v1/recommend-learning-path", response_model=LearningPathResponse)(recommend_learning_path)
