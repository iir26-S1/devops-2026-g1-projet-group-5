from __future__ import annotations

from collections.abc import Mapping
from dataclasses import dataclass

import numpy as np
from sklearn.metrics import accuracy_score, f1_score, precision_score, recall_score

from .errors import MetricsValidationError

REQUIRED_METRICS: tuple[str, ...] = ("accuracy", "f1", "precision", "recall")


@dataclass(frozen=True)
class EvaluationMetrics:
    accuracy: float
    f1: float
    precision: float
    recall: float

    def to_dict(self) -> dict[str, float]:
        return {
            "accuracy": self.accuracy,
            "f1": self.f1,
            "precision": self.precision,
            "recall": self.recall,
        }

    def to_mlflow_metrics(self) -> dict[str, float]:
        """Metric names consumed by the MLflow tracker in US-16."""

        return self.to_dict()


def validate_metrics(metrics: Mapping[str, object]) -> EvaluationMetrics:
    """Reject missing, non-numeric or out-of-range metric values."""

    if not isinstance(metrics, Mapping):
        raise MetricsValidationError(f"Metrics must be a mapping, received {type(metrics).__name__}")

    missing = [name for name in REQUIRED_METRICS if name not in metrics]
    if missing:
        raise MetricsValidationError(
            f"Missing required metrics: {', '.join(missing)} "
            f"(required: {', '.join(REQUIRED_METRICS)})"
        )

    values: dict[str, float] = {}
    for name in REQUIRED_METRICS:
        raw = metrics[name]
        if isinstance(raw, bool) or not isinstance(raw, (int, float, np.floating, np.integer)):
            raise MetricsValidationError(
                f"Metric '{name}' must be numeric, received {type(raw).__name__}"
            )
        value = float(raw)
        if not np.isfinite(value):
            raise MetricsValidationError(f"Metric '{name}' must be finite, received {value}")
        if not 0.0 <= value <= 1.0:
            raise MetricsValidationError(f"Metric '{name}' must be within [0, 1], received {value}")
        values[name] = value

    return EvaluationMetrics(**values)


def compute_metrics(y_true: object, y_pred: object) -> EvaluationMetrics:
    """Compute accuracy, F1, precision and recall for a binary target."""

    truth = np.asarray(y_true)
    predicted = np.asarray(y_pred)
    if truth.shape != predicted.shape:
        raise MetricsValidationError(
            f"Label and prediction shapes differ: {truth.shape} vs {predicted.shape}"
        )
    if truth.size == 0:
        raise MetricsValidationError("Cannot compute metrics on an empty label array")

    distinct = np.unique(truth)
    if distinct.size > 2:
        raise MetricsValidationError(
            f"Metrics require a binary target, found {distinct.size} classes"
        )

    return validate_metrics(
        {
            "accuracy": accuracy_score(truth, predicted),
            "f1": f1_score(truth, predicted, zero_division=0),
            "precision": precision_score(truth, predicted, zero_division=0),
            "recall": recall_score(truth, predicted, zero_division=0),
        }
    )
