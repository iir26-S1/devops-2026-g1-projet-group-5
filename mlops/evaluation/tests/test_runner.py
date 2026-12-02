from __future__ import annotations

import json
from pathlib import Path

import pytest

from conftest import (
    APPROVED_MODEL,
    BASELINE_MODEL,
    EVALUATION_CSV,
    LEAKY_CSV,
    TRAINING_CSV,
    WEAK_MODEL,
)
from skillgap_evaluation import (
    AcceptancePolicy,
    DatasetValidationError,
    EvaluationRegistryError,
    EvaluationRequest,
    FeatureContract,
    FeatureContractError,
    JsonRecordPublisher,
    MlflowRegistryPublisher,
    ModelLoadError,
    NullPublisher,
    PublisherError,
    RecordingRegistryPublisher,
    load_joblib_model,
    run_evaluation,
)


def _request(contract: FeatureContract | None = None, **overrides) -> EvaluationRequest:
    values = {
        "candidate_path": APPROVED_MODEL,
        "baseline_path": BASELINE_MODEL,
        "dataset_path": EVALUATION_CSV,
        "candidate_contract": contract,
        "baseline_contract": contract,
    }
    values.update(overrides)
    return EvaluationRequest(**values)


def test_approved_candidate_passes_every_condition(fixture_contract) -> None:
    outcome = run_evaluation(_request(fixture_contract), NullPublisher())

    assert outcome.decision.approved is True
    assert outcome.decision.status == "candidate-approved"
    assert outcome.candidate_metrics.accuracy >= 0.82
    assert outcome.candidate_metrics.accuracy > outcome.baseline_metrics.accuracy
    assert outcome.exit_code == 0
    assert outcome.feature_contract_verified is True


def test_approved_candidate_persists_traceable_record(fixture_contract, tmp_path: Path) -> None:
    report = tmp_path / "evidence" / "evaluation.json"
    outcome = run_evaluation(_request(fixture_contract), JsonRecordPublisher(report))

    payload = json.loads(report.read_text(encoding="utf-8"))
    assert payload["kind"] == "model-evaluation"
    assert payload["gate"]["status"] == "candidate-approved"
    assert payload["featureContractVerified"] is True
    assert payload["dataset"]["sha256"] == outcome.dataset.sha256
    assert payload["dataset"]["featureDtypes"]["current_level"] == "integer"
    assert payload["candidate"]["featureContract"]["schemaVersion"] == 1
    assert payload["candidate"]["featureContract"]["origin"] == "explicit-contract"
    assert payload["evaluatedFeatureOrder"] == [
        "current_level",
        "target_level",
        "deficit",
        "exercise_minutes",
        "prior_completions",
    ]
    assert outcome.published_to == str(report)


def test_candidate_below_threshold_is_rejected(fixture_contract) -> None:
    outcome = run_evaluation(_request(fixture_contract, candidate_path=WEAK_MODEL), NullPublisher())

    assert outcome.decision.approved is False
    assert outcome.decision.status == "rejected"
    assert outcome.candidate_metrics.accuracy < 0.82
    assert outcome.exit_code == 1


def test_candidate_equal_to_baseline_is_rejected() -> None:
    from skillgap_evaluation import CandidateEvaluation, EvaluationMetrics, evaluate_gate

    identical = EvaluationMetrics(accuracy=0.88, f1=0.8, precision=0.8, recall=0.8)
    decision = evaluate_gate(
        CandidateEvaluation(
            candidate_metrics=identical,
            baseline_metrics=identical,
            policy=AcceptancePolicy(),
        )
    )

    assert decision.approved is False
    assert decision.baseline_improvement == pytest.approx(0.0)


def test_candidate_below_a_stronger_baseline_is_rejected(fixture_contract) -> None:
    outcome = run_evaluation(
        _request(fixture_contract, candidate_path=WEAK_MODEL, baseline_path=APPROVED_MODEL),
        NullPublisher(),
    )
    assert outcome.decision.approved is False
    assert outcome.decision.baseline_improvement < 0


