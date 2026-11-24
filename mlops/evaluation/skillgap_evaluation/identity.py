"""Proof that the evaluated candidate is the model stored in the registry (US-17).

The evaluation gate scores a local joblib file, while the approval tag lands on a
registry version. Without a check, a strong local model could approve a version that
contains a different, weaker model. This module closes that gap.

Identity is established by behaviour, not by bytes: MLflow persists scikit-learn models
through its own serialization, so a re-loaded estimator never hashes identically to the
original pickle. Two models are considered identical when they produce identical
predictions on a fixed, reproducible probe derived from the evaluation split. That is the
property the approval actually asserts: *this* model, not merely *a* model, was scored.
"""

from __future__ import annotations

import hashlib
from collections.abc import Sequence
from dataclasses import dataclass

import numpy as np

from .errors import EvaluationRegistryError

PROBE_ROWS = 128

FINGERPRINT_SCHEME = "prediction-sha256"


@dataclass(frozen=True)
class ModelIdentity:
    """A stable behavioural fingerprint of a fitted estimator."""

    fingerprint: str
    scheme: str
    probe_rows: int

    def to_record(self) -> dict[str, object]:
        return {
            "fingerprint": self.fingerprint,
            "scheme": self.scheme,
            "probeRows": self.probe_rows,
        }


def build_probe(features: np.ndarray, rows: int = PROBE_ROWS) -> np.ndarray:
    """Deterministic probe: the first rows of the evaluation split, in order.

    The probe comes from the same matrix both models are scored on, so it is reproducible
    across runs of the same evaluation and requires no extra data.
    """

    if features.ndim != 2:
        raise EvaluationRegistryError(
            f"Identity probe requires a 2-D feature matrix, received shape {features.shape}"
        )
    if features.shape[0] == 0:
        raise EvaluationRegistryError("Identity probe requires at least one row")
    return features[: min(rows, features.shape[0])]


def fingerprint_predictions(predictions: Sequence[object]) -> ModelIdentity:
    array = np.asarray(predictions)
    if array.size == 0:
        raise EvaluationRegistryError("Cannot fingerprint an empty prediction vector")
    payload = np.ascontiguousarray(array).tobytes()
    return ModelIdentity(
        fingerprint=hashlib.sha256(payload).hexdigest(),
        scheme=FINGERPRINT_SCHEME,
        probe_rows=int(array.shape[0]),
    )


def fingerprint_model(model: object, probe: np.ndarray, origin: str) -> ModelIdentity:
    """Fingerprint an estimator by its predictions on a fixed probe."""

    try:
        predictions = model.predict(probe)  # type: ignore[attr-defined]
    except Exception as error:
        raise EvaluationRegistryError(
            f"Unable to fingerprint model '{origin}' on the identity probe: {error}"
        ) from error
    return fingerprint_predictions(predictions)


def assert_same_model(
    evaluated: ModelIdentity,
    registered: ModelIdentity,
    model_name: str,
    semantic_version: str,
) -> None:
    """Refuse an approval when the registered artifact is not the evaluated model."""

    if evaluated.scheme != registered.scheme:
        raise EvaluationRegistryError(
            f"Identity fingerprints use different schemes ({evaluated.scheme} vs "
            f"{registered.scheme}); the comparison would be meaningless"
        )
    if evaluated.probe_rows != registered.probe_rows:
        raise EvaluationRegistryError(
            f"Identity probes have different sizes ({evaluated.probe_rows} vs "
            f"{registered.probe_rows}); regenerate the probe from the evaluation split"
        )
    if evaluated.fingerprint != registered.fingerprint:
        raise EvaluationRegistryError(
            f"Model identity mismatch: the evaluated candidate is not the artifact "
            f"registered as '{model_name}' {semantic_version}. "
            f"evaluated={evaluated.fingerprint[:16]} registered={registered.fingerprint[:16]}. "
            f"Refusing to approve a version that contains a different model."
        )
