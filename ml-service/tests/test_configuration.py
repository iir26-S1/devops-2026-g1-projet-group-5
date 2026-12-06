import pytest

from resources import required_setting


@pytest.mark.parametrize("value", [None, "", "  "])
def test_required_setting_rejects_missing_or_blank_values(monkeypatch, value) -> None:
    if value is None:
        monkeypatch.delenv("TEST_SERVICE_SETTING", raising=False)
    else:
        monkeypatch.setenv("TEST_SERVICE_SETTING", value)
    with pytest.raises(RuntimeError, match="TEST_SERVICE_SETTING"):
        required_setting("TEST_SERVICE_SETTING")
