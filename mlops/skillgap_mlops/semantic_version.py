from __future__ import annotations

import re

from .errors import SemanticVersionError

SEMANTIC_VERSION_PATTERN = re.compile(r"^v(?:0|[1-9]\d*)\.(?:0|[1-9]\d*)\.(?:0|[1-9]\d*)$")

SEMANTIC_VERSION_EXAMPLE = "v1.0.0"


def validate_semantic_version(value: str) -> str:
    if not isinstance(value, str):
        raise SemanticVersionError(f"Semantic version must be a string, received {type(value).__name__}")
    candidate = value.strip()
    if not SEMANTIC_VERSION_PATTERN.fullmatch(candidate):
        raise SemanticVersionError(
            f"Semantic version '{value}' must match MAJOR.MINOR.PATCH with a 'v' prefix "
            f"(for example '{SEMANTIC_VERSION_EXAMPLE}')"
        )
    return candidate
