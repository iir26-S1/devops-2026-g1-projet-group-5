import os
from contextlib import asynccontextmanager
from typing import AsyncGenerator
from fastapi import FastAPI
from pydantic import BaseModel
import redis.asyncio as aioredis

REDIS_URL = os.getenv("REDIS_URL", "redis://localhost:6379/0")
redis_client: aioredis.Redis | None = None


@asynccontextmanager
async def lifespan(app: FastAPI) -> AsyncGenerator[None, None]:
    global redis_client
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


@app.get("/api/v1/health", response_model=HealthStatus)
async def check_health() -> HealthStatus:
    if redis_client is not None:
        try:
            await redis_client.ping()
        except Exception:
            pass
    return HealthStatus(status="healthy", modelVersion="v1.0.0")
