"""End-to-end integration with the real US-16 MLflow Model Registry.

Every test runs against an isolated local SQLite tracking store created in ``tmp_path``,
so no shared or production server is touched.

Approval is earned by evaluating **the registry artifact itself**: the request names a
model and a semantic version, the runner resolves that version once through US-16 and
scores the model it loaded. The published tag therefore lands on a version whose content
was measurably evaluated, not on a local file that merely behaved similarly.
"""

from __future__ import annotations

import json
from pathlib import Path

import joblib
import mlflow
import pandas as pd
import pytest
from sklearn.ensemble import RandomForestClassifier

from conftest import EVALUATION_CSV, FEATURE_CONTRACT, TRAINING_CSV
from skillgap_evaluation import (
    APPROVAL_STATUS_TAG,
    APPROVED_STATUS,
    EvaluationRegistryError,
    EvaluationRequest,
    FeatureContract,
    JsonRecordPublisher,
    MlflowRegistryPublisher,
    PublisherError,
    run_evaluation,
)

FEATURE_ORDER = (
    "current_level",
    "target_level",
    "deficit",
    "exercise_minutes",
    "prior_completions",
)
MODEL_NAME = "skillgap-integration-candidate"


def _tracking_uri(root: Path) -> str:
    database = root / "mlflow.db"
    database.parent.mkdir(parents=True, exist_ok=True)
    return f"sqlite:///{database.as_posix()}"


@pytest.fixture()
def registry(tmp_path: Path):
    """A real MlflowClient bound to an isolated local store."""

    from mlflow.tracking import MlflowClient

    root = tmp_path / "registry"
    root.mkdir(parents=True, exist_ok=True)
    uri = _tracking_uri(root)
    mlflow.set_tracking_uri(uri)
    return MlflowClient(tracking_uri=uri)


def _weak_model(seed: int) -> RandomForestClassifier:
    frame = pd.read_csv(TRAINING_CSV)
    model = RandomForestClassifier(max_depth=1, random_state=seed, n_jobs=1)
    return model.fit(frame[list(FEATURE_ORDER)], frame["label"])


def _strong_model(seed: int) -> RandomForestClassifier:
    frame = pd.read_csv(TRAINING_CSV)
    model = RandomForestClassifier(n_estimators=80, random_state=seed, n_jobs=1)
    return model.fit(frame[list(FEATURE_ORDER)], frame["label"])


def _register(registry, model, artifact_root: Path, semantic_version: str, name: str = MODEL_NAME):
    """Register a real trained model through the US-16 ExperimentTracker."""

    from skillgap_mlops import ExperimentTracker, TrainingRunDefinition
    from skillgap_mlops.settings import MlflowSettings

    settings = MlflowSettings(
        tracking_uri=registry.tracking_uri,
        artifact_root=artifact_root,
        experiment_name="skillgap-us17-integration",
    )
    tracker = ExperimentTracker(settings)
    return tracker.record_run(
        definition=TrainingRunDefinition(
            dataset_path=TRAINING_CSV,
            algorithm="sklearn.RandomForestClassifier",
            hyperparameters={"n_estimators": 80, "min_samples_leaf": 2},
            random_seed=11,
            metrics={"f1": 0.9, "precision": 0.9, "recall": 0.9},
            model_name=name,
            semantic_version=semantic_version,
        ),
        model=model,
    )


def _baseline_path(tmp_path: Path, seed: int = 7) -> Path:
    frame = pd.read_csv(TRAINING_CSV)
    baseline = RandomForestClassifier(max_depth=1, random_state=seed, n_jobs=1)
    baseline.fit(frame[list(FEATURE_ORDER)], frame["label"])
    path = tmp_path / f"baseline_{seed}.joblib"
    joblib.dump(baseline, path)
    return path


def _registry_request(registry, model_name: str, semantic_version: str, baseline: Path):
    return EvaluationRequest(
        registry_model_name=model_name,
        registry_semantic_version=semantic_version,
        mlflow_client=registry,
        baseline_path=baseline,
        dataset_path=EVALUATION_CSV,
    )


# --- approved path (registry-resolved) ------------------------------------------------


