from __future__ import annotations

from pathlib import Path

import pytest

from skillgap_mlops import ExperimentTracker, TrainingRunDefinition, load_settings
from skillgap_mlops.artifacts import (
    find_logged_model_id,
    list_logged_model_artifact_paths,
    list_run_artifact_paths,
)
from skillgap_mlops.tags import DATASET_HASH_TAG, SEMANTIC_VERSION_TAG
from training.reference_training import (
    REFERENCE_ALGORITHM,
    REFERENCE_HYPERPARAMETERS,
    train_reference_model,
)


def test_end_to_end_training_run_is_fully_traceable(mlflow_store: Path, dataset_copy: Path) -> None:
    settings = load_settings(
        tracking_uri=f"sqlite:///{(mlflow_store / 'mlflow.db').as_posix()}",
        artifact_root=mlflow_store / "artifacts",
        experiment_name="skillgap-e2e",
    )
    tracker = ExperimentTracker(settings, repository_root=mlflow_store)

    execution = train_reference_model(dataset_copy, REFERENCE_HYPERPARAMETERS, 2026)
    handle = tracker.record_run(
        TrainingRunDefinition(
            dataset_path=dataset_copy,
            algorithm=REFERENCE_ALGORITHM,
            hyperparameters=REFERENCE_HYPERPARAMETERS,
            random_seed=2026,
            metrics=execution.metrics,
            model_name="skillgap-e2e-classifier",
            semantic_version="v1.0.0",
            run_name="e2e-run",
        ),
        model=execution.model,
        input_example=execution.input_example,
    )

    run = tracker.client.get_run(handle.run_id)
    model_files = list_logged_model_artifact_paths(
        tracker.client, find_logged_model_id(tracker.client, handle.run_id)
    )
    run_artifacts = list_run_artifact_paths(tracker.client, handle.run_id)
    model_version = tracker.client.get_model_version(
        handle.registered.model_name, handle.registered.registry_version
    )

    assert run.data.tags[DATASET_HASH_TAG] == handle.dataset.sha256
    assert run.data.tags[SEMANTIC_VERSION_TAG] == "v1.0.0"
    assert run.data.params["random_seed"] == "2026"
    assert {"f1", "precision", "recall"} <= set(run.data.metrics)
    assert "dataset" in run_artifacts
    assert "MLmodel" in model_files
    assert model_version.version == int(handle.registered.registry_version)
    assert model_version.run_id == handle.run_id


def test_environment_metadata_records_dependencies(mlflow_store: Path, dataset_copy: Path) -> None:
    tracker = ExperimentTracker(
        load_settings(
            tracking_uri=f"sqlite:///{(mlflow_store / 'mlflow.db').as_posix()}",
            artifact_root=mlflow_store / "artifacts",
            experiment_name="skillgap-env",
        )
    )
    execution = train_reference_model(dataset_copy, REFERENCE_HYPERPARAMETERS, 1)
    handle = tracker.record_run(
        TrainingRunDefinition(
            dataset_path=dataset_copy,
            algorithm=REFERENCE_ALGORITHM,
            hyperparameters=REFERENCE_HYPERPARAMETERS,
            random_seed=1,
            metrics=execution.metrics,
            model_name="skillgap-env-classifier",
            semantic_version="v0.1.0",
        ),
        model=execution.model,
    )

    tags = tracker.client.get_run(handle.run_id).data.tags
    assert tags["env.python"]
    assert tags["env.mlflow"]
    assert tags["env.scikit_learn"]


def test_boolean_hyperparameter_is_recorded_as_lowercase(mlflow_store: Path, dataset_copy: Path) -> None:
    tracker = ExperimentTracker(
        load_settings(
            tracking_uri=f"sqlite:///{(mlflow_store / 'mlflow.db').as_posix()}",
            artifact_root=mlflow_store / "artifacts",
            experiment_name="skillgap-params",
        )
    )
    execution = train_reference_model(dataset_copy, REFERENCE_HYPERPARAMETERS, 3)
    handle = tracker.record_run(
        TrainingRunDefinition(
            dataset_path=dataset_copy,
            algorithm=REFERENCE_ALGORITHM,
            hyperparameters={**REFERENCE_HYPERPARAMETERS, "warm_start": False},
            random_seed=3,
            metrics=execution.metrics,
            model_name="skillgap-params-classifier",
            semantic_version="v0.2.0",
        ),
        model=execution.model,
    )

    assert tracker.client.get_run(handle.run_id).data.params["warm_start"] == "false"


def test_extra_artifacts_are_uploaded(mlflow_store: Path, dataset_copy: Path, tmp_path: Path) -> None:
    note = tmp_path / "training-note.txt"
    note.write_text("reference pipeline", encoding="utf-8")

    tracker = ExperimentTracker(
        load_settings(
            tracking_uri=f"sqlite:///{(mlflow_store / 'mlflow.db').as_posix()}",
            artifact_root=mlflow_store / "artifacts",
            experiment_name="skillgap-artifacts",
        )
    )
    execution = train_reference_model(dataset_copy, REFERENCE_HYPERPARAMETERS, 5)
    handle = tracker.record_run(
        TrainingRunDefinition(
            dataset_path=dataset_copy,
            algorithm=REFERENCE_ALGORITHM,
            hyperparameters=REFERENCE_HYPERPARAMETERS,
            random_seed=5,
            metrics=execution.metrics,
            model_name="skillgap-artifacts-classifier",
            semantic_version="v0.3.0",
        ),
        model=execution.model,
        extra_artifacts=[note],
    )

    artifacts = set(list_run_artifact_paths(tracker.client, handle.run_id))
    assert "training-note.txt" in artifacts


def test_missing_extra_artifact_fails_explicitly(
    mlflow_store: Path, dataset_copy: Path, tmp_path: Path
) -> None:
    tracker = ExperimentTracker(
        load_settings(
            tracking_uri=f"sqlite:///{(mlflow_store / 'mlflow.db').as_posix()}",
            artifact_root=mlflow_store / "artifacts",
            experiment_name="skillgap-artifacts-fail",
        )
    )
    execution = train_reference_model(dataset_copy, REFERENCE_HYPERPARAMETERS, 5)

    with pytest.raises(Exception, match="Extra artifact not found"):
        tracker.record_run(
            TrainingRunDefinition(
                dataset_path=dataset_copy,
                algorithm=REFERENCE_ALGORITHM,
                hyperparameters=REFERENCE_HYPERPARAMETERS,
                random_seed=5,
                metrics=execution.metrics,
                model_name="skillgap-artifacts-fail-classifier",
                semantic_version="v0.4.0",
            ),
            model=execution.model,
            extra_artifacts=[tmp_path / "missing.txt"],
        )
