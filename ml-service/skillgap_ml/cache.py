from __future__ import annotations

import hashlib
import json
import logging
from dataclasses import dataclass
from typing import Any

from redis import asyncio as aioredis

logger = logging.getLogger(__name__)

GAP_CACHE_TTL_SECONDS = 86_400
PATH_CACHE_TTL_SECONDS = 86_400


@dataclass
class InferenceCache:
    """Inference cache holding successful model results only.

    Keys follow ADR 002: the target job, a digest of the canonical inputs and the
    model identity are combined so a model change invalidates entries without a
    manual flush.
    """

    client: aioredis.Redis | None = None

    def gaps_key(self, target_job_id: int, assessments: list[dict[str, Any]], model_version: str) -> str:
        return f"ml:gaps:{target_job_id}:{_digest(assessments)}:{model_version}"

    def path_key(self, target_job_id: int, gap_ids: list[int], max_recommendations: int, model_version: str) -> str:
        return (
            f"ml:rec:{target_job_id}:{_digest(gap_ids)}:"
            f"{max_recommendations}:{model_version}"
        )

    async def get(self, key: str) -> str | None:
        if self.client is None:
            return None
        try:
            return await self.client.get(key)
        except Exception as error:
            logger.warning("Inference cache read failed for %s: %s", key, error)
            return None

    async def set(self, key: str, payload: str, ttl_seconds: int) -> None:
        if self.client is None:
            return
        try:
            await self.client.setex(key, ttl_seconds, payload)
        except Exception as error:
            logger.warning("Inference cache write failed for %s: %s", key, error)


def _digest(value: Any) -> str:
    canonical = json.dumps(value, sort_keys=True, separators=(",", ":"))
    return hashlib.sha256(canonical.encode("utf-8")).hexdigest()[:32]