def test_full_flow_approves_the_registry_artifact_it_evaluated(tmp_path: Path, registry) -> None:
    artifact_root = tmp_path / "artifacts"
    handle = _register(registry, _strong_model(11), artifact_root, "v1.0.0")
    registry_version = handle.registered.registry_version

    outcome = run_evaluation(
        _registry_request(registry, MODEL_NAME, "v1.0.0", _baseline_path(tmp_path)),
        MlflowRegistryPublisher(model_name=MODEL_NAME, semantic_version="v1.0.0", client=registry),
    )

    assert outcome.decision.approved is True
    assert outcome.record["candidate"]["provenance"]["source"] == "mlflow-registry"
    assert outcome.record["candidate"]["provenance"]["registryVersion"] == registry_version

    version = registry.get_model_version(MODEL_NAME, registry_version)
    assert version.tags[APPROVAL_STATUS_TAG] == APPROVED_STATUS
    assert version.tags["skillgap.evaluation.semantic_version"] == "v1.0.0"
    assert version.tags["skillgap.evaluation.dataset_sha256"] == outcome.dataset.sha256
    assert outcome.published_to == f"{MODEL_NAME}/{registry_version}"


def test_registry_mode_scores_the_registered_artifact_not_a_local_file(
    tmp_path: Path, registry
) -> None:
    """The scored model is the registry model: a strong local file cannot influence it."""

    artifact_root = tmp_path / "artifacts"
    weak = _weak_model(21)
    _register(registry, weak, artifact_root, "v2.0.0")

    # A strong local file exists but is never passed to the evaluation.
    strong_path = tmp_path / "strong_ignored.joblib"
    joblib.dump(_strong_model(21), strong_path)

    outcome = run_evaluation(
        _registry_request(registry, MODEL_NAME, "v2.0.0", _baseline_path(tmp_path)),
        JsonRecordPublisher(tmp_path / "evidence.json"),
    )

    weak_accuracy = (weak.predict(pd.read_csv(EVALUATION_CSV)[list(FEATURE_ORDER)].to_numpy(float))
                     == pd.read_csv(EVALUATION_CSV)["label"].to_numpy()).mean()
    assert outcome.decision.candidate_accuracy == pytest.approx(weak_accuracy)


def test_approval_writes_only_the_targeted_version(tmp_path: Path, registry) -> None:
    artifact_root = tmp_path / "artifacts"
    first = _register(registry, _strong_model(31), artifact_root, "v1.0.0")
    second = _register(registry, _strong_model(31), artifact_root, "v2.0.0")
    assert first.registered.registry_version != second.registered.registry_version

    run_evaluation(
        _registry_request(registry, MODEL_NAME, "v2.0.0", _baseline_path(tmp_path)),
        MlflowRegistryPublisher(model_name=MODEL_NAME, semantic_version="v2.0.0", client=registry),
    )

    approved = registry.get_model_version(MODEL_NAME, second.registered.registry_version)
    untouched = registry.get_model_version(MODEL_NAME, first.registered.registry_version)
    assert approved.tags[APPROVAL_STATUS_TAG] == APPROVED_STATUS
    assert APPROVAL_STATUS_TAG not in untouched.tags


# --- rejected path -------------------------------------------------------------------


def test_rejected_candidate_never_writes_a_tag(tmp_path: Path, registry) -> None:
    artifact_root = tmp_path / "artifacts"
    handle = _register(registry, _weak_model(41), artifact_root, "v4.0.0")
    registry_version = handle.registered.registry_version
    tags_before = registry.get_model_version(MODEL_NAME, registry_version).tags

    strong_baseline = tmp_path / "baseline_strong.joblib"
    joblib.dump(_strong_model(41), strong_baseline)

    with pytest.raises(PublisherError, match="refuses to publish a rejected candidate"):
        run_evaluation(
            _registry_request(registry, MODEL_NAME, "v4.0.0", strong_baseline),
            MlflowRegistryPublisher(
                model_name=MODEL_NAME, semantic_version="v4.0.0", client=registry
            ),
        )

    tags_after = registry.get_model_version(MODEL_NAME, registry_version).tags
    assert APPROVAL_STATUS_TAG not in tags_after
    assert tags_before == tags_after


def test_rejected_candidate_leaves_production_version_untouched(tmp_path: Path, registry) -> None:
    artifact_root = tmp_path / "artifacts"
    production = _register(registry, _strong_model(51), artifact_root, "v1.0.0")
    production_version = production.registered.registry_version
    registry.set_model_version_tag(
        MODEL_NAME, production_version, APPROVAL_STATUS_TAG, APPROVED_STATUS
    )
    before = registry.get_model_version(MODEL_NAME, production_version).tags

    _register(registry, _weak_model(51), artifact_root, "v5.0.0")
    with pytest.raises(PublisherError):
        run_evaluation(
            _registry_request(registry, MODEL_NAME, "v5.0.0", _baseline_path(tmp_path, 51)),
            MlflowRegistryPublisher(
                model_name=MODEL_NAME, semantic_version="v5.0.0", client=registry
            ),
        )

    assert registry.get_model_version(MODEL_NAME, production_version).tags == before


