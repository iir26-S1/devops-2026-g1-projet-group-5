"""Command line entry point for a tracked reference training run (US-16 technical verification).

Usage:
    python mlops/training/run_reference_training.py --semantic-version v1.0.0
    python mlops/training/run_reference_training.py --reproduce <run_id>
"""

from __future__ import annotations

import argparse
import json
import sys
from collections.abc import Sequence
from pathlib import Path

if __package__ in (None, ""):
    sys.path.insert(0, str(Path(__file__).resolve().parents[1]))


def _use_utf8_streams() -> None:
    """MLflow prints progress lines containing non-ASCII glyphs when a run ends.

    On a Windows console the default code page (cp1252) cannot encode them, which would
    crash the run after the training work is already done.
    """

    for stream in (sys.stdout, sys.stderr):
        reconfigure = getattr(stream, "reconfigure", None)
        if reconfigure is not None:
            reconfigure(encoding="utf-8", errors="replace")


_use_utf8_streams()

from skillgap_mlops import (  # noqa: E402
    DEFAULT_METRIC_TOLERANCE,
    ExperimentTracker,
    SkillGapMlopsError,
    TrainingRunDefinition,
    load_settings,
    reproduce_run,
)
from skillgap_mlops.settings import MLOPS_ROOT  # noqa: E402
from training.reference_training import (  # noqa: E402
    REFERENCE_ALGORITHM,
    REFERENCE_HYPERPARAMETERS,
    train_reference_model,
)

REPOSITORY_ROOT = MLOPS_ROOT.parent
DEFAULT_DATASET = MLOPS_ROOT / "fixtures" / "reference_training_dataset.csv"
DEFAULT_MODEL_NAME = "skillgap-reference-classifier"


def build_parser() -> argparse.ArgumentParser:
    parser = argparse.ArgumentParser(description="Track a reference SkillGap training run in MLflow.")
    parser.add_argument("--dataset", type=Path, default=DEFAULT_DATASET, help="Reference dataset CSV path.")
    parser.add_argument("--model-name", default=DEFAULT_MODEL_NAME, help="MLflow registered model name.")
    parser.add_argument(
        "--semantic-version", default="v1.0.0", help="Semantic version tag, for example v1.0.0."
    )
    parser.add_argument("--run-name", default=None, help="Human readable MLflow run name.")
    parser.add_argument("--seed", type=int, default=42, help="Random seed recorded for reproduction.")
    parser.add_argument("--n-estimators", type=int, default=REFERENCE_HYPERPARAMETERS["n_estimators"])
    parser.add_argument("--max-depth", type=int, default=REFERENCE_HYPERPARAMETERS["max_depth"])
    parser.add_argument("--min-samples-leaf", type=int, default=REFERENCE_HYPERPARAMETERS["min_samples_leaf"])
    parser.add_argument("--tracking-uri", default=None, help="Override the MLflow tracking URI.")
    parser.add_argument("--artifact-root", default=None, help="Override the MLflow artifact root directory.")
    parser.add_argument("--experiment", default=None, help="Override the MLflow experiment name.")
    parser.add_argument(
        "--reproduce",
        default=None,
        metavar="RUN_ID",
        help="Reproduce a recorded run instead of training a new one.",
    )
    parser.add_argument(
        "--tolerance",
        type=float,
        default=DEFAULT_METRIC_TOLERANCE,
        help="Absolute metric tolerance used when reproducing a run.",
    )
    return parser


def main(argv: Sequence[str] | None = None) -> int:
    arguments = build_parser().parse_args(argv)
    try:
        payload = _execute(arguments)
    except SkillGapMlopsError as error:
        print(f"MLOps error: {error}", file=sys.stderr)
        return 1
    except FileNotFoundError as error:
        print(f"Dataset error: {error}", file=sys.stderr)
        return 1
    except ValueError as error:
        print(f"Invalid configuration: {error}", file=sys.stderr)
        return 1

    # MLflow writes progress lines to stdout when a run ends. Emitting the result as a
    # single JSON document on the last line keeps the command output machine readable.
    print(json.dumps(payload))
    return 0


def _execute(arguments: argparse.Namespace) -> dict[str, object]:
    settings = load_settings(
        tracking_uri=arguments.tracking_uri,
        artifact_root=arguments.artifact_root,
        experiment_name=arguments.experiment,
    )
    tracker = ExperimentTracker(settings, repository_root=REPOSITORY_ROOT)

    if arguments.reproduce:
        result = reproduce_run(
            tracker=tracker,
            source_run_id=arguments.reproduce,
            trainer=train_reference_model,
            tolerance=arguments.tolerance,
            repository_root=REPOSITORY_ROOT,
        )
        return {
            "mode": "reproduction",
            "source_run_id": result.source_run_id,
            "reproduction_run_id": result.reproduction_run_id,
            "dataset_version": result.dataset.dataset_version,
            "tolerance": result.tolerance,
            "deterministic": result.is_deterministic,
            "metrics": [
                {
                    "name": comparison.name,
                    "recorded": comparison.recorded,
                    "reproduced": comparison.reproduced,
                    "delta": comparison.delta,
                }
                for comparison in result.comparisons
            ],
        }

    execution = train_reference_model(
        arguments.dataset,
        {
            "n_estimators": arguments.n_estimators,
            "max_depth": arguments.max_depth,
            "min_samples_leaf": arguments.min_samples_leaf,
        },
        arguments.seed,
    )
    handle = tracker.record_run(
        definition=TrainingRunDefinition(
            dataset_path=arguments.dataset,
            algorithm=REFERENCE_ALGORITHM,
            hyperparameters={
                "n_estimators": arguments.n_estimators,
                "max_depth": arguments.max_depth,
                "min_samples_leaf": arguments.min_samples_leaf,
            },
            random_seed=arguments.seed,
            metrics=execution.metrics,
            model_name=arguments.model_name,
            semantic_version=arguments.semantic_version,
            run_name=arguments.run_name,
        ),
        model=execution.model,
        input_example=execution.input_example,
    )
    return {
        "mode": "training",
        "experiment": handle.experiment_name,
        "run_id": handle.run_id,
        "dataset_version": handle.dataset.dataset_version,
        "dataset_sha256": handle.dataset.sha256,
        "metrics": handle.metrics,
        "model_name": handle.registered.model_name,
        "registry_version": handle.registered.registry_version,
        "semantic_version": handle.registered.semantic_version,
        "model_uri": handle.model.model_uri,
    }


if __name__ == "__main__":
    raise SystemExit(main())
