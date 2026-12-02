from __future__ import annotations

import json
from pathlib import Path

import pytest

from conftest import (
    APPROVED_MODEL,
    BASELINE_MODEL,
    EVALUATION_CSV,
    FEATURE_CONTRACT,
    WEAK_MODEL,
)
from run_candidate_evaluation import (
    EXIT_APPROVED,
    EXIT_INVALID,
    EXIT_REJECTED,
    main,
)


def _args(report: Path, candidate: Path = APPROVED_MODEL, **extra: str | None) -> list[str]:
    values = [
        "--candidate",
        str(candidate),
        "--baseline",
        str(BASELINE_MODEL),
        "--dataset",
        str(EVALUATION_CSV),
        "--report",
        str(report),
        "--feature-contract",
        str(FEATURE_CONTRACT),
    ]
    for key, value in extra.items():
        flag = f"--{key.replace('_', '-')}"
        if value is None:
            values.append(flag)
        else:
            values.extend([flag, value])
    return values


def test_default_dataset_path_resolves_to_an_existing_fixture() -> None:
    """Regression: the default dataset must resolve relative to the CLI's own directory."""

    import run_candidate_evaluation as cli

    assert cli.DEFAULT_DATASET.is_file(), f"Default dataset missing: {cli.DEFAULT_DATASET}"
    assert cli.DEFAULT_DATASET.parent.name == "fixtures"
    assert cli.EVALUATION_ROOT.name == "evaluation"


def test_cli_works_without_explicit_dataset_argument(tmp_path: Path, capsys) -> None:
    exit_code = main(
        [
            "--candidate",
            str(APPROVED_MODEL),
            "--baseline",
            str(BASELINE_MODEL),
            "--feature-contract",
            str(FEATURE_CONTRACT),
            "--report",
            str(tmp_path / "default.json"),
        ]
    )

    payload = json.loads(capsys.readouterr().out.splitlines()[-1])
    assert exit_code == EXIT_APPROVED
    assert payload["datasetRows"] == 200
    assert payload["featureContractVerified"] is True


def test_cli_fails_without_a_feature_contract(tmp_path: Path, capsys) -> None:
    """NumPy-trained artifacts cannot be evaluated without an explicit contract."""

    exit_code = main(
        [
            "--candidate",
            str(APPROVED_MODEL),
            "--baseline",
            str(BASELINE_MODEL),
            "--report",
            str(tmp_path / "no-contract.json"),
        ]
    )

    captured = capsys.readouterr()
    assert exit_code == EXIT_INVALID
    assert "does not expose feature metadata" in captured.err


def test_cli_rejects_invalid_feature_contract(tmp_path: Path, capsys) -> None:
    broken = tmp_path / "broken-contract.json"
    broken.write_text('{"schemaId": "x", "features": []}', encoding="utf-8")

    exit_code = main(
        [
            "--candidate",
            str(APPROVED_MODEL),
            "--baseline",
            str(BASELINE_MODEL),
            "--feature-contract",
            str(broken),
            "--report",
            str(tmp_path / "bad.json"),
        ]
    )

    captured = capsys.readouterr()
    assert exit_code == EXIT_INVALID
    assert "missing required fields" in captured.err


def test_cli_returns_zero_for_approved_candidate(tmp_path: Path, capsys) -> None:
    report = tmp_path / "approved.json"
    exit_code = main(_args(report))

    payload = json.loads(capsys.readouterr().out.splitlines()[-1])
    assert exit_code == EXIT_APPROVED
    assert payload["decision"] == "APPROVED"
    assert payload["status"] == "candidate-approved"
    assert payload["approved"] is True
    assert report.is_file()


def test_cli_returns_one_for_rejected_candidate(tmp_path: Path, capsys) -> None:
    report = tmp_path / "rejected.json"
    exit_code = main(_args(report, candidate=WEAK_MODEL))

    payload = json.loads(capsys.readouterr().out.splitlines()[-1])
    assert exit_code == EXIT_REJECTED
    assert payload["decision"] == "REJECTED"
    assert payload["approved"] is False
    assert payload["reasons"]


