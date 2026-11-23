from __future__ import annotations

from pathlib import Path

import mlflow
import pytest
from mlflow.exceptions import MlflowException
from mlflow.tracking import MlflowClient

from skillgap_mlops import (
    ExperimentTracker,
    TrainingRunDefinition,
    load_settings,
    validate_evaluation_metrics,
    validate_hyperparameters,
)
from skillgap_mlops.artifacts import (
    find_logged_model_id,
    list_logged_model_artifact_paths,
    list_run_artifact_paths,
)
from skillgap_mlops.errors import ExperimentTrackingError, ModelRegistrationError
from skillgap_mlops.tags import (
    ALGORITHM_TAG,
    DATASET_HASH_TAG,
    DATASET_NAME_TAG,
    DATASET_PATH_TAG,
    DATASET_VERSION_TAG,
    MODEL_PARAMETER_NAME,
    RANDOM_SEED_PARAMETER,
    RUN_KIND_TAG,
    SEMANTIC_VERSION_TAG,
)
from training.reference_training import (
    REFERENCE_ALGORITHM,
    REFERENCE_HYPERPARAMETERS,
    train_reference_model,
)


def _settings(store: Path):
    return load_settings(
        tracking_uri=f"sqlite:///{(store / 'mlflow.db').as_posix()}",
        artifact_root=store / "artifacts",
        experiment_name="skillgap-tracking-tests",
    )


def _definition(dataset: Path, **overrides) -> TrainingRunDefinition:
    execution = train_reference_model(dataset, REFERENCE_HYPERPARAMETERS, 42)
    base = TrainingRunDefinition(
        dataset_path=dataset,
        algorithm=REFERENCE_ALGORITHM,
        hyperparameters=REFERENCE_HYPERPARAMETERS,
        random_seed=42,
        metrics=execution.metrics,
        model_name="skillgap-test-classifier",
        semantic_version="v1.0.0",
        run_name="unit-training-run",
    )
    values = {
        "dataset_path": base.dataset_path,
        "algorithm": base.algorithm,
        "hyperparameters": base.hyperparameters,
        "random_seed": base.random_seed,
        "metrics": base.metrics,
        "model_name": base.model_name,
        "semantic_version": base.semantic_version,
        "run_name": base.run_name,
    }
    values.update(overrides)
    return TrainingRunDefinition(**values)


def test_training_run_logs_parameters_metrics_dataset_and_model(
    mlflow_store: Path, dataset_copy: Path
) -> None:
    tracker = ExperimentTracker(_settings(mlflow_store))
    execution = train_reference_model(dataset_copy, REFERENCE_HYPERPARAMETERS, 42)

    handle = tracker.record_run(_definition(dataset_copy), execution.model, execution.input_example)

    client = MlflowClient()
    run = client.get_run(handle.run_id)
    params = run.data.params
    tags = run.data.tags
    metrics = run.data.metrics

    for name, value in REFERENCE_HYPERPARAMETERS.items():
        assert params[name] == str(value)
    assert params[RANDOM_SEED_PARAMETER] == "42"
    assert params[MODEL_PARAMETER_NAME] == REFERENCE_ALGORITHM

    assert tags[DATASET_HASH_TAG] == handle.dataset.sha256
    assert tags[DATASET_VERSION_TAG] == handle.dataset.sha256[:12]
    assert tags[DATASET_NAME_TAG] == dataset_copy.name
    assert tags[DATASET_PATH_TAG].endswith(dataset_copy.name)
    assert tags[ALGORITHM_TAG] == REFERENCE_ALGORITHM
    assert tags[RUN_KIND_TAG] == "training"
    assert tags[SEMANTIC_VERSION_TAG] == "v1.0.0"

    assert set(metrics) >= {"f1", "precision", "recall"}
    for name in ("f1", "precision", "recall"):
        assert metrics[name] == pytest.approx(execution.metrics[name], abs=1e-9)

    assert handle.experiment_name == "skillgap-tracking-tests"
    assert handle.registered.semantic_version == "v1.0.0"
    assert handle.registered.run_id == handle.run_id


