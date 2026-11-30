"""Fail-closed admission for client resource comparisons."""
import csv
import json
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

from compare_client_results import METADATA_KEYS
from client_gpu_telemetry import PROVIDER


class StrictClientComparisonTests(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        root = Path(self.temp.name)
        self.before, self.after = root / "before", root / "after"
        self.metadata = dict.fromkeys(METADATA_KEYS, "fixture")
        self.metadata.update(runs=3, backend_requested="opengl", warmup_seconds=15,
            measure_seconds=30, ui_fixture="", operating_system="Windows",
            processor="CPU", graphics_adapters=["GPU"], gpu_driver="test",
            gpu_measurement_provider=PROVIDER, java_runtime="25",
            gui_scale=2, language="es_es", main_arm="right", open_block=[],
            template_fingerprint="abc", workload_fingerprint="def")
        self.row = dict(mean_frame_ms=2, p95_frame_ms=4, p99_frame_ms=5,
            jvm_cpu_percent=8, resident_bytes=1000, allocation_bytes_per_second=30,
            gpu_busy_ms_per_frame=1, gpu_dedicated_bytes=200, gpu_shared_bytes=20,
            external_gpu_peak_percent=5, frames=3000,
            backend="OpenGL", measured_seconds=30, jfr_file="recording.jfr")
        for path in (self.before, self.after):
            path.mkdir()
            self.write(path)

    def write(self, path, changes=None, missing=None, metadata=None):
        row = self.row | (changes or {})
        generated=[]
        for run in range(1,4):
            folder=path/f"run-{run}"
            folder.mkdir(exist_ok=True)
            samples=[]
            # Valid synthetic WDDM data, with a 30 second interval.
            for sec in range(33):
                time=sec*1000
                samples.append(dict(pid=123, identity="fixture", before_ms=time-10,after_ms=time+10,
                    gpu_timestamp=time*10000, logical_cpus=4, adapters=["adapter"],
                    engines={"gpu":int(sec*row["gpu_busy_ms_per_frame"]*1000000)}
                        if isinstance(row["gpu_busy_ms_per_frame"],(int,float)) and 0<=row["gpu_busy_ms_per_frame"]<10 else {"gpu":sec*1000000},
                    cpu_seconds=sec*row["jvm_cpu_percent"]*.04 if 0<row["jvm_cpu_percent"]<100 else sec*.32,
                    rss_bytes=row["resident_bytes"], dedicated_bytes=row["gpu_dedicated_bytes"],
                    shared_bytes=row["gpu_shared_bytes"], external_gpu_peak_percent=row["external_gpu_peak_percent"]))
            (folder/"telemetry-window.txt").write_text("123,1000,31000")
            (folder/"process-telemetry.jsonl").write_text("\n".join(json.dumps(r) for r in samples))
            (folder/"recording.jfr").write_bytes(b"fixture")
            replica=dict(run=run,**row)
            replica.update(jfr_file=f"run-{run}/recording.jfr",
                telemetry_file=f"run-{run}/process-telemetry.jsonl",
                telemetry_window_file=f"run-{run}/telemetry-window.txt", telemetry_samples=31)
            if missing:
                del replica[missing]
            generated.append(replica)
        (path/"metadata.json").write_text(json.dumps(self.metadata | (metadata or {})), encoding="utf8")
        with (path/"runs.csv").open("w", newline="", encoding="utf8") as f:
            writer = csv.DictWriter(f, fieldnames=list(generated[0]))
            writer.writeheader()
            writer.writerows(generated)
        (path/"summary.csv").write_text("median_mean_frame_ms,median_p95_frame_ms\n2,4\n", encoding="utf8")

    def compare(self):
        return subprocess.run([sys.executable, str(Path(__file__).with_name("compare_client_results.py")),
            str(self.before), str(self.after), "--strict-resources", "--stability-only", "--skip-images"],
            capture_output=True, text=True)

    def test_equal_resources_pass(self):
        result = self.compare()
        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)

    def test_any_resource_regression_fails(self):
        for metric in ("resident_bytes","jvm_cpu_percent","gpu_busy_ms_per_frame","gpu_dedicated_bytes","gpu_shared_bytes",
                       "allocation_bytes_per_second","mean_frame_ms","p95_frame_ms","p99_frame_ms"):
            with self.subTest(metric=metric):
                self.write(self.after, {metric:self.row[metric]+1})
                result = self.compare()
                self.assertEqual(result.returncode, 2, result.stdout + result.stderr)

    def test_missing_nonfinite_or_zero_telemetry_fails(self):
        for metric in ("gpu_busy_ms_per_frame","gpu_dedicated_bytes","resident_bytes","jvm_cpu_percent"):
            with self.subTest(metric=metric):
                self.write(self.after, missing=metric)
                self.assertNotEqual(self.compare().returncode,0)
                for value in (0,float("nan"),float("inf")):
                    self.write(self.after,{metric:value})
                    self.assertNotEqual(self.compare().returncode,0)

    def test_environment_and_backend_mismatch_fail(self):
        self.write(self.after, metadata={"gpu_driver":"different"})
        self.assertNotEqual(self.compare().returncode,0)
        self.write(self.after,{"backend":"Vulkan"})
        self.assertNotEqual(self.compare().returncode,0)

    def test_external_gpu_contention_fails(self):
        self.write(self.after,{"external_gpu_peak_percent":85})
        self.assertNotEqual(self.compare().returncode,0)

    def test_raw_telemetry_is_required_and_recomputed(self):
        (self.after/"run-1/process-telemetry.jsonl").unlink()
        self.assertNotEqual(self.compare().returncode,0)
        self.write(self.after)
        path=self.after/"runs.csv"
        with path.open(encoding="utf8") as handle:
            rows=list(csv.DictReader(handle))
        rows[0]["resident_bytes"]="1"
        with path.open("w",newline="") as handle:
            writer=csv.DictWriter(handle,fieldnames=list(rows[0]))
            writer.writeheader()
            writer.writerows(rows)
        self.assertNotEqual(self.compare().returncode,0)

    def test_missing_replica_fails(self):
        p=self.after/"runs.csv"
        p.write_text("\n".join(p.read_text().splitlines()[:-1])+"\n",encoding="utf8")
        self.assertNotEqual(self.compare().returncode,0)

if __name__ == "__main__":
    unittest.main()
