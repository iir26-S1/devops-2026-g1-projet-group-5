from __future__ import annotations

from pathlib import Path

import pytest

from skillgap_mlops import (
    DEFAULT_METRIC_TOLERANCE,
    ExperimentTracker,
    TrainingRunDefinition,
    compare_metrics,
    load_settings,
    read_recorded_run,
    reproduce_run,
    set_deterministic_seeds,
)
from skillgap_mlops.errors import (
    DatasetMismatchError,
    MetricToleranceExceededError,
    ReproductionError,
)
from training.reference_training import (
    REFERENCE_ALGORITHM,
    REFERENCE_HYPERPARAMETERS,
    train_reference_model,
)

MODEL_NAME = "skillgap-repro-classifier"
FIXTURE_DATASET_BYTES = (
    Path(__file__).resolve().parents[1] / "fixtures" / "reference_training_dataset.csv"
).read_bytes()


def _settings(store: Path):
    return load_settings(
        tracking_uri=f"sqlite:///{(store / 'mlflow.db').as_posix()}",
        artifact_root=store / "artifacts",
        experiment_name="skillgap-reproduction-tests",
    )


def _record(tracker: ExperimentTracker, dataset: Path, semantic_version: str = "v1.0.0"):
    execution = train_reference_model(dataset, REFERENCE_HYPERPARAMETERS, 42)
    return tracker.record_run(
        TrainingRunDefinition(
            dataset_path=dataset,
            algorithm=REFERENCE_ALGORITHM,
            hyperparameters=REFERENCE_HYPERPARAMETERS,
            random_seed=42,
            metrics=execution.metrics,
            model_name=MODEL_NAME,
            semantic_version=semantic_version,
        ),
        model=execution.model,
        input_example=execution.input_example,
    )


def test_reproduction_does_not_overwrite_the_registered_version(
    mlflow_store: Path, dataset_copy: Path
) -> None:
    tracker = ExperimentTracker(_settings(mlflow_store))
    handle = _record(tracker, dataset_copy)
    before = tracker.registry().list_versions(MODEL_NAME)

    reproduce_run(
        tracker=tracker,
        source_run_id=handle.run_id,
        trainer=train_reference_model,
        repository_root=mlflow_store,
    )

    after = tracker.registry().list_versions(MODEL_NAME)
    assert [item.registry_version for item in after] == [item.registry_version for item in before]
    assert after[0].run_id == handle.run_id


def test_reproduction_run_is_tagged_as_reproduction(mlflow_store: Path, dataset_copy: Path) -> None:
    tracker = ExperimentTracker(_settings(mlflow_store))
    handle = _record(tracker, dataset_copy)

    result = reproduce_run(
        tracker=tracker,
        source_run_id=handle.run_id,
        trainer=train_reference_model,
        repository_root=mlflow_store,
    )

    tags = tracker.client.get_run(result.reproduction_run_id).data.tags
    assert tags["skillgap.run_kind"] == "reproduction"
    assert tags["skillgap.source_run_id"] == handle.run_id
    assert tags["dataset.sha256"] == handle.dataset.sha256


def test_reproduction_reruns_with_recorded_parameters(mlflow_store: Path, dataset_copy: Path) -> None:
    tracker = ExperimentTracker(_settings(mlflow_store))
    execution = train_reference_model(
        dataset_copy, {"n_estimators": 40, "max_depth": 3, "min_samples_leaf": 5}, 11
    )
    handle = tracker.record_run(
        TrainingRunDefinition(
            dataset_path=dataset_copy,
            algorithm=REFERENCE_ALGORITHM,
            hyperparameters={"n_estimators": 40, "max_depth": 3, "min_samples_leaf": 5},
            random_seed=11,
            metrics=execution.metrics,
            model_name=MODEL_NAME,
            semantic_version="v3.0.0",
        ),
        model=execution.model,
        input_example=execution.input_example,
    )

    observed: dict[str, object] = {}

    def capturing_trainer(dataset, hyperparameters, random_seed):
        observed.update(hyperparameters=dict(hyperparameters), random_seed=random_seed)
        return train_reference_model(dataset, hyperparameters, random_seed)

    reproduce_run(
        tracker=tracker,
        source_run_id=handle.run_id,
        trainer=capturing_trainer,
        repository_root=mlflow_store,
    )

    assert observed["hyperparameters"] == {"n_estimators": 40, "max_depth": 3, "min_samples_leaf": 5}
    assert observed["random_seed"] == 11