def test_run_artifacts_include_model_and_dataset_manifest(mlflow_store: Path, dataset_copy: Path) -> None:
    tracker = ExperimentTracker(_settings(mlflow_store))
    execution = train_reference_model(dataset_copy, REFERENCE_HYPERPARAMETERS, 42)
    handle = tracker.record_run(_definition(dataset_copy), execution.model)

    run_artifacts = list_run_artifact_paths(tracker.client, handle.run_id)
    assert "dataset" in run_artifacts

    model_id = find_logged_model_id(tracker.client, handle.run_id)
    model_files = list_logged_model_artifact_paths(tracker.client, model_id)
    assert "MLmodel" in model_files
    assert any(name.endswith((".pkl", ".skops")) for name in model_files)

    manifest_path = tracker.client.download_artifacts(
        handle.run_id, "dataset/dataset.json", dst_path=str(mlflow_store / "downloads")
    )
    assert Path(manifest_path).is_file()


def test_recorded_model_can_be_reloaded_from_registry(mlflow_store: Path, dataset_copy: Path) -> None:
    tracker = ExperimentTracker(_settings(mlflow_store))
    execution = train_reference_model(dataset_copy, REFERENCE_HYPERPARAMETERS, 42)
    handle = tracker.record_run(_definition(dataset_copy), execution.model)

    loaded = tracker.registry().load("skillgap-test-classifier", "v1.0.0")

    predictions = loaded.predict(execution.input_example)
    assert len(predictions) == len(execution.input_example)
    assert handle.registered.registry_version.isdigit()


def test_duplicate_semantic_version_is_rejected(mlflow_store: Path, dataset_copy: Path) -> None:
    tracker = ExperimentTracker(_settings(mlflow_store))
    execution = train_reference_model(dataset_copy, REFERENCE_HYPERPARAMETERS, 42)
    tracker.record_run(_definition(dataset_copy), execution.model)

    second_execution = train_reference_model(dataset_copy, REFERENCE_HYPERPARAMETERS, 7)
    with pytest.raises(ModelRegistrationError, match="already registered"):
        tracker.record_run(_definition(dataset_copy, random_seed=7), second_execution.model)


def test_distinct_semantic_versions_coexist(mlflow_store: Path, dataset_copy: Path) -> None:
    tracker = ExperimentTracker(_settings(mlflow_store))
    execution = train_reference_model(dataset_copy, REFERENCE_HYPERPARAMETERS, 42)
    tracker.record_run(_definition(dataset_copy), execution.model)
    second = tracker.record_run(
        _definition(dataset_copy, semantic_version="v1.1.0", run_name="second"),
        execution.model,
    )

    versions = tracker.registry().list_versions("skillgap-test-classifier")
    assert [item.semantic_version for item in versions] == ["v1.0.0", "v1.1.0"]
    assert second.registered.registry_version == "2"


def test_registry_lookup_returns_run_and_dataset_metadata(mlflow_store: Path, dataset_copy: Path) -> None:
    tracker = ExperimentTracker(_settings(mlflow_store))
    execution = train_reference_model(dataset_copy, REFERENCE_HYPERPARAMETERS, 42)
    handle = tracker.record_run(_definition(dataset_copy), execution.model)

    artifact = tracker.registry().find_by_semantic_version("skillgap-test-classifier", "v1.0.0")
    version = tracker.client.get_model_version(artifact.model_name, artifact.registry_version)

    assert artifact.run_id == handle.run_id
    assert version.tags[DATASET_HASH_TAG] == handle.dataset.sha256
    assert version.tags[SEMANTIC_VERSION_TAG] == "v1.0.0"


def test_unknown_semantic_version_is_reported(mlflow_store: Path, dataset_copy: Path) -> None:
    tracker = ExperimentTracker(_settings(mlflow_store))
    execution = train_reference_model(dataset_copy, REFERENCE_HYPERPARAMETERS, 42)
    tracker.record_run(_definition(dataset_copy), execution.model)

    with pytest.raises(ModelRegistrationError, match="No model version registered"):
        tracker.registry().find_by_semantic_version("skillgap-test-classifier", "v9.9.9")


def test_invalid_semantic_version_is_rejected_before_logging(mlflow_store: Path, dataset_copy: Path) -> None:
    tracker = ExperimentTracker(_settings(mlflow_store))
    execution = train_reference_model(dataset_copy, REFERENCE_HYPERPARAMETERS, 42)

    with pytest.raises(Exception, match="MAJOR.MINOR.PATCH"):
        tracker.record_run(_definition(dataset_copy, semantic_version="1.0.0"), execution.model)


