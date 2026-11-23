from __future__ import annotations

import pytest

from skillgap_mlops.errors import (
    ExperimentTrackingError,
    SemanticVersionError,
    SkillGapMlopsError,
)
from skillgap_mlops.semantic_version import validate_semantic_version
from skillgap_mlops.settings import (
    ARTIFACT_ROOT_ENV,
    EXPERIMENT_NAME_ENV,
    TRACKING_URI_ENV,
    load_settings,
)


@pytest.mark.parametrize("value", ["v1.0.0", "v0.1.0", "v12.34.56", "  v2.0.3  "])
def test_valid_semantic_versions(value: str) -> None:
    assert validate_semantic_version(value) == value.strip()


@pytest.mark.parametrize("value", ["1.0.0", "v1.0", "v1.0.0-rc1", "v01.0.0", "", "vv1.0.0", "v1.0.0.0"])
def test_invalid_semantic_versions(value: str) -> None:
    with pytest.raises(SemanticVersionError):
        validate_semantic_version(value)


def test_semantic_version_requires_string() -> None:
    with pytest.raises(SemanticVersionError, match="must be a string"):
        validate_semantic_version(100)  # type: ignore[arg-type]


def test_settings_from_environment(monkeypatch: pytest.MonkeyPatch, tmp_path) -> None:
    monkeypatch.setenv(TRACKING_URI_ENV, "http://mlflow:5000")
    monkeypatch.setenv(ARTIFACT_ROOT_ENV, str(tmp_path / "artifacts"))
    monkeypatch.setenv(EXPERIMENT_NAME_ENV, "custom-experiment")

    settings = load_settings()

    assert settings.tracking_uri == "http://mlflow:5000"
    assert settings.artifact_root == (tmp_path / "artifacts").resolve()
    assert settings.experiment_name == "custom-experiment"


def test_explicit_arguments_override_environment(monkeypatch: pytest.MonkeyPatch, tmp_path) -> None:
    monkeypatch.setenv(TRACKING_URI_ENV, "http://ignored:5000")
    monkeypatch.setenv(EXPERIMENT_NAME_ENV, "ignored-experiment")

    settings = load_settings(
        tracking_uri="http://explicit:5000",
        artifact_root=tmp_path / "explicit",
        experiment_name="explicit-experiment",
    )

    assert settings.tracking_uri == "http://explicit:5000"
    assert settings.experiment_name == "explicit-experiment"


def test_defaults_use_relative_repository_store(monkeypatch: pytest.MonkeyPatch) -> None:
    for name in (TRACKING_URI_ENV, ARTIFACT_ROOT_ENV, EXPERIMENT_NAME_ENV):
        monkeypatch.delenv(name, raising=False)

    settings = load_settings()

    assert settings.tracking_uri.startswith("sqlite:///")
    assert "mlflow.db" in settings.tracking_uri
    assert settings.artifact_root.is_absolute()
    assert settings.experiment_name == "skillgap-model-training"


def test_relative_artifact_root_is_rejected(tmp_path, monkeypatch) -> None:
    monkeypatch.chdir(tmp_path)
    with pytest.raises(ValueError, match="absolute path"):
        load_settings(artifact_root="relative/path", experiment_name="exp")


def test_error_hierarchy_is_consistent() -> None:
    assert issubclass(ExperimentTrackingError, SkillGapMlopsError)
    assert issubclass(SemanticVersionError, SkillGapMlopsError)
