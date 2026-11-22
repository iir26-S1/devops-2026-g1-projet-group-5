from __future__ import annotations

from pathlib import Path

import pytest

from skillgap_mlops.dataset_fingerprint import compute_fingerprint, verify_fingerprint
from skillgap_mlops.errors import DatasetFingerprintError, DatasetMismatchError


def test_identical_files_produce_the_same_digest(tmp_path: Path) -> None:
    first = tmp_path / "first.csv"
    second = tmp_path / "second.csv"
    payload = b"current_level,target_level,label\n1,4,1\n2,5,0\n"
    first.write_bytes(payload)
    second.write_bytes(payload)

    assert compute_fingerprint(first).sha256 == compute_fingerprint(second).sha256


def test_digest_matches_hashlib_reference(tmp_path: Path) -> None:
    import hashlib

    dataset = tmp_path / "dataset.csv"
    payload = b"a,b,label\n1,2,1\n3,4,0\n"
    dataset.write_bytes(payload)

    assert compute_fingerprint(dataset).sha256 == hashlib.sha256(payload).hexdigest()


def test_modifying_the_dataset_changes_the_digest(tmp_path: Path) -> None:
    dataset = tmp_path / "dataset.csv"
    dataset.write_bytes(b"a,b,label\n1,2,1\n")
    original = compute_fingerprint(dataset).sha256

    dataset.write_bytes(b"a,b,label\n1,2,0\n")

    assert compute_fingerprint(dataset).sha256 != original


def test_streaming_chunk_size_does_not_change_the_digest(tmp_path: Path) -> None:
    dataset = tmp_path / "dataset.csv"
    dataset.write_bytes(b"x" * 5000)

    assert compute_fingerprint(dataset, chunk_size=7).sha256 == compute_fingerprint(dataset).sha256


def test_size_and_short_version_are_reported(tmp_path: Path) -> None:
    dataset = tmp_path / "dataset.csv"
    dataset.write_bytes(b"1234567890")
    fingerprint = compute_fingerprint(dataset)

    assert fingerprint.size_bytes == 10
    assert fingerprint.dataset_version == fingerprint.sha256[:12]
    assert len(fingerprint.dataset_version) == 12


def test_missing_dataset_fails_explicitly(tmp_path: Path) -> None:
    with pytest.raises(DatasetFingerprintError, match="not found"):
        compute_fingerprint(tmp_path / "absent.csv")


def test_directory_is_rejected(tmp_path: Path) -> None:
    with pytest.raises(DatasetFingerprintError, match="not a regular file"):
        compute_fingerprint(tmp_path)


def test_invalid_chunk_size_is_rejected(tmp_path: Path) -> None:
    dataset = tmp_path / "dataset.csv"
    dataset.write_bytes(b"data")

    with pytest.raises(DatasetFingerprintError, match="Chunk size must be positive"):
        compute_fingerprint(dataset, chunk_size=0)


def test_verify_accepts_matching_digest(tmp_path: Path) -> None:
    dataset = tmp_path / "dataset.csv"
    dataset.write_bytes(b"a,b,label\n1,2,1\n")
    expected = compute_fingerprint(dataset).sha256

    assert verify_fingerprint(dataset, expected.upper()).sha256 == expected


def test_verify_rejects_modified_dataset(tmp_path: Path) -> None:
    dataset = tmp_path / "dataset.csv"
    dataset.write_bytes(b"a,b,label\n1,2,1\n")
    expected = compute_fingerprint(dataset).sha256
    dataset.write_bytes(b"a,b,label\n9,9,9\n")

    with pytest.raises(DatasetMismatchError, match="Dataset hash mismatch"):
        verify_fingerprint(dataset, expected)


def test_verify_requires_expected_digest(tmp_path: Path) -> None:
    dataset = tmp_path / "dataset.csv"
    dataset.write_bytes(b"data")

    with pytest.raises(DatasetFingerprintError, match="expected dataset SHA-256"):
        verify_fingerprint(dataset, "   ")


def test_metadata_contains_version_information(tmp_path: Path) -> None:
    dataset = tmp_path / "dataset.csv"
    dataset.write_bytes(b"a,b,label\n1,2,1\n")
    metadata = compute_fingerprint(dataset).to_metadata()

    assert metadata["name"] == "dataset.csv"
    assert metadata["version"] == metadata["sha256"][:12]
    assert metadata["size_bytes"] == 16
