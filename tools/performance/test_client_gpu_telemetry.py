import json
from pathlib import Path
import tempfile
import unittest
from client_gpu_telemetry import collect_metrics


class TelemetryTests(unittest.TestCase):
    def setUp(self):
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.path = Path(temp.name)
        self.rows = [
            dict(pid=123, identity="unique", before_ms=t-10, after_ms=t+10,
                 engines={"gpu":i*5_000_000}, adapters=["adapter"],
                 gpu_timestamp=t*10000, logical_cpus=16, external_gpu_peak_percent=5,
                 rss_bytes=1000, cpu_seconds=i*.25, dedicated_bytes=500,
                 shared_bytes=20)
            for i,t in enumerate((1000,2000,3000,4000,5000))
        ]
        self.window = "123,1500,4500"

    def collect(self):
        (self.path/"telemetry-window.txt").write_text(self.window)
        (self.path/"process-telemetry.jsonl").write_text(
            "\n".join(json.dumps(row) for row in self.rows))
        return collect_metrics(self.path, 300, 3.0)

    def test_interpolates_only_measurement_interval(self):
        result = self.collect()
        self.assertAlmostEqual(float(result["gpu_busy_ms_per_frame"]), 5)
        self.assertEqual(result["resident_bytes"],"1000")
        self.assertEqual(result["gpu_dedicated_bytes"],"500")
        self.assertEqual(result["telemetry_samples"],"3")

    def test_uint64_wrap(self):
        for i,row in enumerate(self.rows):
            row["engines"]["gpu"] = ((1 << 64) - 6_000_000 + i*5_000_000) % (1 << 64)
        self.assertAlmostEqual(float(self.collect()["gpu_busy_ms_per_frame"]),5)

    def test_stale_provider_timestamp(self):
        self.rows[2]["gpu_timestamp"] = self.rows[1]["gpu_timestamp"]
        with self.assertRaises(ValueError):
            self.collect()

    def test_external_contention_is_recorded(self):
        self.rows[2]["external_gpu_peak_percent"] = 85
        self.assertEqual(float(self.collect()["external_gpu_peak_percent"]),85)

    def test_missing_boundary(self):
        self.rows.pop()
        with self.assertRaises(ValueError):
            self.collect()

    def test_pid_reuse(self):
        self.rows[2]["identity"] = "different"
        with self.assertRaises(ValueError):
            self.collect()

    def test_counter_reset(self):
        self.rows[2]["engines"]["gpu"] = 0
        with self.assertRaises(ValueError):
            self.collect()

    def test_missing_engine(self):
        self.rows[2]["engines"] = {}
        with self.assertRaises(ValueError):
            self.collect()

    def test_no_gpu_activity(self):
        for row in self.rows:
            row["engines"]["gpu"] = 0
        with self.assertRaises(ValueError):
            self.collect()

    def test_invalid_window(self):
        self.window = "123,1000,2000"
        with self.assertRaises(ValueError):
            self.collect()

    def test_gpu_memory_missing(self):
        self.rows[2]["dedicated_bytes"] = 0
        with self.assertRaises(ValueError):
            self.collect()

    def test_slow_query(self):
        self.rows[2]["after_ms"] += 1500
        with self.assertRaises(ValueError):
            self.collect()


if __name__ == "__main__":
    unittest.main()
