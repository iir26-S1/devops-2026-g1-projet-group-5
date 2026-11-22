from __future__ import annotations


class EvaluationError(Exception):
    """Base error for every US-17 evaluation failure."""


class DatasetValidationError(EvaluationError):
    """Raised when an evaluation dataset is missing, malformed or inconsistent."""


class ModelLoadError(EvaluationError):
    """Raised when a candidate or baseline model cannot be loaded."""


class MetricsValidationError(EvaluationError):
    """Raised when computed or provided metrics are invalid."""


class GateRejectedError(EvaluationError):
    """Raised when a candidate fails an acceptance condition."""


class PublisherError(EvaluationError):
    """Raised when an approval status cannot be persisted."""


class FeatureContractError(EvaluationError):
    """Raised when a model's expected feature layout cannot be verified."""
