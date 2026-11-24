"""Candidate evaluation CLI (US-17).

Exit codes are part of the CI contract:
    0  candidate approved, ready for the packaging stage
    1  candidate rejected (threshold or baseline condition failed)
    2  invalid invocation or evaluation could not run (missing artifact, bad data)
"""

from __future__ import annotations

import argparse
import json
import sys
from collections.abc import Sequence
from pathlib import Path
from typing import Any

if __package__ in (None, ""):
    sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

from skillgap_evaluation import (
    DEFAULT_ACCURACY_THRESHOLD,
    MINIMUM_BASELINE_IMPROVEMENT,
    AcceptancePolicy,
    EvaluationError,
    EvaluationRequest,
    FeatureContract,
    JsonRecordPublisher,
    MlflowRegistryPublisher,
    PublisherError,
    run_evaluation,
)

EVALUATION_ROOT = Path(__file__).resolve().parent
DEFAULT_DATASET = EVALUATION_ROOT / "fixtures" / "synthetic_evaluation_split.csv"
DEFAULT_REPORT = EVALUATION_ROOT / "reports" / "candidate-evaluation.json"

EXIT_APPROVED = 0
EXIT_REJECTED = 1
EXIT_INVALID = 2


def build_parser() -> argparse.ArgumentParser:
    parser = argparse.ArgumentParser(
        description="Evaluate a candidate model against a baseline before packaging (US-17).",
    )
    source = parser.add_mutually_exclusive_group(required=True)
    source.add_argument(
        "--candidate",
        type=Path,
        default=None,
        help="Candidate model file (joblib). Use for evaluation without registry publication.",
    )
    source.add_argument(
        "--registry-model",
        dest="registry_model",
        default=None,
        help=(
            "Registered model name. Evaluates the artifact of the resolved semantic version "
            "and is the only mode allowed with --publish-registry."
        ),
    )
    parser.add_argument(
        "--registry-semantic-version",
        dest="registry_semantic_version",
        default=None,
        help="Semantic version of the registered candidate (required with --registry-model).",
    )
    parser.add_argument("--baseline", type=Path, required=True, help="Baseline model (joblib).")
    parser.add_argument(
        "--dataset",
        type=Path,
        default=DEFAULT_DATASET,
        help="Held-out evaluation split (CSV with a binary 'label' column).",
    )
    parser.add_argument(
        "--training-data",
        type=Path,
        default=None,
        help="Optional training CSV; when given, the split must be disjoint from it.",
    )
    parser.add_argument(
        "--threshold",
        type=float,
        default=DEFAULT_ACCURACY_THRESHOLD,
        help="Minimum candidate accuracy (default 0.82, from issue #25).",
    )
    parser.add_argument(
        "--min-improvement",
        type=float,
        default=MINIMUM_BASELINE_IMPROVEMENT,
        help="Strict improvement over baseline accuracy required for approval.",
    )
    parser.add_argument(
        "--report",
        type=Path,
        default=DEFAULT_REPORT,
        help="Where to persist the evaluation evidence JSON.",
    )
    parser.add_argument("--model-name", default=None, help="Registered model name (US-16 publication).")
    parser.add_argument(
        "--semantic-version",
        default=None,
        help="Semantic version of the candidate (US-16 publication).",
    )
    parser.add_argument(
        "--feature-contract",
        type=Path,
        default=None,
        help=(
            "Versioned JSON feature contract shared by baseline and candidate. Required "
            "when an artifact does not embed feature_names_in_."
        ),
    )
    parser.add_argument(
        "--candidate-feature-contract",
        type=Path,
        default=None,
        help="Feature contract for the candidate only (overrides --feature-contract).",
    )
    parser.add_argument(
        "--baseline-feature-contract",
        type=Path,
        default=None,
        help="Feature contract for the baseline only (overrides --feature-contract).",
    )
    parser.add_argument(
        "--publish-registry",
        action="store_true",
        help="Also tag the candidate in the MLflow registry (requires US-16).",
    )
    parser.add_argument("--tracking-uri", default=None, help="MLflow tracking URI for registry publication.")
    return parser


