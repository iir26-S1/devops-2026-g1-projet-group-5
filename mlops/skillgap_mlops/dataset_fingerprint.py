from __future__ import annotations

import hashlib
from dataclasses import dataclass
from pathlib import Path

from .errors import DatasetFingerprintError, DatasetMismatchError

DEFAULT_CHUNK_SIZE = 1024 * 1024
SHORT_VERSION_LENGTH = 12


@dataclass(frozen=True)
class DatasetFingerprint:
    path: Path
    sha256: str
    size_bytes: int

    @property
    def dataset_version(self) -> str:
        return self.sha256[:SHORT_VERSION_LENGTH]

    def to_metadata(self) -> dict[str, str | int]:
        return {
            "name": self.path.name,
            "path": str(self.path),
            "sha256": self.sha256,
            "version": self.dataset_version,
            "size_bytes": self.size_bytes,
        }


def compute_fingerprint(path: str | Path, chunk_size: int = DEFAULT_CHUNK_SIZE) -> DatasetFingerprint:
    """Hash a dataset by streaming it, so arbitrarily large files stay memory bounded."""

    if chunk_size <= 0:
        raise DatasetFingerprintError(f"Chunk size must be positive, received {chunk_size}")

    dataset_path = Path(path).expanduser()
    if not dataset_path.exists():
        raise DatasetFingerprintError(f"Dataset file not found: {dataset_path}")
    if not dataset_path.is_file():
        raise DatasetFingerprintError(f"Dataset path is not a regular file: {dataset_path}")

    digest = hashlib.sha256()
    size_bytes = 0
    try:
        with dataset_path.open("rb") as stream:
            while chunk := stream.read(chunk_size):
                digest.update(chunk)
                size_bytes += len(chunk)
    except OSError as error:
        raise DatasetFingerprintError(f"Unable to read dataset file {dataset_path}: {error}") from error

    return DatasetFingerprint(
        path=dataset_path.resolve(),
        sha256=digest.hexdigest(),
        size_bytes=size_bytes,
    )


def verify_fingerprint(
    path: str | Path,
    expected_sha256: str,
    chunk_size: int = DEFAULT_CHUNK_SIZE,
) -> DatasetFingerprint:
    """Compare the dataset on disk with the digest recorded for a training run."""

    expected = expected_sha256.strip().lower()
    if not expected:
        raise DatasetFingerprintError("An expected dataset SHA-256 digest is required")

    fingerprint = compute_fingerprint(path, chunk_size=chunk_size)
    if fingerprint.sha256 != expected:
        raise DatasetMismatchError(
            f"Dataset hash mismatch for {fingerprint.path}: expected {expected}, "
            f"computed {fingerprint.sha256}"
        )
    return fingerprint
