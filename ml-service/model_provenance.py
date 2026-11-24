"""Model provenance for recommendation responses.

Every field here is derived from something the service can actually observe. Nothing is
hardcoded and no registry version is claimed, because this service has no connection to
the MLflow registry (see the module notes below).

``modelVersion``
    The SHA-256 of the loaded ``model.onnx`` artifact, exposed as ``sha256:<12 hex>``.
    This identifies the exact bytes the process is serving, and it is the *only* model
    identifier this service reports. It is **not** an MLflow version: a semantic version
    (``1.4.2``) or a registry stage/alias would require US-16's registry, which is not part of
    this service's dependencies or deployment. When the registry becomes reachable, the
    semantic version must be attached by the caller (Spring Boot) or by a dedicated lookup,
    never guessed here. ``/health`` and every recommendation response therefore report the
    same fingerprint, taken from the same function.

``recommendationSource``
    ``ML_MODEL`` when an ONNX inference produced the scores, which is the only path this
    endpoint allows. ``RULE_ENGINE`` is reserved for US-09 and is never emitted here.

``modelStatus``
    ``ONLINE`` is defined precisely as: the ONNX session was constructed successfully at
    startup and the artifact hash is known. It is recomputed from live process state, never
    assumed. It says nothing about a registry registration.
"""

from __future__ import annotations

import hashlib
from dataclasses import dataclass
from pathlib import Path

SOURCE_ML_MODEL = "ML_MODEL"
SOURCE_RULE_ENGINE = "RULE_ENGINE"

STATUS_ONLINE = "ONLINE"
STATUS_UNAVAILABLE = "UNAVAILABLE"

_VERSION_PREFIX = "sha256:"
_SHORT_HASH_LENGTH = 12


def artifact_version(path: Path) -> str | None:
    """Return ``sha256:<12hex>`` for an existing artifact, or ``None`` if it is missing."""

    if not path.is_file():
        return None
    digest = hashlib.sha256(path.read_bytes()).hexdigest()
    return f"{_VERSION_PREFIX}{digest[:_SHORT_HASH_LENGTH]}"


@dataclass(frozen=True)
class ModelProvenance:
    """Provenance actually observable by the serving process."""

    recommendation_source: str
    model_status: str
    model_version: str

    @property
    def is_online(self) -> bool:
        return self.model_status == STATUS_ONLINE

    def to_record(self) -> dict[str, str]:
        return {
            "recommendationSource": self.recommendation_source,
            "modelStatus": self.model_status,
            "modelVersion": self.model_version,
        }


def build_provenance(session_active: bool, artifact_path: Path) -> ModelProvenance:
    """Derive provenance from live state. Raises if a model scored without an artifact."""

    version = artifact_version(artifact_path)
    if session_active and version is None:
        raise RuntimeError(
            f"An ONNX session is active but its artifact is missing at {artifact_path}; "
            "the served model version cannot be identified."
        )

    status = STATUS_ONLINE if session_active and version is not None else STATUS_UNAVAILABLE
    return ModelProvenance(
        recommendation_source=SOURCE_ML_MODEL,
        model_status=status,
        model_version=version or "unavailable",
    )