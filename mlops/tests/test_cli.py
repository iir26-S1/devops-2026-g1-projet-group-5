from __future__ import annotations

import json
from pathlib import Path

import pytest

from training import run_reference_training as cli


def _store_arguments(store: Path) -> list[str]:
    return [
        "--tracking-uri",
        f"sqlite:///{(store / 'mlflow.db').as_posix()}",
        "--artifact-root",
        str(store / "artifacts"),
        "--experiment",
        "skillgap-cli-tests",
    ]


def _last_json_line(output: str) -> str:
    """The result is the last non-empty stdout line; MLflow may print progress before it."""

    lines = [line for line in output.splitlines() if line.strip()]
    if not lines:
        raise AssertionError(f"No output captured from the CLI: {output!r}")
    return lines[-1]


def test_cli_records_a_run_and_reports_traceability(mlflow_store: Path, dataset_copy: Path, capsys) -> None:
    exit_code = cli.main(
        [
            "--dataset",
            str(dataset_copy),
            "--semantic-version",
            "v1.0.0",
            "--seed",
            "13",
            "--run-name",
            "cli-run",
            *_store_arguments(mlflow_store),
        ]
    )
    payload = json.loads(_last_json_line(capsys.readouterr().out))

    assert exit_code == 0
    assert payload["mode"] == "training"
    assert payload["semantic_version"] == "v1.0.0"
    assert payload["dataset_sha256"]
    assert set(payload["metrics"]) == {"f1", "precision", "recall"}
    assert payload["registry_version"].isdigit()


def test_cli_reproduces_the_recorded_run(mlflow_store: Path, dataset_copy: Path, capsys) -> None:
    arguments = [
        "--dataset",
        str(dataset_copy),
        "--semantic-version",
        "v4.0.0",
        "--seed",
        "13",
        *_store_arguments(mlflow_store),
    ]
    assert cli.main(arguments) == 0
    training = json.loads(_last_json_line(capsys.readouterr().out))

    exit_code = cli.main(["--reproduce", training["run_id"], *_store_arguments(mlflow_store)])
    reproduction = json.loads(_last_json_line(capsys.readouterr().out))

    assert exit_code == 0
    assert reproduction["mode"] == "reproduction"
    assert reproduction["source_run_id"] == training["run_id"]
    assert reproduction["deterministic"] is True
    for metric in reproduction["metrics"]:
        assert metric["delta"] == pytest.approx(0.0, abs=1e-12)


def test_cli_returns_exit_code_on_dataset_mismatch(mlflow_store: Path, dataset_copy: Path, capsys) -> None:
    arguments = [
        "--dataset",
        str(dataset_copy),
        "--semantic-version",
        "v5.0.0",
        *_store_arguments(mlflow_store),
    ]
    assert cli.main(arguments) == 0
    training = json.loads(_last_json_line(capsys.readouterr().out))

    dataset_copy.write_text("current_level,target_level,label\n1,1,0\n", encoding="utf-8")

    exit_code = cli.main(["--reproduce", training["run_id"], *_store_arguments(mlflow_store)])
    captured = capsys.readouterr()

    assert exit_code == 1
    assert "MLOps error" in captured.err
    assert "hash mismatch" in captured.err


def test_cli_streams_accept_mlflow_progress_glyphs() -> None:
    """MLflow writes non-ASCII glyphs when a run ends, which crashes a cp1252 Windows console."""

    import sys

    cli._use_utf8_streams()

    assert sys.stdout is not None
    assert "utf-8" in (sys.stdout.encoding or "").lower()
    sys.stdout.write("\U0001f3c3 View run at: http://localhost\n")
    sys.stdout.flush()


def test_cli_reports_invalid_semantic_version(mlflow_store: Path, dataset_copy: Path, capsys) -> None:
    exit_code = cli.main(
        [
            "--dataset",
            str(dataset_copy),
            "--semantic-version",
            "1.0.0",
            *_store_arguments(mlflow_store),
        ]
    )
    captured = capsys.readouterr()

    assert exit_code == 1
    assert "MAJOR.MINOR.PATCH" in captured.err