# --- failure paths -------------------------------------------------------------------


def test_unknown_semantic_version_fails_explicitly(tmp_path: Path, registry) -> None:
    _register(registry, _strong_model(61), tmp_path / "artifacts", "v1.0.0")

    with pytest.raises(EvaluationRegistryError, match="Unable to load model"):
        run_evaluation(
            _registry_request(registry, MODEL_NAME, "v9.9.9", _baseline_path(tmp_path)),
            JsonRecordPublisher(tmp_path / "evidence.json"),
        )


def test_write_failure_on_a_proof_tag_is_reported(tmp_path: Path, registry, monkeypatch) -> None:
    _register(registry, _strong_model(71), tmp_path / "artifacts", "v1.0.0")
    outcome_holder: dict[str, object] = {}

    original = registry.set_model_version_tag
    calls: list[str] = []

    def fail_second(name, version, key, value):
        calls.append(key)
        if len(calls) == 2:
            raise RuntimeError("simulated registry outage on proof tag")
        return original(name, version, key, value)

    monkeypatch.setattr(registry, "set_model_version_tag", fail_second)

    with pytest.raises(EvaluationRegistryError, match="Unable to write tag"):
        run_evaluation(
            _registry_request(registry, MODEL_NAME, "v1.0.0", _baseline_path(tmp_path)),
            MlflowRegistryPublisher(model_name=MODEL_NAME, semantic_version="v1.0.0", client=registry),
        )

    monkeypatch.undo()
    version = registry.search_model_versions(f"name='{MODEL_NAME}'")[0]
    tags = registry.get_model_version(MODEL_NAME, version.version).tags
    assert APPROVAL_STATUS_TAG not in tags
    del outcome_holder


def test_status_is_written_last_after_every_proof_tag(tmp_path: Path, registry, monkeypatch) -> None:
    """Ordering guarantee: `candidate-approved` is the final tag written."""

    _register(registry, _strong_model(81), tmp_path / "artifacts", "v1.0.0")

    order: list[str] = []
    original = registry.set_model_version_tag

    def record(name, version, key, value):
        order.append(key)
        return original(name, version, key, value)

    monkeypatch.setattr(registry, "set_model_version_tag", record)
    run_evaluation(
        _registry_request(registry, MODEL_NAME, "v1.0.0", _baseline_path(tmp_path)),
        MlflowRegistryPublisher(model_name=MODEL_NAME, semantic_version="v1.0.0", client=registry),
    )

    assert order[-1] == APPROVAL_STATUS_TAG
    assert APPROVAL_STATUS_TAG not in order[:-1]
    assert len(order) >= 8


def test_failed_readback_withdraws_the_approval_status(tmp_path: Path, registry, monkeypatch) -> None:
    """A status that cannot be read back is explicitly withdrawn, never left approved."""

    _register(registry, _strong_model(91), tmp_path / "artifacts", "v1.0.0")
    original = registry.set_model_version_tag

    def drop_status(name, version, key, value):
        if key == APPROVAL_STATUS_TAG and value == APPROVED_STATUS:
            return None  # simulate a lost write
        return original(name, version, key, value)

    monkeypatch.setattr(registry, "set_model_version_tag", drop_status)

    with pytest.raises(EvaluationRegistryError, match="Approval tag verification failed"):
        run_evaluation(
            _registry_request(registry, MODEL_NAME, "v1.0.0", _baseline_path(tmp_path)),
            MlflowRegistryPublisher(model_name=MODEL_NAME, semantic_version="v1.0.0", client=registry),
        )

    monkeypatch.undo()
    version = registry.search_model_versions(f"name='{MODEL_NAME}'")[0]
    tags = registry.get_model_version(MODEL_NAME, version.version).tags
    assert tags.get(APPROVAL_STATUS_TAG) != APPROVED_STATUS


def test_withdrawal_failure_is_reported_as_critical(tmp_path: Path, registry, monkeypatch) -> None:
    """If cleanup itself fails, the error must say so instead of pretending success."""

    _register(registry, _strong_model(101), tmp_path / "artifacts", "v1.0.0")

    def always_explode(*_args, **_kwargs):
        raise RuntimeError("registry unavailable")

    monkeypatch.setattr(registry, "set_model_version_tag", always_explode)

    with pytest.raises(EvaluationRegistryError):
        run_evaluation(
            _registry_request(registry, MODEL_NAME, "v1.0.0", _baseline_path(tmp_path)),
            MlflowRegistryPublisher(model_name=MODEL_NAME, semantic_version="v1.0.0", client=registry),
        )