def main(argv: Sequence[str] | None = None) -> int:
    arguments = build_parser().parse_args(argv)

    if arguments.registry_model and not arguments.registry_semantic_version:
        print(
            "Invalid configuration: --registry-model requires --registry-semantic-version",
            file=sys.stderr,
        )
        return EXIT_INVALID

    if arguments.registry_model:
        if arguments.model_name and arguments.model_name != arguments.registry_model:
            print(
                "Invalid configuration: --model-name must match --registry-model",
                file=sys.stderr,
            )
            return EXIT_INVALID
        if (
            arguments.semantic_version
            and arguments.semantic_version != arguments.registry_semantic_version
        ):
            print(
                "Invalid configuration: --semantic-version must match --registry-semantic-version",
                file=sys.stderr,
            )
            return EXIT_INVALID

    resolved_model_name = arguments.model_name or arguments.registry_model
    resolved_semantic_version = arguments.semantic_version or arguments.registry_semantic_version

    if arguments.publish_registry and not (resolved_model_name and resolved_semantic_version):
        print(
            "Invalid configuration: --publish-registry requires --model-name and --semantic-version",
            file=sys.stderr,
        )
        return EXIT_INVALID

    if arguments.publish_registry and not arguments.registry_model:
        print(
            "Invalid configuration: --publish-registry evaluates the registry artifact; use "
            "--registry-model and --registry-semantic-version instead of --candidate",
            file=sys.stderr,
        )
        return EXIT_INVALID

    try:
        contracts = _load_contracts(arguments)
        outcome = run_evaluation(
            request=EvaluationRequest(
                candidate_path=arguments.candidate,
                registry_model_name=arguments.registry_model,
                registry_semantic_version=arguments.registry_semantic_version,
                mlflow_client=_registry_client(arguments) if arguments.registry_model else None,
                baseline_path=arguments.baseline,
                dataset_path=arguments.dataset,
                training_path=arguments.training_data,
                policy=AcceptancePolicy(
                    accuracy_threshold=arguments.threshold,
                    minimum_baseline_improvement=arguments.min_improvement,
                ),
                model_name=resolved_model_name,
                semantic_version=resolved_semantic_version,
                candidate_contract=contracts[0],
                baseline_contract=contracts[1],
            ),
            publisher=JsonRecordPublisher(arguments.report),
        )
    except (EvaluationError, ValueError) as error:
        print(f"Evaluation error: {error}", file=sys.stderr)
        return EXIT_INVALID

    print(json.dumps(_summary(outcome, arguments.report), sort_keys=True))

    if not outcome.decision.approved and arguments.publish_registry:
        print("Candidate rejected; registry publication refused.", file=sys.stderr)
        return EXIT_REJECTED

    if arguments.publish_registry:
        try:
            published_to = MlflowRegistryPublisher(
                model_name=resolved_model_name or "",
                semantic_version=resolved_semantic_version or "",
                tracking_uri=arguments.tracking_uri,
            ).publish(outcome.record, outcome.decision)
        except PublisherError as error:
            print(f"Publication error: {error}", file=sys.stderr)
            return EXIT_INVALID
        print(json.dumps({"publishedTo": published_to}, sort_keys=True))

    return outcome.exit_code


def _registry_client(arguments: argparse.Namespace) -> Any:
    """Build the MLflow client used to resolve the registered candidate."""

    from mlflow.tracking import MlflowClient

    return MlflowClient(tracking_uri=arguments.tracking_uri)


def _load_contracts(arguments: argparse.Namespace) -> tuple[FeatureContract | None, FeatureContract | None]:
    """Resolve the shared and per-model feature contracts from CLI paths."""

    shared = FeatureContract.from_file(arguments.feature_contract) if arguments.feature_contract else None
    candidate = (
        FeatureContract.from_file(arguments.candidate_feature_contract)
        if arguments.candidate_feature_contract
        else shared
    )
    baseline = (
        FeatureContract.from_file(arguments.baseline_feature_contract)
        if arguments.baseline_feature_contract
        else shared
    )
    return candidate, baseline


def _summary(outcome, report_path: Path) -> dict[str, object]:
    return {
        "decision": outcome.decision.decision,
        "status": outcome.decision.status,
        "approved": outcome.decision.approved,
        "reasons": list(outcome.decision.reasons),
        "detail": outcome.decision.detail,
        "candidateAccuracy": outcome.decision.candidate_accuracy,
        "baselineAccuracy": outcome.decision.baseline_accuracy,
        "accuracyThreshold": outcome.decision.accuracy_threshold,
        "baselineImprovement": outcome.decision.baseline_improvement,
        "datasetSha256": outcome.dataset.sha256,
        "datasetRows": outcome.dataset.row_count,
        "featureContractVerified": outcome.feature_contract_verified,
        "candidateContractOrigin": outcome.candidate_contract.origin,
        "baselineContractOrigin": outcome.baseline_contract.origin,
        "report": str(report_path),
        "publisher": "json",
    }


if __name__ == "__main__":
    raise SystemExit(main())
