from __future__ import annotations

import sys
from pathlib import Path

import pytest

EVALUATION_ROOT = Path(__file__).resolve().parents[1]
if str(EVALUATION_ROOT) not in sys.path:
    sys.path.insert(0, str(EVALUATION_ROOT))

FIXTURE_DIR = EVALUATION_ROOT / "fixtures"

TRAINING_CSV = FIXTURE_DIR / "synthetic_training_split.csv"
EVALUATION_CSV = FIXTURE_DIR / "synthetic_evaluation_split.csv"
LEAKY_CSV = FIXTURE_DIR / "synthetic_leaky_evaluation.csv"

APPROVED_MODEL = FIXTURE_DIR / "candidate_approved.joblib"
WEAK_MODEL = FIXTURE_DIR / "candidate_below_threshold.joblib"
BASELINE_MODEL = FIXTURE_DIR / "baseline.joblib"
FEATURE_CONTRACT = FIXTURE_DIR / "synthetic_feature_contract.json"


@pytest.fixture(autouse=True)
def isolate_mlflow_environment(monkeypatch: pytest.MonkeyPatch, tmp_path: Path) -> None:
    """Keep tests away from any developer MLflow configuration; US-17 needs none of it."""

    for name in ("SKILLGAP_MLFLOW_TRACKING_URI", "SKILLGAP_MLFLOW_ARTIFACT_ROOT", "MLFLOW_TRACKING_URI"):
        monkeypatch.delenv(name, raising=False)
    monkeypatch.chdir(tmp_path)


@pytest.fixture(scope="session", autouse=True)
def require_fixtures() -> None:
    missing = [
        path.name
        for path in (
            TRAINING_CSV,
            EVALUATION_CSV,
            LEAKY_CSV,
            APPROVED_MODEL,
            WEAK_MODEL,
            BASELINE_MODEL,
            FEATURE_CONTRACT,
        )
        if not path.is_file()
    ]
    if missing:
        pytest.fail(
            "Missing evaluation fixtures: "
            + ", ".join(missing)
            + ". Run: python mlops/evaluation/fixtures/build_fixtures.py"
        )


@pytest.fixture(scope="session")
def fixture_contract():
    """The committed versioned contract that describes the synthetic fixtures."""

    from skillgap_evaluation import FeatureContract

    return FeatureContract.from_file(FEATURE_CONTRACT)