# --- local-file mode stays available --------------------------------------------------


def test_local_file_mode_still_evaluates_without_publication(tmp_path: Path) -> None:
    frame = pd.read_csv(TRAINING_CSV)
    candidate = _strong_model(111)
    candidate_path = tmp_path / "candidate.joblib"
    joblib.dump(candidate, candidate_path)

    outcome = run_evaluation(
        EvaluationRequest(
            candidate_path=candidate_path,
            baseline_path=_baseline_path(tmp_path, 111),
            dataset_path=EVALUATION_CSV,
        ),
        JsonRecordPublisher(tmp_path / "evidence.json"),
    )

    assert outcome.decision.approved is True
    assert outcome.record["candidate"]["provenance"]["source"] == "local-file"
    assert (tmp_path / "evidence.json").is_file()
    del frame


def test_every_write_failure_point_leaves_the_version_not_approved(
    tmp_path: Path, registry
) -> None:
    """Fail each of the nine tag writes in turn; none may leave an approved status."""

    artifact_root = tmp_path / "artifacts"
    handle = _register(registry, _strong_model(131), artifact_root, "v1.0.0")
    registry_version = handle.registered.registry_version
    contract = FeatureContract.from_file(FEATURE_CONTRACT)

    baseline = _baseline_path(tmp_path, 131)
    request = EvaluationRequest(
        registry_model_name=MODEL_NAME,
        registry_semantic_version="v1.0.0",
        mlflow_client=registry,
        baseline_path=baseline,
        baseline_contract=contract,
        dataset_path=EVALUATION_CSV,
    )

    original = registry.set_model_version_tag
    for failing_write in range(1, 10):
        registry.set_model_version_tag = original
        original(MODEL_NAME, registry_version, APPROVAL_STATUS_TAG, "reset")

        calls: list[int] = [0]

        def wrapper(name, version, key, value, _fail=failing_write, _calls=calls):
            _calls[0] += 1
            if _calls[0] == _fail:
                raise RuntimeError(f"simulated failure at write {_fail}")
            return original(name, version, key, value)

        registry.set_model_version_tag = wrapper
        try:
            with pytest.raises(EvaluationRegistryError):
                run_evaluation(
                    request,
                    MlflowRegistryPublisher(
                        model_name=MODEL_NAME, semantic_version="v1.0.0", client=registry
                    ),
                )
        finally:
            registry.set_model_version_tag = original

        status = registry.get_model_version(MODEL_NAME, registry_version).tags.get(
            APPROVAL_STATUS_TAG
        )
        assert status != APPROVED_STATUS, f"write #{failing_write} left the version approved"


def test_approval_status_is_the_last_write(tmp_path: Path, registry) -> None:
    """Ordering guarantee: `candidate-approved` is written after all eight proof tags."""

    _register(registry, _strong_model(141), tmp_path / "artifacts", "v1.0.0")
    contract = FeatureContract.from_file(FEATURE_CONTRACT)

    writes: list[str] = []
    original = registry.set_model_version_tag

    def spy(name, version, key, value):
        writes.append(key)
        return original(name, version, key, value)

    registry.set_model_version_tag = spy
    try:
        run_evaluation(
            EvaluationRequest(
                registry_model_name=MODEL_NAME,
                registry_semantic_version="v1.0.0",
                mlflow_client=registry,
                baseline_path=_baseline_path(tmp_path, 141),
                baseline_contract=contract,
                dataset_path=EVALUATION_CSV,
            ),
            MlflowRegistryPublisher(
                model_name=MODEL_NAME, semantic_version="v1.0.0", client=registry
            ),
        )
    finally:
        registry.set_model_version_tag = original

    assert writes[-1] == APPROVAL_STATUS_TAG
    assert APPROVAL_STATUS_TAG not in writes[:-1]
    assert len(writes) == 9


# --- evidence -------------------------------------------------------------------------


def test_evidence_json_records_the_publication(tmp_path: Path, registry) -> None:
    _register(registry, _strong_model(121), tmp_path / "artifacts", "v1.0.0")
    report = tmp_path / "evidence" / "evaluation.json"

    request = _registry_request(registry, MODEL_NAME, "v1.0.0", _baseline_path(tmp_path, 121))
    run_evaluation(request, JsonRecordPublisher(report))

    payload = json.loads(report.read_text(encoding="utf-8"))
    assert payload["gate"]["approved"] is True
    assert payload["candidate"]["provenance"]["source"] == "mlflow-registry"
    assert payload["candidate"]["provenance"]["semanticVersion"] == "v1.0.0"