def test_missing_candidate_model_fails_explicitly(fixture_contract, tmp_path: Path) -> None:
    with pytest.raises(ModelLoadError, match="not found"):
        run_evaluation(
            _request(fixture_contract, candidate_path=tmp_path / "absent.joblib"), NullPublisher()
        )


def test_missing_baseline_model_fails_explicitly(fixture_contract, tmp_path: Path) -> None:
    with pytest.raises(ModelLoadError, match="not found"):
        run_evaluation(
            _request(fixture_contract, baseline_path=tmp_path / "absent.joblib"), NullPublisher()
        )


def test_missing_dataset_fails_explicitly(fixture_contract, tmp_path: Path) -> None:
    with pytest.raises(DatasetValidationError, match="not found"):
        run_evaluation(
            _request(fixture_contract, dataset_path=tmp_path / "absent.csv"), NullPublisher()
        )


def test_corrupt_model_file_fails_explicitly(fixture_contract, tmp_path: Path) -> None:
    corrupt = tmp_path / "corrupt.joblib"
    corrupt.write_bytes(b"this is not a joblib artifact")

    with pytest.raises(ModelLoadError, match="Unable to deserialize"):
        run_evaluation(_request(fixture_contract, candidate_path=corrupt), NullPublisher())


def test_non_predictor_artifact_fails_explicitly(tmp_path: Path) -> None:
    import joblib

    plain = tmp_path / "plain.joblib"
    joblib.dump({"not": "a model"}, plain)

    with pytest.raises(ModelLoadError, match="not a predictor"):
        load_joblib_model(plain)


def test_same_artifact_for_candidate_and_baseline_is_rejected(fixture_contract) -> None:
    with pytest.raises(ModelLoadError, match="same file"):
        run_evaluation(
            _request(fixture_contract, candidate_path=APPROVED_MODEL, baseline_path=APPROVED_MODEL),
            NullPublisher(),
        )


def test_same_basename_in_different_directories_is_allowed(
    fixture_contract, tmp_path: Path
) -> None:
    import shutil

    dir_a = tmp_path / "candidate_dir"
    dir_b = tmp_path / "baseline_dir"
    dir_a.mkdir()
    dir_b.mkdir()
    candidate = dir_a / "model.joblib"
    baseline = dir_b / "model.joblib"
    shutil.copy2(APPROVED_MODEL, candidate)
    shutil.copy2(BASELINE_MODEL, baseline)

    outcome = run_evaluation(
        _request(fixture_contract, candidate_path=candidate, baseline_path=baseline),
        NullPublisher(),
    )
    assert outcome.decision.approved is True


def test_publisher_rejects_mismatched_registry_provenance(fixture_contract) -> None:
    outcome = run_evaluation(_request(fixture_contract), NullPublisher())
    record = dict(outcome.record)
    record["candidate"] = {
        **record["candidate"],
        "provenance": {
            "source": "mlflow-registry",
            "modelName": "other-model",
            "semanticVersion": "v1.0.0",
            "registryVersion": "1",
        },
    }
    publisher = MlflowRegistryPublisher(model_name="skillgap-candidate", semantic_version="v1.0.0")
    with pytest.raises(EvaluationRegistryError, match="does not match target"):
        publisher.publish(record, outcome.decision)


def test_training_split_option_blocks_leaky_dataset(fixture_contract) -> None:
    with pytest.raises(DatasetValidationError, match="Data leakage"):
        run_evaluation(
            _request(fixture_contract, dataset_path=LEAKY_CSV, training_path=TRAINING_CSV),
            NullPublisher(),
        )


def test_rejected_candidate_never_reaches_the_registry(fixture_contract) -> None:
    publisher = MlflowRegistryPublisher(model_name="skillgap-candidate", semantic_version="v9.9.9")

    with pytest.raises(PublisherError, match="refuses to publish a rejected candidate"):
        run_evaluation(_request(fixture_contract, candidate_path=WEAK_MODEL), publisher)


