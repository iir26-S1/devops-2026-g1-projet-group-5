import csv
import logging
import os
from contextlib import asynccontextmanager
from pathlib import Path
from typing import Any, AsyncGenerator

import onnxruntime as ort
import redis.asyncio as aioredis
from fastapi import FastAPI

logger = logging.getLogger(__name__)

REDIS_URL = os.getenv("REDIS_URL", "redis://localhost:6379/0")
BASE_DIR = Path(__file__).resolve().parent
CATALOG_PATH = BASE_DIR.parent / "datasets" / "enriched_catalog.csv"
MODEL_ONNX_PATH = BASE_DIR / "model.onnx"

SKILL_ID_TO_NAME: dict[int, str] = {
    1: "Docker",
    2: "Kubernetes",
    3: "CI/CD Pipelines",
    4: "Linux Administration",
    5: "Terraform",
    6: "Cloud Infrastructure",
    7: "Networking & Security",
    8: "Microservices Architecture",
    9: "Cost Optimization",
    10: "Java / Spring Boot",
    11: "Angular / TypeScript",
    12: "Relational Databases / SQL",
    13: "REST API Design",
    14: "Git & Testing",
}

SKILL_NAME_TO_ID: dict[str, int] = {v.lower(): k for k, v in SKILL_ID_TO_NAME.items()}


redis_client: aioredis.Redis | None = None
onnx_session: ort.InferenceSession | None = None
onnx_input_name: str = "float_input"
cached_catalog: list[dict[str, Any]] = []


def init_resources() -> None:
    global onnx_session, onnx_input_name, cached_catalog
    if onnx_session is None and MODEL_ONNX_PATH.exists():
        try:
            onnx_session = ort.InferenceSession(str(MODEL_ONNX_PATH))
            onnx_input_name = onnx_session.get_inputs()[0].name
        except Exception:
            logger.exception("Failed to load ONNX recommendation model from %s", MODEL_ONNX_PATH)
            onnx_session = None

    if not cached_catalog and CATALOG_PATH.exists():
        with CATALOG_PATH.open("r", encoding="utf-8") as f:
            cached_catalog = list(csv.DictReader(f))


init_resources()


@asynccontextmanager
async def lifespan(app: FastAPI) -> AsyncGenerator[None, None]:
    global redis_client
    init_resources()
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