def test_reproduction_locates_dataset_from_repository_relative_path(
    mlflow_store: Path, dataset_copy: Path
) -> None:
    dataset_copy.unlink()
    repository_relative = Path("datasets") / dataset_copy.name
    tracked_copy = mlflow_store / repository_relative
    tracked_copy.parent.mkdir(parents=True, exist_ok=True)
    tracked_copy.write_bytes(FIXTURE_DATASET_BYTES)

    tracker = ExperimentTracker(_settings(mlflow_store))
    execution = train_reference_model(tracked_copy, REFERENCE_HYPERPARAMETERS, 42)
    handle = tracker.record_run(
        TrainingRunDefinition(
            dataset_path=tracked_copy,
            algorithm=REFERENCE_ALGORITHM,
            hyperparameters=REFERENCE_HYPERPARAMETERS,
            random_seed=42,
            metrics=execution.metrics,
            model_name=MODEL_NAME,
            semantic_version="v6.0.0",
        ),
        model=execution.model,
        input_example=execution.input_example,
    )

    result = reproduce_run(
        tracker=tracker,
        source_run_id=handle.run_id,
        trainer=train_reference_model,
        repository_root=mlflow_store,
    )

    assert result.dataset.path == tracked_copy.resolve()
    assert result.is_deterministic


def test_same_seed_produces_identical_metrics_across_independent_runs(dataset_copy: Path) -> None:
    first = train_reference_model(dataset_copy, REFERENCE_HYPERPARAMETERS, 42)
    second = train_reference_model(dataset_copy, REFERENCE_HYPERPARAMETERS, 42)

    for metric in ("f1", "precision", "recall"):
        assert first.metrics[metric] == second.metrics[metric]


def test_different_seed_changes_the_holdout_split(dataset_copy: Path) -> None:
    first = train_reference_model(dataset_copy, REFERENCE_HYPERPARAMETERS, 42)
    second = train_reference_model(dataset_copy, REFERENCE_HYPERPARAMETERS, 7)

    assert first.metrics != second.metrics


def test_recorded_run_exposes_parameters_and_dataset_digest(mlflow_store: Path, dataset_copy: Path) -> None:
    tracker = ExperimentTracker(_settings(mlflow_store))
    handle = _record(tracker, dataset_copy)

    recorded = read_recorded_run(tracker.client, handle.run_id)

    assert recorded.dataset_sha256 == handle.dataset.sha256
    assert recorded.dataset_path == dataset_copy.resolve()
    assert recorded.random_seed == 42
    assert recorded.algorithm == REFERENCE_ALGORITHM
    assert recorded.hyperparameters == {name: int(value) for name, value in REFERENCE_HYPERPARAMETERS.items()}
    assert recorded.model_name == MODEL_NAME
    assert recorded.semantic_version == "v1.0.0"
    for metric in ("f1", "precision", "recall"):
        assert recorded.metrics[metric] == pytest.approx(handle.metrics[metric], abs=1e-9)


def test_reproduction_reproduces_identical_metrics(mlflow_store: Path, dataset_copy: Path) -> None:
    tracker = ExperimentTracker(_settings(mlflow_store))
    handle = _record(tracker, dataset_copy)

    result = reproduce_run(
        tracker=tracker,
        source_run_id=handle.run_id,
        trainer=train_reference_model,
        repository_root=mlflow_store,
    )

    assert result.is_deterministic
    assert result.reproduction_run_id != handle.run_id
    for comparison in result.comparisons:
        assert comparison.reproduced == pytest.approx(comparison.recorded, abs=DEFAULT_METRIC_TOLERANCE)

    reproduction_run = tracker.client.get_run(result.reproduction_run_id)
    assert reproduction_run.data.tags["skillgap.run_kind"] == "reproduction"
    assert reproduction_run.data.tags["skillgap.source_run_id"] == handle.run_id


