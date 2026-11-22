"""Reusable MLOps experiment tracking for SkillGap (US-16)."""

from .dataset_fingerprint import DatasetFingerprint, compute_fingerprint, verify_fingerprint
from .errors import (
    DatasetFingerprintError,
    DatasetMismatchError,
    ExperimentTrackingError,
    MetricToleranceExceededError,
    ModelRegistrationError,
    ReproductionError,
    SemanticVersionError,
    SkillGapMlopsError,
)
from .execution import TrainingExecution, TrainingExecutor
from .experiment_tracking import (
    REQUIRED_METRICS,
    ExperimentTracker,
    TrainingRunDefinition,
    TrainingRunHandle,
    validate_evaluation_metrics,
    validate_hyperparameters,
)
from .model_registry import (
    ModelArtifactRegistry,
    RegisteredModelArtifact,
    TrainedModelArtifact,
)
from .reproducibility import (
    DEFAULT_METRIC_TOLERANCE,
    MetricComparison,
    RecordedTrainingRun,
    ReproductionResult,
    compare_metrics,
    read_recorded_run,
    reproduce_run,
    set_deterministic_seeds,
)
from .semantic_version import validate_semantic_version
from .settings import MlflowSettings, load_settings
from .tags import REPRODUCTION_RUN_KIND, TRAINING_RUN_KIND

__all__ = [
    "DEFAULT_METRIC_TOLERANCE",
    "REPRODUCTION_RUN_KIND",
    "REQUIRED_METRICS",
    "TRAINING_RUN_KIND",
    "DatasetFingerprint",
    "DatasetFingerprintError",
    "DatasetMismatchError",
    "ExperimentTracker",
    "ExperimentTrackingError",
    "MetricComparison",
    "MetricToleranceExceededError",
    "MlflowSettings",
    "ModelArtifactRegistry",
    "ModelRegistrationError",
    "RecordedTrainingRun",
    "RegisteredModelArtifact",
    "ReproductionError",
    "ReproductionResult",
    "SemanticVersionError",
    "SkillGapMlopsError",
    "TrainedModelArtifact",
    "TrainingExecution",
    "TrainingExecutor",
    "TrainingRunDefinition",
    "TrainingRunHandle",
    "compare_metrics",
    "compute_fingerprint",
    "load_settings",
    "read_recorded_run",
    "reproduce_run",
    "set_deterministic_seeds",
    "validate_evaluation_metrics",
    "validate_hyperparameters",
    "validate_semantic_version",
    "verify_fingerprint",
]
