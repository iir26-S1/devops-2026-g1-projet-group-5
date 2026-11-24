from __future__ import annotations

from collections.abc import Mapping, Sequence
from dataclasses import dataclass
from pathlib import Path
from typing import Any, Protocol

import joblib
import numpy as np

from .errors import ModelLoadError
from .feature_contract import (
    FeatureContract,
    ResolvedFeatureContract,
    assert_contract_matches_dataset,
    resolve_contract,
)
from .metrics import EvaluationMetrics, compute_metrics

FEATURE_NAMES_ATTRIBUTE = "feature_names_in_"


class PredictorProtocol(Protocol):
    def predict(self, features: Any) -> Any: ...


@dataclass(frozen=True)
class LoadedModel:
    """A real fitted estimator plus the verified feature contract it expects.

    ``declared_feature_names`` mirrors scikit-learn's ``feature_names_in_`` when present.
    The authoritative contract is resolved by the runner, which may be an explicit
    versioned contract or the order embedded in the artifact.
    """

    model: PredictorProtocol
    origin: str
    kind: str
    declared_feature_names: tuple[str, ...] | None = None
    resolved_path: Path | None = None

    def resolve(self, explicit_contract: FeatureContract | None = None) -> ResolvedFeatureContract:
        return resolve_contract(explicit_contract, self.declared_feature_names, self.origin)

    def predict(
        self,
        features: np.ndarray,
        contract: ResolvedFeatureContract,
        dataset_feature_names: Sequence[str] | None = None,
        dataset_dtypes: Mapping[str, str] | None = None,
        target_column: str | None = None,
        target_dtype: str | None = None,
    ) -> np.ndarray:
        if dataset_feature_names is not None:
            assert_contract_matches_dataset(
                contract,
                dataset_feature_names,
                dataset_dtypes,
                target_column=target_column,
                target_dtype=target_dtype,
            )

        model_input = self._model_input(features, contract)
        try:
            predictions = self.model.predict(model_input)
        except Exception as error:
            raise ModelLoadError(f"Model {self.origin} failed to predict: {error}") from error
        return np.asarray(predictions)

    def evaluate(
        self,
        features: np.ndarray,
        labels: np.ndarray,
        contract: ResolvedFeatureContract,
        dataset_feature_names: Sequence[str] | None = None,
        dataset_dtypes: Mapping[str, str] | None = None,
        target_column: str | None = None,
        target_dtype: str | None = None,
    ) -> EvaluationMetrics:
        predictions = self.predict(
            features,
            contract,
            dataset_feature_names,
            dataset_dtypes,
            target_column=target_column,
            target_dtype=target_dtype,
        )
        return compute_metrics(labels, predictions)

    def _model_input(
        self,
        features: np.ndarray,
        contract: ResolvedFeatureContract,
    ) -> Any:
        """Feed named columns when the artifact was fitted on a DataFrame.

        scikit-learn warns when a model fitted with ``feature_names_in_`` receives a bare
        array. Passing a DataFrame built from the verified contract keeps the column names
        aligned with the order the model actually saw.
        """

        if self.declared_feature_names is None:
            return features

        import pandas as pd

        return pd.DataFrame(features, columns=list(contract.feature_names))


def load_joblib_model(path: str | Path) -> LoadedModel:
    """Load a fitted estimator persisted with joblib, the format produced by US-08."""

    model_path = Path(path).expanduser()
    if not model_path.exists():
        raise ModelLoadError(f"Model artifact not found: {model_path}")
    if not model_path.is_file():
        raise ModelLoadError(f"Model artifact is not a regular file: {model_path}")

    try:
        model = joblib.load(model_path)
    except Exception as error:
        raise ModelLoadError(f"Unable to deserialize model {model_path}: {error}") from error

    if not hasattr(model, "predict"):
        raise ModelLoadError(
            f"Deserialized object from {model_path} is not a predictor "
            f"(missing predict method): {type(model).__name__}"
        )
    return LoadedModel(
        model=model,
        origin=model_path.name,
        kind="joblib",
        declared_feature_names=_declared_feature_names(model),
        resolved_path=model_path.resolve(),
    )


def wrap_model(model: PredictorProtocol, origin: str) -> LoadedModel:
    """Wrap an in-memory fitted estimator, used by tests and by future integrations."""

    if not hasattr(model, "predict"):
        raise ModelLoadError(f"Object from {origin} is not a predictor: {type(model).__name__}")
    return LoadedModel(
        model=model,
        origin=origin,
        kind="memory",
        declared_feature_names=_declared_feature_names(model),
    )


def _declared_feature_names(model: Any) -> tuple[str, ...] | None:
    declared = getattr(model, FEATURE_NAMES_ATTRIBUTE, None)
    if declared is None:
        return None
    return tuple(str(name) for name in declared)
