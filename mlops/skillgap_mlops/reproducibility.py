from __future__ import annotations

import logging
import os
import random
from collections.abc import Mapping
from dataclasses import dataclass
from pathlib import Path
from typing import Any

import numpy as np
from mlflow.entities import Run
from mlflow.exceptions import MlflowException

from .dataset_fingerprint import DatasetFingerprint, verify_fingerprint
from .errors import (
    DatasetFingerprintError,
    MetricToleranceExceededError,
    ReproductionError,
)
from .execution import TrainingExecution, TrainingExecutor
from .experiment_tracking import ExperimentTracker, TrainingRunDefinition, TrainingRunHandle
from .tags import (
    ALGORITHM_TAG,
    DATASET_HASH_TAG,
    DATASET_NAME_TAG,
    DATASET_PATH_TAG,
    MODEL_NAME_TAG,
    MODEL_PARAMETER_NAME,
    RANDOM_SEED_PARAMETER,
    REPRODUCTION_RUN_KIND,
    REQUIRED_METRICS,
    SEMANTIC_VERSION_TAG,
    SOURCE_RUN_TAG,
)

LOGGER = logging.getLogger(__name__)

DEFAULT_METRIC_TOLERANCE = 1e-6

HYPERPARAMETER_EXCLUDED_NAMES = frozenset({MODEL_PARAMETER_NAME})


@dataclass(frozen=True)
class RecordedTrainingRun:
    """Immutable snapshot of everything needed to rerun a recorded experiment."""

    run_id: str
    experiment_id: str
    dataset_path: Path
    dataset_sha256: str
    dataset_version: str
    algorithm: str
    random_seed: int
    hyperparameters: dict[str, Any]
    metrics: dict[str, float]
    model_name: str
    semantic_version: str


@dataclass(frozen=True)
class MetricComparison:
    name: str
    recorded: float
    reproduced: float
    tolerance: float

    @property
    def delta(self) -> float:
        return self.reproduced - self.recorded

    @property
    def within_tolerance(self) -> bool:
        return abs(self.delta) <= self.tolerance


@dataclass(frozen=True)
class ReproductionResult:
    source_run_id: str
    reproduction_run_id: str
    dataset: DatasetFingerprint
    comparisons: tuple[MetricComparison, ...]
    tolerance: float

    @property
    def is_deterministic(self) -> bool:
        return all(comparison.within_tolerance for comparison in self.comparisons)


def set_deterministic_seeds(random_seed: int) -> None:
    """Pin the seeds that influence the training libraries used by this project."""

    if isinstance(random_seed, bool) or not isinstance(random_seed, int):
        raise ReproductionError(f"Random seed must be an integer, received {type(random_seed).__name__}")
    random.seed(random_seed)
    np.random.seed(random_seed)
    # Subprocess hash seed
    os.environ["PYTHONHASHSEED"] = str(random_seed)


def read_recorded_run(client: Any, run_id: str, repository_root: Path | None = None) -> RecordedTrainingRun:
    """Rebuild a training definition from MLflow metadata."""

    try:
        run: Run = client.get_run(run_id)
    except MlflowException as error:
        raise ReproductionError(f"Unable to read MLflow run {run_id}: {error}") from error

    tags = run.data.tags
    params = run.data.params
    recorded_metrics = run.data.metrics

    dataset_path = _resolve_dataset_path(tags, repository_root)
    dataset_sha256 = _required_tag(tags, DATASET_HASH_TAG, run_id)
    semantic_version = _required_tag(tags, SEMANTIC_VERSION_TAG, run_id)
    algorithm = tags.get(ALGORITHM_TAG) or params.get(MODEL_PARAMETER_NAME)
    if not algorithm:
        raise ReproductionError(f"Run {run_id} does not record the training algorithm")

    raw_seed = params.get(RANDOM_SEED_PARAMETER)
    if raw_seed is None:
        raise ReproductionError(f"Run {run_id} does not record the '{RANDOM_SEED_PARAMETER}' parameter")
    try:
        random_seed = int(raw_seed)
    except ValueError as error:
        raise ReproductionError(f"Run {run_id} records an invalid random seed: {raw_seed!r}") from error

    metrics = {name: float(value) for name, value in recorded_metrics.items()}
    missing = [name for name in REQUIRED_METRICS if name not in metrics]
    if missing:
        raise ReproductionError(
            f"Run {run_id} is missing recorded metrics: {', '.join(missing)}"
        )

    return RecordedTrainingRun(
        run_id=run_id,
        experiment_id=run.info.experiment_id,
        dataset_path=dataset_path,
        dataset_sha256=dataset_sha256,
        dataset_version=tags.get("dataset.version", dataset_sha256[:12]),
        algorithm=algorithm,
        random_seed=random_seed,
        hyperparameters={
            name: _coerce_parameter(value)
            for name, value in params.items()
            if name not in HYPERPARAMETER_EXCLUDED_NAMES and name != RANDOM_SEED_PARAMETER
        },
        metrics=metrics,
        model_name=tags.get(MODEL_NAME_TAG, ""),
        semantic_version=semantic_version,
    )


