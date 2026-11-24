"""Explicit, versionable feature contract for evaluated models (US-17).

A model trained on plain NumPy arrays does not expose ``feature_names_in_``, so column
order cannot be recovered from the artifact itself. Without an explicit contract such a
model can be scored on permuted columns and return plausible but wrong metrics. This
module makes the expected feature layout a first-class, versionable artifact.

A contract is a JSON document::

    {
      "schemaId": "skillgap.recommender.features",
      "schemaVersion": 1,
      "features": [
        {"name": "current_level", "dtype": "integer"},
        {"name": "target_level", "dtype": "integer"}
      ],
      "target": {"name": "label", "dtype": "integer"}
    }

``schemaId`` identifies the feature semantics, ``schemaVersion`` tracks changes to the
layout, and the ordered ``features`` list is the authoritative column order. Dtypes are
optional; when declared they are checked against the dataset.
"""

from __future__ import annotations

import json
from collections.abc import Iterable, Mapping, Sequence
from dataclasses import dataclass
from pathlib import Path
from typing import Any

from .errors import FeatureContractError

CONTRACT_REQUIRED_FIELDS: tuple[str, ...] = ("schemaId", "schemaVersion", "features")

DTYPE_INTEGER = "integer"
DTYPE_NUMBER = "number"
DTYPE_BOOLEAN = "boolean"
DTYPE_STRING = "string"
SUPPORTED_DTYPES: tuple[str, ...] = (DTYPE_INTEGER, DTYPE_NUMBER, DTYPE_BOOLEAN, DTYPE_STRING)

CONTRACT_ORIGIN_EXPLICIT = "explicit-contract"
CONTRACT_ORIGIN_ARTIFACT = "model-metadata"


@dataclass(frozen=True)
class FeatureSpec:
    name: str
    dtype: str | None = None

    def __post_init__(self) -> None:
        if not isinstance(self.name, str) or not self.name.strip():
            raise FeatureContractError(f"Feature name must be a non-empty string, received {self.name!r}")
        if self.dtype is not None and self.dtype not in SUPPORTED_DTYPES:
            raise FeatureContractError(
                f"Feature '{self.name}' declares unsupported dtype '{self.dtype}'; "
                f"supported: {', '.join(SUPPORTED_DTYPES)}"
            )

    def to_record(self) -> dict[str, str]:
        record = {"name": self.name}
        if self.dtype is not None:
            record["dtype"] = self.dtype
        return record


@dataclass(frozen=True)
class FeatureContract:
    """Ordered, versioned description of the inputs a model expects."""

    schema_id: str
    schema_version: int
    features: tuple[FeatureSpec, ...]
    target: FeatureSpec | None = None

    def __post_init__(self) -> None:
        if not isinstance(self.schema_id, str) or not self.schema_id.strip():
            raise FeatureContractError("schemaId must be a non-empty string")
        if isinstance(self.schema_version, bool) or not isinstance(self.schema_version, int):
            raise FeatureContractError(
                f"schemaVersion must be an integer, received {type(self.schema_version).__name__}"
            )
        if self.schema_version < 1:
            raise FeatureContractError(f"schemaVersion must be >= 1, received {self.schema_version}")
        if not self.features:
            raise FeatureContractError("A feature contract requires at least one feature")

        names = [feature.name for feature in self.features]
        duplicates = sorted({name for name in names if names.count(name) > 1})
        if duplicates:
            raise FeatureContractError(f"Duplicate feature names in contract: {', '.join(duplicates)}")

    @property
    def feature_names(self) -> tuple[str, ...]:
        return tuple(feature.name for feature in self.features)

    def to_record(self) -> dict[str, Any]:
        record: dict[str, Any] = {
            "schemaId": self.schema_id,
            "schemaVersion": self.schema_version,
            "features": [feature.to_record() for feature in self.features],
        }
        if self.target is not None:
            record["target"] = self.target.to_record()
        return record

    @classmethod
    def from_mapping(cls, payload: Mapping[str, Any]) -> FeatureContract:
        if not isinstance(payload, Mapping):
            raise FeatureContractError(
                f"Feature contract must be a JSON object, received {type(payload).__name__}"
            )
        missing = [field for field in CONTRACT_REQUIRED_FIELDS if field not in payload]
        if missing:
            raise FeatureContractError(
                f"Feature contract is missing required fields: {', '.join(missing)}"
            )

        raw_schema_id = payload["schemaId"]
        if not isinstance(raw_schema_id, str) or not raw_schema_id.strip():
            raise FeatureContractError("schemaId must be a non-empty string")

        raw_features = payload["features"]
        if not isinstance(raw_features, Sequence) or isinstance(raw_features, str):
            raise FeatureContractError("'features' must be a list of feature descriptors")

        features = tuple(_parse_feature(entry, index) for index, entry in enumerate(raw_features))
        target = payload.get("target")
        return cls(
            schema_id=raw_schema_id.strip(),
            schema_version=_parse_version(payload["schemaVersion"]),
            features=features,
            target=_parse_feature(target, -1) if target is not None else None,
        )

    @classmethod
    def from_file(cls, path: str | Path) -> FeatureContract:
        contract_path = Path(path).expanduser()
        if not contract_path.exists():
            raise FeatureContractError(f"Feature contract not found: {contract_path}")
        if not contract_path.is_file():
            raise FeatureContractError(f"Feature contract is not a regular file: {contract_path}")
        try:
            payload = json.loads(contract_path.read_text(encoding="utf-8"))
        except (OSError, json.JSONDecodeError) as error:
            raise FeatureContractError(f"Unable to read feature contract {contract_path}: {error}") from error
        return cls.from_mapping(payload)


