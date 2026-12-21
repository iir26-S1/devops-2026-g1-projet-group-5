import importlib.util
import pathlib
import unittest


spec = importlib.util.spec_from_file_location(
    "retention", pathlib.Path(__file__).with_name("retain-container-versions.py")
)
retention = importlib.util.module_from_spec(spec)
spec.loader.exec_module(retention)


def version(number, tags):
    return {
        "id": number,
        "created_at": f"2026-01-{number:02d}T00:00:00Z",
        "metadata": {"container": {"tags": tags}},
    }


class RetentionTest(unittest.TestCase):
    def test_keeps_newest_and_protects_latest_and_other_tags(self):
        versions = [
            version(1, ["1" * 40, "latest"]),
            version(2, ["2" * 40]),
            version(3, ["3" * 40, "release"]),
            version(4, ["4" * 40]),
            version(5, ["5" * 40]),
            version(6, []),
        ]
        self.assertEqual([2], [item["id"] for item in retention.deletion_candidates(versions, 2)])

    def test_requires_exactly_one_latest(self):
        with self.assertRaises(ValueError):
            retention.deletion_candidates([version(1, ["1" * 40])], 1)
        with self.assertRaises(ValueError):
            retention.deletion_candidates([version(1, ["latest"]), version(2, ["latest"])], 1)


if __name__ == "__main__":
    unittest.main()