def compare_metrics(
    recorded: Mapping[str, float],
    reproduced: Mapping[str, float],
    tolerance: float = DEFAULT_METRIC_TOLERANCE,
) -> tuple[MetricComparison, ...]:
    """Compare reproduced metrics against recorded ones using an absolute tolerance."""

    if tolerance < 0:
        raise ReproductionError(f"Metric tolerance must be non-negative, received {tolerance}")

    missing = [name for name in REQUIRED_METRICS if name not in reproduced]
    if missing:
        raise ReproductionError(f"Reproduction is missing metrics: {', '.join(missing)}")

    comparisons: list[MetricComparison] = []
    for name in REQUIRED_METRICS:
        if name not in recorded:
            raise ReproductionError(f"Recorded run is missing metric: {name}")
        comparisons.append(
            MetricComparison(
                name=name,
                recorded=float(recorded[name]),
                reproduced=float(reproduced[name]),
                tolerance=tolerance,
            )
        )
    return tuple(comparisons)


def reproduce_run(
    tracker: ExperimentTracker,
    source_run_id: str,
    trainer: TrainingExecutor,
    tolerance: float = DEFAULT_METRIC_TOLERANCE,
    repository_root: Path | None = None,
) -> ReproductionResult:
    """Rerun a recorded experiment after verifying its dataset digest and recorded parameters."""

    if tolerance < 0:
        raise ReproductionError(f"Metric tolerance must be non-negative, received {tolerance}")

    recorded = read_recorded_run(tracker.client, source_run_id, repository_root=repository_root)
    LOGGER.info("Reproducing run %s from dataset %s", recorded.run_id, recorded.dataset_version)

    matched = recorded.dataset_path
    try:
        dataset = verify_fingerprint(matched, recorded.dataset_sha256)
    except DatasetFingerprintError as error:
        raise ReproductionError(
            f"Cannot reproduce run {recorded.run_id}: dataset at {matched} is unavailable ({error})"
        ) from error

    set_deterministic_seeds(recorded.random_seed)
    execution = trainer(dataset.path, recorded.hyperparameters, recorded.random_seed)
    _require_execution(execution, recorded.run_id)

    definition = TrainingRunDefinition(
        dataset_path=dataset.path,
        algorithm=recorded.algorithm,
        hyperparameters=recorded.hyperparameters,
        random_seed=recorded.random_seed,
        metrics=execution.metrics,
        model_name=recorded.model_name,
        semantic_version=recorded.semantic_version,
        run_name=f"reproduction-of-{recorded.run_id}",
        run_kind=REPRODUCTION_RUN_KIND,
        extra_tags={SOURCE_RUN_TAG: recorded.run_id},
    )
    handle: TrainingRunHandle = tracker.record_run(
        definition=definition,
        model=execution.model,
        input_example=execution.input_example,
        extra_artifacts=execution.extra_artifacts,
        register_model=False,
    )

    comparisons = compare_metrics(recorded.metrics, handle.metrics, tolerance=tolerance)
    divergences = [comparison for comparison in comparisons if not comparison.within_tolerance]
    if divergences:
        details = ", ".join(
            f"{item.name}: recorded={item.recorded:.12f} reproduced={item.reproduced:.12f} "
            f"delta={item.delta:+.2e} tolerance={item.tolerance:g}"
            for item in divergences
        )
        raise MetricToleranceExceededError(
            f"Reproduction of run {recorded.run_id} drifted beyond tolerance {tolerance:g}: {details}"
        )

    return ReproductionResult(
        source_run_id=recorded.run_id,
        reproduction_run_id=handle.run_id,
        dataset=dataset,
        comparisons=comparisons,
        tolerance=tolerance,
    )


def _require_execution(execution: TrainingExecution, run_id: str) -> None:
    if not isinstance(execution, TrainingExecution):
        raise ReproductionError(
            f"The training function must return a TrainingExecution for run {run_id}, "
            f"received {type(execution).__name__}"
        )
    if execution.model is None:
        raise ReproductionError(f"The training function returned no model for run {run_id}")


def _required_tag(tags: Mapping[str, str], name: str, run_id: str) -> str:
    value = tags.get(name)
    if not value:
        raise ReproductionError(f"Run {run_id} is missing the required tag '{name}'")
    return value


def _resolve_dataset_path(tags: Mapping[str, str], repository_root: Path | None) -> Path:
    raw_path = tags.get(DATASET_PATH_TAG)
    raw_name = tags.get(DATASET_NAME_TAG)

    candidates: list[Path] = []
    if raw_path:
        candidate = Path(raw_path)
        if candidate.is_absolute():
            candidates.append(candidate)
        else:
            for root in _candidate_roots(repository_root):
                candidates.append(root / candidate)
    if raw_name:
        for root in _candidate_roots(repository_root):
            candidates.append(root / "datasets" / raw_name)

    for candidate in candidates:
        if candidate.is_file():
            return candidate.resolve()

    rendered = ", ".join(str(candidate) for candidate in candidates) or "no dataset path recorded"
    raise ReproductionError(f"Recorded dataset file could not be located. Tried: {rendered}")


def _candidate_roots(repository_root: Path | None) -> tuple[Path, ...]:
    roots: list[Path] = []
    if repository_root is not None:
        roots.append(repository_root.resolve())
    roots.append(Path(__file__).resolve().parents[2])
    roots.append(Path.cwd().resolve())
    unique: list[Path] = []
    for root in roots:
        if root not in unique:
            unique.append(root)
    return tuple(unique)


def _coerce_parameter(value: str) -> Any:
    for caster in (int, float):
        try:
            return caster(value)
        except ValueError:
            continue
    return value