def test_registry_publication_reports_unknown_model_explicitly(fixture_contract) -> None:
    """US-16 is available now; an unknown model must fail with an explicit registry error."""

    publisher = MlflowRegistryPublisher(
        model_name="skillgap-absent-model",
        semantic_version="v1.0.0",
        tracking_uri="sqlite:///nonexistent-local-store.db",
    )
    outcome = run_evaluation(_request(fixture_contract), NullPublisher())

    assert outcome.decision.approved is True
    with pytest.raises(EvaluationRegistryError, match="Unable to resolve model"):
        publisher.publish(outcome.record, outcome.decision)


def test_null_publisher_records_without_writing_files(fixture_contract, tmp_path: Path) -> None:
    publisher = NullPublisher()
    run_evaluation(_request(fixture_contract), publisher)

    assert len(publisher.published) == 1
    assert publisher.published[0]["gate"]["approved"] is True
    assert not any(tmp_path.iterdir())


def test_registry_approval_refused_for_local_file_candidate(fixture_contract) -> None:
    """A local file cannot be proven to be the registry artifact, so approval is refused."""

    publisher = RecordingRegistryPublisher()

    with pytest.raises(FeatureContractError, match="local candidate file was evaluated"):
        run_evaluation(_request(fixture_contract), publisher)

    assert publisher.published == []


def test_registry_approval_refused_without_any_contract() -> None:
    """No artifact metadata and no contract: the order is unverifiable, so nothing publishes."""

    publisher = RecordingRegistryPublisher()

    with pytest.raises(FeatureContractError, match="does not expose feature metadata"):
        run_evaluation(_request(None), publisher)

    assert publisher.published == []


def test_artifact_metadata_evaluates_locally_and_refuses_registry_publisher(tmp_path: Path) -> None:
    """A DataFrame-fitted local file evaluates with model-metadata, but cannot tag a registry."""

    import joblib
    import pandas as pd
    from sklearn.ensemble import RandomForestClassifier

    frame = pd.read_csv(EVALUATION_CSV)
    feature_names = [column for column in frame.columns if column != "label"]

    strong = RandomForestClassifier(n_estimators=60, random_state=3, n_jobs=1)
    strong.fit(frame[feature_names], frame["label"])
    weak = RandomForestClassifier(max_depth=1, random_state=3, n_jobs=1)
    weak.fit(frame[feature_names], frame["label"])

    candidate = tmp_path / "strong.joblib"
    baseline = tmp_path / "weak.joblib"
    joblib.dump(strong, candidate)
    joblib.dump(weak, baseline)

    outcome = run_evaluation(
        EvaluationRequest(candidate_path=candidate, baseline_path=baseline, dataset_path=EVALUATION_CSV),
        NullPublisher(),
    )
    assert outcome.feature_contract_artifact_verified is True
    assert outcome.candidate_contract.origin == "model-metadata"

    publisher = RecordingRegistryPublisher()
    with pytest.raises(FeatureContractError, match="local candidate file was evaluated"):
        run_evaluation(
            EvaluationRequest(candidate_path=candidate, baseline_path=baseline, dataset_path=EVALUATION_CSV),
            publisher,
        )
    assert publisher.published == []


def test_evaluation_is_reproducible_across_repeated_runs(fixture_contract) -> None:
    first = run_evaluation(_request(fixture_contract), NullPublisher())
    second = run_evaluation(_request(fixture_contract), NullPublisher())

    assert first.candidate_metrics == second.candidate_metrics
    assert first.baseline_metrics == second.baseline_metrics
    assert first.dataset.sha256 == second.dataset.sha256
    assert first.decision.to_record() == second.decision.to_record()


def test_recording_registry_refuses_local_file_without_artifact_metadata(fixture_contract) -> None:
    """Local-file evaluation may still pass the gate, but never authorizes a registry tag."""

    publisher = RecordingRegistryPublisher()

    with pytest.raises(FeatureContractError, match="local candidate file was evaluated"):
        run_evaluation(_request(fixture_contract), publisher)

    assert publisher.published == []


def test_feature_contract_error_is_reported_for_unverifiable_candidate() -> None:
    """Without a contract and without feature_names_in_, evaluation must fail explicitly."""

    with pytest.raises(FeatureContractError, match="does not expose feature metadata"):
        run_evaluation(_request(None), NullPublisher())