@dataclass(frozen=True)
class ResolvedFeatureContract:
    """The contract actually applied to an evaluation, with its provenance."""

    contract: FeatureContract
    origin: str

    @property
    def verified(self) -> bool:
        """True when the expected column order is known and enforceable.

        Both an explicit contract and artifact metadata satisfy this: evaluation can only
        proceed on a known order.
        """

        return self.origin in (CONTRACT_ORIGIN_EXPLICIT, CONTRACT_ORIGIN_ARTIFACT)

    @property
    def artifact_verified(self) -> bool:
        """True only when the artifact itself declares the expected column order.

        An explicit contract is a caller assertion; it is not evidence that the model
        agrees. Registry approval requires this stronger guarantee, because a published
        approval must be traceable to the artifact's own feature metadata.
        """

        return self.origin == CONTRACT_ORIGIN_ARTIFACT

    @property
    def feature_names(self) -> tuple[str, ...]:
        return self.contract.feature_names

    def to_record(self) -> dict[str, Any]:
        return {
            "origin": self.origin,
            "verified": self.verified,
            "artifactVerified": self.artifact_verified,
            **self.contract.to_record(),
        }


def resolve_contract(
    explicit: FeatureContract | None,
    declared_feature_names: Iterable[str] | None,
    model_origin: str,
) -> ResolvedFeatureContract:
    """Pick the authoritative contract, preferring the explicit one over model metadata."""

    if explicit is not None:
        if declared_feature_names is not None:
            declared = tuple(declared_feature_names)
            if declared != explicit.feature_names:
                raise FeatureContractError(
                    f"Explicit feature contract {explicit.schema_id} v{explicit.schema_version} "
                    f"does not match the columns embedded in model {model_origin}: "
                    f"contract {list(explicit.feature_names)} vs model {list(declared)}"
                )
        return ResolvedFeatureContract(contract=explicit, origin=CONTRACT_ORIGIN_EXPLICIT)

    if declared_feature_names is not None:
        declared = tuple(declared_feature_names)
        if not declared:
            raise FeatureContractError(
                f"Model {model_origin} exposes an empty feature name list; "
                f"provide an explicit feature contract"
            )
        return ResolvedFeatureContract(
            contract=FeatureContract(
                schema_id=f"{model_origin}:feature_names_in_",
                schema_version=1,
                features=tuple(FeatureSpec(name=name) for name in declared),
            ),
            origin=CONTRACT_ORIGIN_ARTIFACT,
        )

    raise FeatureContractError(
        f"Model {model_origin} does not expose feature metadata (feature_names_in_) and no "
        f"explicit feature contract was supplied. Column order cannot be verified; provide "
        f"a contract JSON through the CLI (--feature-contract) or the evaluation request."
    )