def test_missing_dataset_fails_before_any_run_is_created(mlflow_store: Path, tmp_path: Path) -> None:
    tracker = ExperimentTracker(_settings(mlflow_store))

    with pytest.raises(Exception, match="not found"):
        tracker.record_run(_definition(tmp_path / "absent.csv"), model=object(), input_example=None)

    assert tracker.client.search_runs([tracker.experiment_id]) == []


def test_metrics_without_f1_are_rejected() -> None:
    with pytest.raises(ExperimentTrackingError, match="Missing required evaluation metrics"):
        validate_evaluation_metrics({"precision": 0.5, "recall": 0.5})


def test_metric_outside_unit_interval_is_rejected() -> None:
    with pytest.raises(ExperimentTrackingError, match="within \\[0, 1\\]"):
        validate_evaluation_metrics({"f1": 1.4, "precision": 0.5, "recall": 0.5})


def test_boolean_metric_is_rejected() -> None:
    with pytest.raises(ExperimentTrackingError, match="must be numeric"):
        validate_evaluation_metrics({"f1": True, "precision": 0.5, "recall": 0.5})


def test_hyperparameters_reject_nested_values() -> None:
    with pytest.raises(ExperimentTrackingError, match="must be a string, integer, float or boolean"):
        validate_hyperparameters({"nested": {"a": 1}})


def test_hyperparameters_normalise_booleans() -> None:
    assert validate_hyperparameters({"flag": True, "count": 3}) == {"flag": "true", "count": 3}


def test_registration_failure_rolls_back_the_partially_tagged_version(
    mlflow_store: Path, dataset_copy: Path, monkeypatch
) -> None:
    tracker = ExperimentTracker(_settings(mlflow_store))
    execution = train_reference_model(dataset_copy, REFERENCE_HYPERPARAMETERS, 42)
    client = tracker.client

    original_set_tag = client.set_model_version_tag

    def failing_set_tag(name, version, key, value):
        if key == "dataset.version":
            raise MlflowException("simulated tagging failure")
        return original_set_tag(name, version, key, value)

    monkeypatch.setattr(client, "set_model_version_tag", failing_set_tag)

    with pytest.raises(ModelRegistrationError, match="Unable to tag model version"):
        tracker.record_run(_definition(dataset_copy), execution.model)

    monkeypatch.setattr(client, "set_model_version_tag", original_set_tag)
    assert tracker.client.search_model_versions("name = 'skillgap-test-classifier'") == []


def test_two_models_with_same_name_reuse_the_registered_model(
    mlflow_store: Path, dataset_copy: Path
) -> None:
    tracker = ExperimentTracker(_settings(mlflow_store))
    execution = train_reference_model(dataset_copy, REFERENCE_HYPERPARAMETERS, 42)
    tracker.record_run(_definition(dataset_copy), execution.model)
    second = tracker.record_run(_definition(dataset_copy, semantic_version="v2.0.0"), execution.model)

    assert second.registered is not None
    assert second.registered.registry_version == "2"


def test_registration_forwards_the_logged_model_id(mlflow_store: Path, dataset_copy: Path) -> None:
    """A bare models:/ source is rejected by an MLflow tracking server, so model_id must be sent."""

    tracker = ExperimentTracker(_settings(mlflow_store))
    execution = train_reference_model(dataset_copy, REFERENCE_HYPERPARAMETERS, 42)

    observed: dict[str, object] = {}
    original = MlflowClient.create_model_version

    def recording_create_model_version(client_self, **kwargs):
        observed.update(kwargs)
        return original(client_self, **kwargs)

    MlflowClient.create_model_version = recording_create_model_version  # type: ignore[method-assign]
    try:
        tracker.record_run(_definition(dataset_copy), execution.model)
    finally:
        MlflowClient.create_model_version = original  # type: ignore[method-assign]

    assert str(observed["model_id"]).startswith("m-")
    assert str(observed["source"]).startswith("models:/m-")


def test_tracking_uri_is_applied(mlflow_store: Path) -> None:
    settings = _settings(mlflow_store)
    ExperimentTracker(settings)

    assert mlflow.get_tracking_uri() == settings.tracking_uri
    assert settings.artifact_root.is_dir()