def test_reproduction_blocks_on_modified_dataset(mlflow_store: Path, dataset_copy: Path) -> None:
    tracker = ExperimentTracker(_settings(mlflow_store))
    handle = _record(tracker, dataset_copy)

    original_rows = dataset_copy.read_text(encoding="utf-8").splitlines()
    dataset_copy.write_text(
        "\n".join([original_rows[0], original_rows[1].replace(",1", ",0")] + original_rows[2:]),
        encoding="utf-8",
    )

    with pytest.raises(DatasetMismatchError, match="Dataset hash mismatch"):
        reproduce_run(
            tracker=tracker,
            source_run_id=handle.run_id,
            trainer=train_reference_model,
            repository_root=mlflow_store,
        )


def test_reproduction_reports_missing_dataset(mlflow_store: Path, dataset_copy: Path) -> None:
    tracker = ExperimentTracker(_settings(mlflow_store))
    handle = _record(tracker, dataset_copy)
    dataset_copy.unlink()

    with pytest.raises(ReproductionError, match="could not be located"):
        reproduce_run(
            tracker=tracker,
            source_run_id=handle.run_id,
            trainer=train_reference_model,
            repository_root=mlflow_store,
        )


def test_reproduction_detects_divergent_metrics(mlflow_store: Path, dataset_copy: Path) -> None:
    tracker = ExperimentTracker(_settings(mlflow_store))
    handle = _record(tracker, dataset_copy, semantic_version="v2.0.0")

    def drifting_trainer(dataset, hyperparameters, random_seed):
        execution = train_reference_model(dataset, hyperparameters, random_seed)
        drifted = {name: max(0.0, value - 0.25) for name, value in execution.metrics.items()}
        return type(execution)(model=execution.model, metrics=drifted, input_example=execution.input_example)

    with pytest.raises(MetricToleranceExceededError, match="drifted beyond tolerance"):
        reproduce_run(
            tracker=tracker,
            source_run_id=handle.run_id,
            trainer=drifting_trainer,
            tolerance=1e-6,
            repository_root=mlflow_store,
        )


def test_reproduction_honours_wider_tolerance(mlflow_store: Path, dataset_copy: Path) -> None:
    tracker = ExperimentTracker(_settings(mlflow_store))
    handle = _record(tracker, dataset_copy)

    def slightly_drifting_trainer(dataset, hyperparameters, random_seed):
        execution = train_reference_model(dataset, hyperparameters, random_seed)
        drifted = {name: value + 0.01 for name, value in execution.metrics.items()}
        return type(execution)(model=execution.model, metrics=drifted, input_example=execution.input_example)

    result = reproduce_run(
        tracker=tracker,
        source_run_id=handle.run_id,
        trainer=slightly_drifting_trainer,
        tolerance=0.05,
        repository_root=mlflow_store,
    )

    assert result.is_deterministic
    assert all(comparison.delta == pytest.approx(0.01, abs=1e-9) for comparison in result.comparisons)


def test_reproduction_requires_known_run(mlflow_store: Path) -> None:
    tracker = ExperimentTracker(_settings(mlflow_store))

    with pytest.raises(ReproductionError, match="Unable to read MLflow run"):
        reproduce_run(
            tracker=tracker,
            source_run_id="0" * 32,
            trainer=train_reference_model,
            repository_root=mlflow_store,
        )


def test_compare_metrics_reports_deltas() -> None:
    comparisons = compare_metrics(
        {"f1": 0.8, "precision": 0.7, "recall": 0.6},
        {"f1": 0.8, "precision": 0.7000001, "recall": 0.6},
        tolerance=1e-6,
    )

    assert [comparison.name for comparison in comparisons] == ["f1", "precision", "recall"]
    assert comparisons[1].delta == pytest.approx(1e-7, abs=1e-12)
    assert all(comparison.within_tolerance for comparison in comparisons)


def test_compare_metrics_rejects_negative_tolerance() -> None:
    identical = {"f1": 1.0, "precision": 1.0, "recall": 1.0}
    with pytest.raises(ReproductionError, match="non-negative"):
        compare_metrics(identical, identical, -1)


def test_set_deterministic_seeds_is_repeatable() -> None:
    import random

    import numpy as np

    set_deterministic_seeds(7)
    first = (random.random(), float(np.random.rand()))
    set_deterministic_seeds(7)
    second = (random.random(), float(np.random.rand()))

    assert first == second