def assert_contract_matches_dataset(
    resolved: ResolvedFeatureContract,
    dataset_feature_names: Sequence[str],
    dataset_dtypes: Mapping[str, str] | None = None,
    target_column: str | None = None,
    target_dtype: str | None = None,
) -> None:
    """Require the dataset to expose exactly the contracted features, in order."""

    expected = resolved.feature_names
    actual = tuple(dataset_feature_names)

    if len(expected) != len(actual):
        raise FeatureContractError(
            f"Feature count mismatch for {resolved.contract.schema_id} "
            f"v{resolved.contract.schema_version}: contract expects {len(expected)} "
            f"({list(expected)}), dataset provides {len(actual)} ({list(actual)})"
        )
    if expected != actual:
        missing = [name for name in expected if name not in actual]
        if missing:
            raise FeatureContractError(
                f"Dataset is missing contracted features: {', '.join(missing)}"
            )
        raise FeatureContractError(
            f"Feature order mismatch for {resolved.contract.schema_id} "
            f"v{resolved.contract.schema_version}: contract expects {list(expected)}, "
            f"dataset provides {list(actual)}"
        )

    if dataset_dtypes:
        _assert_dtypes(resolved, dataset_dtypes)

    contract_target = resolved.contract.target
    if contract_target is not None:
        if target_column is not None and contract_target.name != target_column:
            raise FeatureContractError(
                f"Target column mismatch for {resolved.contract.schema_id} "
                f"v{resolved.contract.schema_version}: contract expects '{contract_target.name}', "
                f"dataset uses '{target_column}'"
            )
        if (
            target_dtype is not None
            and contract_target.dtype is not None
            and not _dtype_compatible(contract_target.dtype, target_dtype)
        ):
            raise FeatureContractError(
                f"Target dtype mismatch for {resolved.contract.schema_id} "
                f"v{resolved.contract.schema_version}: expected {contract_target.dtype}, "
                f"found {target_dtype}"
            )


def _assert_dtypes(
    resolved: ResolvedFeatureContract,
    dataset_dtypes: Mapping[str, str],
) -> None:
    mismatches: list[str] = []
    for feature in resolved.contract.features:
        if feature.dtype is None:
            continue
        actual = dataset_dtypes.get(feature.name)
        if actual is None:
            continue
        if not _dtype_compatible(feature.dtype, actual):
            mismatches.append(f"{feature.name} (expected {feature.dtype}, found {actual})")
    if mismatches:
        raise FeatureContractError(
            f"Feature dtype mismatch for {resolved.contract.schema_id} "
            f"v{resolved.contract.schema_version}: {', '.join(mismatches)}"
        )


def _dtype_compatible(declared: str, actual: str) -> bool:
    if declared == actual:
        return True
    # Integer columns satisfy a broader numeric declaration.
    return declared == DTYPE_NUMBER and actual == DTYPE_INTEGER


def classify_numeric_dtype(series_dtype: Any) -> str:
    """Map a pandas dtype to one of the supported contract dtype names."""

    import pandas as pd

    if pd.api.types.is_bool_dtype(series_dtype):
        return DTYPE_BOOLEAN
    if pd.api.types.is_integer_dtype(series_dtype):
        return DTYPE_INTEGER
    if pd.api.types.is_float_dtype(series_dtype):
        return DTYPE_NUMBER
    return DTYPE_STRING


def _parse_feature(entry: Any, index: int) -> FeatureSpec:
    if isinstance(entry, str):
        return FeatureSpec(name=entry.strip())
    if not isinstance(entry, Mapping):
        raise FeatureContractError(
            f"Feature entry #{index} must be a string or an object, received {type(entry).__name__}"
        )
    if "name" not in entry:
        raise FeatureContractError(f"Feature entry #{index} is missing 'name'")
    raw_name = entry["name"]
    if not isinstance(raw_name, str) or not raw_name.strip():
        raise FeatureContractError(
            f"Feature entry #{index} 'name' must be a non-empty string, received {raw_name!r}"
        )
    dtype = entry.get("dtype")
    if dtype is not None and not isinstance(dtype, str):
        raise FeatureContractError(
            f"Feature '{raw_name}' dtype must be a string, received {type(dtype).__name__}"
        )
    return FeatureSpec(name=raw_name.strip(), dtype=dtype.lower() if dtype else None)


def _parse_version(value: Any) -> int:
    if isinstance(value, bool):
        raise FeatureContractError("schemaVersion must be an integer, received boolean")
    if isinstance(value, int):
        return value
    if isinstance(value, str) and value.strip().isdigit():
        return int(value.strip())
    raise FeatureContractError(f"schemaVersion must be a positive integer, received {value!r}")
