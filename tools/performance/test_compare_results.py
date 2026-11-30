"""Regression tests for server benchmark comparison admission."""
import csv
import json
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

from compare_results import validate_metadata, read_medians


class ComparisonTests(unittest.TestCase):
    def setUp(self):
        self.directory = tempfile.TemporaryDirectory()
        self.addCleanup(self.directory.cleanup)
        root = Path(self.directory.name)
        self.before, self.after = root / "before", root / "after"
        self.before.mkdir()
        self.after.mkdir()
        self.metadata = {
            "minecraft_version": "26.3.0", "neo_version": "26.3.0.103",
            "scenario": "logistics-4096-active", "runs": 3,
            "warmup_seconds": 15, "measure_seconds": 30, "template_fingerprint": "fixture",
            "setup_commands": [], "java_home": "", "operating_system": "Windows",
            "processor": "test CPU",
        }
        self.write_metadata(self.before)
        self.write_metadata(self.after)

    def write_metadata(self, path, **changes):
        (path / "metadata.json").write_text(json.dumps(self.metadata | changes), encoding="utf-8")

    def write_runs(self, rows, fields=("run", "mean_mspt", "p95_mspt"), *, directory=None):
        with ((directory or self.before) / "runs.csv").open("w", encoding="utf-8", newline="") as stream:
            writer = csv.writer(stream)
            writer.writerow(fields)
            writer.writerows(rows)

    def compare(self, *options):
        return subprocess.run(
            [sys.executable, str(Path(__file__).with_name("compare_results.py")),
             str(self.before), str(self.after), *options],
            capture_output=True, text=True, check=False,
        )

    def allocation_series(self, before, after):
        fields = ("run", "mean_mspt", "p95_mspt", "allocation_bytes_per_second")
        self.write_runs([(i, 2, 4, before) for i in range(1, 4)], fields)
        self.write_runs([(i, 1, 2, after) for i in range(1, 4)], fields, directory=self.after)

    def test_allocation_regression_rejects_even_with_mspt_improvement(self):
        self.allocation_series(100, 107)
        self.assertEqual(self.compare().returncode, 0)
        result = self.compare("--no-allocation-regression")
        self.assertEqual(result.returncode, 2, result.stdout + result.stderr)
        self.assertIn("acceptance,rejected", result.stdout)

    def test_equal_or_lower_allocation_accepted(self):
        for after in (100, 99, 0):
            with self.subTest(after=after):
                self.allocation_series(100, after)
                result = self.compare("--no-allocation-regression")
                self.assertEqual(result.returncode, 0, result.stdout + result.stderr)

    def test_zero_baseline_allocation_cannot_increase(self):
        self.allocation_series(0, 1)
        result = self.compare("--no-allocation-regression")
        self.assertEqual(result.returncode, 2, result.stdout + result.stderr)
        self.assertIn("acceptance,rejected", result.stdout)

    def test_allocation_gate_requires_evidence_in_both_series(self):
        self.write_runs([(i, 2, 4) for i in range(1, 4)])
        self.write_runs([(i, 1, 2) for i in range(1, 4)], directory=self.after)
        result = self.compare("--no-allocation-regression")
        self.assertNotEqual(result.returncode, 0)
        self.assertIn("allocation_bytes_per_second", result.stderr)

    def test_matching_metadata(self):
        self.assertEqual(validate_metadata(self.before, self.after), 3)

    def test_changed_setup_rejected(self):
        self.write_metadata(self.after, setup_commands=["tick rate 10"])
        with self.assertRaisesRegex(ValueError, "setup_commands"):
            validate_metadata(self.before, self.after)

    def test_changed_environment_rejected(self):
        self.write_metadata(self.after, processor="different CPU")
        with self.assertRaisesRegex(ValueError, "processor"):
            validate_metadata(self.before, self.after)

    def test_missing_metadata_rejected_even_on_both_sides(self):
        del self.metadata["setup_commands"]
        self.write_metadata(self.before)
        self.write_metadata(self.after)
        with self.assertRaisesRegex(ValueError, "Incomplete"):
            validate_metadata(self.before, self.after)

    def test_local_needs_five_replicas(self):
        with self.assertRaisesRegex(ValueError, "at least 5"):
            validate_metadata(self.before, self.after, minimum_runs=5)

    def test_medians(self):
        self.write_runs([(1, 0.8, 1.5), (2, 0.4, 1.0), (3, 0.6, 1.2)])
        self.assertEqual(read_medians(self.before, 3), {"mean_mspt": 0.6, "p95_mspt": 1.2})

    def test_incomplete_or_duplicate_rows_rejected(self):
        for rows in ([(1, 1, 2)], [(1, 1, 2), (2, 1, 2), (2, 1, 2)]):
            self.write_runs(rows)
            with self.assertRaisesRegex(ValueError, "Incomplete"):
                read_medians(self.before, 3)

    def test_missing_primary_rejected(self):
        self.write_runs([(1, 1), (2, 1), (3, 1)], fields=("run", "mean_mspt"))
        with self.assertRaisesRegex(ValueError, "Missing primary"):
            read_medians(self.before, 3)

    def test_zero_primary_rejected_even_when_other_replicas_are_valid(self):
        for row in ((1, 0, 2), (1, 1, 0)):
            self.write_runs([row, (2, 1, 2), (3, 1, 2)])
            with self.assertRaisesRegex(ValueError, "Invalid metric"):
                read_medians(self.before, 3)

    def test_nonfinite_and_negative_rejected(self):
        for value in ("nan", "inf", -1):
            self.write_runs([(1, value, 2), (2, 1, 2), (3, 1, 2)])
            with self.assertRaisesRegex(ValueError, "Invalid metric"):
                read_medians(self.before, 3)


if __name__ == "__main__":
    unittest.main()
