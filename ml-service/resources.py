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

def required_setting(name: str) -> str:
    value = os.environ.get(name)
    if value is None or not value.strip():
        raise RuntimeError(f"Required environment variable {name} is missing or blank")
    return value


REDIS_URL = required_setting("REDIS_URL")
CATALOG_PATH = Path(required_setting("CATALOG_PATH"))
MODEL_ONNX_PATH = Path(required_setting("MODEL_ONNX_PATH"))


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


