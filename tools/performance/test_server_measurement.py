"""Reject missing or invalid tick evidence rather than recording a false zero."""
import json
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

from run_server_benchmark import jfr_tick_p95, report_metrics


class ServerMeasurementTests(unittest.TestCase):
    def setUp(self):
        self.directory = tempfile.TemporaryDirectory()
        self.addCleanup(self.directory.cleanup)
        self.root = Path(self.directory.name)
        self.recording = self.root / "test.jfr"

    def tick_p95(self, durations):
        events = [{"values": {"averageTickDuration": duration}} for duration in durations]
        with patch("run_server_benchmark.find_jdk_tool", return_value=Path("jfr")), \
                patch("run_server_benchmark.subprocess.check_output",
                      return_value=json.dumps({"recording": {"events": events}})):
            return jfr_tick_p95(self.recording)

    def test_missing_jfr_tool_rejected(self):
        with patch("run_server_benchmark.find_jdk_tool", return_value=None):
            with self.assertRaises(RuntimeError):
                jfr_tick_p95(self.recording)

    def test_empty_tick_recording_rejected(self):
        with self.assertRaises(RuntimeError):
            self.tick_p95([])

    def test_invalid_tick_duration_rejected_even_with_valid_sample(self):
        for invalid in ("invalid", "PT0S", "PT-1S", None):
            with self.subTest(invalid=invalid), self.assertRaises(RuntimeError):
                self.tick_p95(["PT0.001S", invalid])

    def test_valid_tick_percentile(self):
        self.assertAlmostEqual(self.tick_p95(["PT0.001S", "PT0.003S"]), 2.9)

    def report(self, server_tick, heap=None, cpu=None):
        document = {
            "serverTick": server_tick,
            "heap": {"allocationRateBytesPerSecond": 0} if heap is None else heap,
            "cpuPercent": {"jvm": {"average": 0}} if cpu is None else cpu,
        }
        (self.root / "jfr-report-test.json").write_text(json.dumps(document), encoding="utf-8")
        with patch("run_server_benchmark.jfr_tick_p95", return_value=2.0):
            return report_metrics(self.root, self.recording)

    def test_missing_or_invalid_mean_rejected(self):
        for value in ({}, {"averageMs": 0}, {"averageMs": -1}, {"averageMs": "nan"}):
            with self.subTest(value=value), self.assertRaises(RuntimeError):
                self.report(value | {"p99": 3})

    def test_missing_or_invalid_p99_rejected(self):
        for value in ({}, {"p99": 0}, {"p99": "inf"}):
            with self.subTest(value=value), self.assertRaises(RuntimeError):
                self.report({"averageMs": 1} | value)

    def test_missing_allocation_or_cpu_rejected(self):
        for arguments in ({"heap": {}}, {"cpu": {}}, {"heap": {"allocationRateBytesPerSecond": -1}}):
            with self.subTest(arguments=arguments), self.assertRaises(RuntimeError):
                self.report({"averageMs": 1, "p99": 3}, **arguments)

    def test_valid_zero_allocation_and_cpu_preserved(self):
        result = self.report({"averageMs": 1, "p99": 3})
        self.assertEqual(result["mean_mspt"], 1)
        self.assertEqual(result["p95_mspt"], 2)
        self.assertEqual(result["p99_mspt"], 3)
        self.assertEqual(result["allocation_bytes_per_second"], 0)
        self.assertEqual(result["jvm_cpu_percent"], 0)


if __name__ == "__main__":
    unittest.main()