def test_cli_returns_invalid_code_for_missing_model(tmp_path: Path, capsys) -> None:
    exit_code = main(_args(tmp_path / "r.json", candidate=tmp_path / "absent.joblib"))

    captured = capsys.readouterr()
    assert exit_code == EXIT_INVALID
    assert "Evaluation error" in captured.err
    assert "not found" in captured.err


def test_cli_returns_invalid_code_for_missing_dataset(tmp_path: Path, capsys) -> None:
    exit_code = main(_args(tmp_path / "r.json", dataset=str(tmp_path / "absent.csv")))

    captured = capsys.readouterr()
    assert exit_code == EXIT_INVALID
    assert "Evaluation error" in captured.err


def test_cli_rejects_registry_publication_without_identity(tmp_path: Path, capsys) -> None:
    exit_code = main(_args(tmp_path / "r.json") + ["--publish-registry"])

    captured = capsys.readouterr()
    assert exit_code == EXIT_INVALID
    assert "--publish-registry requires --model-name and --semantic-version" in captured.err


def test_cli_threshold_is_configurable_and_blocks_low_accuracy(tmp_path: Path, capsys) -> None:
    exit_code = main(_args(tmp_path / "r.json", threshold="0.99"))

    payload = json.loads(capsys.readouterr().out.splitlines()[-1])
    assert exit_code == EXIT_REJECTED
    assert payload["accuracyThreshold"] == pytest.approx(0.99)
    assert payload["reasons"] == ["accuracy_below_threshold"]


def test_cli_reports_invalid_threshold(tmp_path: Path, capsys) -> None:
    exit_code = main(_args(tmp_path / "r.json", threshold="1.5"))

    captured = capsys.readouterr()
    assert exit_code == EXIT_INVALID
    assert "Accuracy threshold" in captured.err


def test_publish_registry_requires_registry_source(tmp_path: Path, capsys) -> None:
    """A local file cannot authorize a registry tag: the CLI demands the registry source."""

    exit_code = main(
        _args(tmp_path / "r.json", candidate=WEAK_MODEL)
        + ["--publish-registry", "--model-name", "skillgap-candidate", "--semantic-version", "v0.0.1"]
    )

    captured = capsys.readouterr()
    assert exit_code == EXIT_INVALID
    assert "--publish-registry evaluates the registry artifact" in captured.err


def test_registry_model_requires_semantic_version(tmp_path: Path, capsys) -> None:
    exit_code = main(
        [
            "--registry-model",
            "skillgap-candidate",
            "--baseline",
            str(BASELINE_MODEL),
            "--report",
            str(tmp_path / "r.json"),
        ]
    )

    captured = capsys.readouterr()
    assert exit_code == EXIT_INVALID
    assert "--registry-semantic-version" in captured.err


def test_cli_rejects_mismatched_model_name_in_registry_mode(tmp_path: Path, capsys) -> None:
    exit_code = main(
        [
            "--registry-model",
            "skillgap-candidate",
            "--registry-semantic-version",
            "v1.0.0",
            "--model-name",
            "different-model",
            "--baseline",
            str(BASELINE_MODEL),
            "--report",
            str(tmp_path / "r.json"),
        ]
    )

    captured = capsys.readouterr()
    assert exit_code == EXIT_INVALID
    assert "--model-name must match --registry-model" in captured.err


def test_cli_rejects_mismatched_semantic_version_in_registry_mode(tmp_path: Path, capsys) -> None:
    exit_code = main(
        [
            "--registry-model",
            "skillgap-candidate",
            "--registry-semantic-version",
            "v1.0.0",
            "--semantic-version",
            "v2.0.0",
            "--baseline",
            str(BASELINE_MODEL),
            "--report",
            str(tmp_path / "r.json"),
        ]
    )

    captured = capsys.readouterr()
    assert exit_code == EXIT_INVALID
    assert "--semantic-version must match --registry-semantic-version" in captured.err


def test_cli_evidence_file_contains_gate_reasons(tmp_path: Path) -> None:
    report = tmp_path / "rejected.json"
    main(_args(report, candidate=WEAK_MODEL))

    payload = json.loads(report.read_text(encoding="utf-8"))
    assert payload["gate"]["approved"] is False
    assert "accuracy_below_threshold" in payload["gate"]["reasons"]
    assert payload["gate"]["candidateAccuracy"] < payload["gate"]["accuracyThreshold"]
