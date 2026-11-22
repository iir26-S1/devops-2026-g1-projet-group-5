from __future__ import annotations


class SkillGapMlopsError(Exception):
    """Base error for every MLOps tracking failure."""


class DatasetFingerprintError(SkillGapMlopsError):
    """Raised when a dataset cannot be fingerprinted."""


class DatasetMismatchError(SkillGapMlopsError):
    """Raised when a dataset digest differs from the recorded digest."""


class ExperimentTrackingError(SkillGapMlopsError):
    """Raised when an MLflow tracking operation cannot be completed."""


class ModelRegistrationError(SkillGapMlopsError):
    """Raised when a trained model cannot be registered or retrieved."""


class SemanticVersionError(SkillGapMlopsError):
    """Raised when a semantic version does not follow MAJOR.MINOR.PATCH."""


class ReproductionError(SkillGapMlopsError):
    """Raised when a recorded experiment cannot be reproduced."""


class MetricToleranceExceededError(ReproductionError):
    """Raised when reproduced metrics drift beyond the allowed tolerance."""
