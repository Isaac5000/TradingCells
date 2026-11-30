#!/usr/bin/env python3
"""Compare client frame/JFR results and deterministic captures."""

from __future__ import annotations

import argparse
import csv
import json
import math
import statistics
from pathlib import Path

from platform_tools import configure_utf8_stdio
from client_gpu_telemetry import PROVIDER, EXTERNAL_GPU_LIMIT, collect_metrics


LOWER_IS_BETTER = (
    "median_mean_frame_ms",
    "median_p50_frame_ms",
    "median_p95_frame_ms",
    "median_p99_frame_ms",
    "median_jvm_cpu_percent",
    "median_allocation_bytes_per_second",
    "median_resident_bytes",
    "median_packets_sent",
    "median_packet_bytes_sent",
)
HIGHER_IS_BETTER = ("median_frames_per_second",)
PRIMARY_METRICS = ("median_mean_frame_ms", "median_p95_frame_ms")
METADATA_KEYS = (
    "minecraft_version",
    "neo_version",
    "backend_requested",
    "scenario",
    "runs",
    "warmup_seconds",
    "measure_seconds",
    "resolution",
    "with_rei",
    "with_trading_cells",
    "quick_play_world",
    "camera",
    "template_fingerprint",
)


def read_single_csv(path: Path) -> dict[str, str]:
    with path.open(encoding="utf-8", newline="") as handle:
        rows = list(csv.DictReader(handle))
    if len(rows) != 1:
        raise ValueError(f"Expected exactly one row in {path}")
    return rows[0]


def validate_metadata(
    baseline: Path,
    candidate: Path,
    allow_mod_presence_difference: bool,
) -> None:
    before = json.loads((baseline / "metadata.json").read_text(encoding="utf-8"))
    after = json.loads((candidate / "metadata.json").read_text(encoding="utf-8"))
    differences = [
        key
        for key in METADATA_KEYS
        if before.get(key) != after.get(key)
        and not (allow_mod_presence_difference and key == "with_trading_cells")
    ]
    if differences:
        details = ", ".join(
            f"{key}={before.get(key)!r}/{after.get(key)!r}" for key in differences
        )
        raise ValueError(f"Benchmark metadata differs: {details}")


def compare_images(
    baseline: Path,
    candidate: Path,
    maximum_changed_pixels: int,
    maximum_channel_delta: int,
) -> bool:
    try:
        from PIL import Image, ImageChops
    except ImportError as exception:
        raise RuntimeError("Pillow is required for screenshot comparison") from exception

    with (baseline / "runs.csv").open(encoding="utf-8", newline="") as handle:
        before_runs = list(csv.DictReader(handle))
    with (candidate / "runs.csv").open(encoding="utf-8", newline="") as handle:
        after_runs = list(csv.DictReader(handle))
    if len(before_runs) != len(after_runs):
        raise ValueError("Baseline and candidate have a different number of client runs")
    accepted = True
    print("image_run,changed_pixels,max_channel_delta,status")
    for index, (before_row, after_row) in enumerate(zip(before_runs, after_runs), start=1):
        before_name = before_row.get("screenshot_file", "")
        after_name = after_row.get("screenshot_file", "")
        if not before_name or not after_name:
            raise ValueError(f"Missing screenshot for run {index}")
        with Image.open(baseline / before_name) as before_source:
            with Image.open(candidate / after_name) as after_source:
                with before_source.convert("RGBA") as before_image:
                    with after_source.convert("RGBA") as after_image:
                        if before_image.size != after_image.size:
                            raise ValueError(
                                f"Screenshot dimensions differ in run {index}: "
                                f"{before_image.size}/{after_image.size}"
                            )
                        difference = ImageChops.difference(before_image, after_image)
                        pixels = list(difference.get_flattened_data())
                        changed = sum(
                            1 for pixel in pixels if max(pixel) > maximum_channel_delta
                        )
                        largest_delta = max((max(pixel) for pixel in pixels), default=0)
        run_accepted = changed <= maximum_changed_pixels
        accepted &= run_accepted
        print(
            f"{index},{changed},{largest_delta},"
            f"{'identical' if run_accepted else 'different'}"
        )
    return accepted


# Opt-in gate for changes that must not trade CPU, RAM or GPU for aesthetics.
STRICT_METRICS = (
    "mean_frame_ms", "p95_frame_ms", "p99_frame_ms", "jvm_cpu_percent",
    "resident_bytes", "allocation_bytes_per_second", "gpu_busy_ms_per_frame",
    "gpu_dedicated_bytes", "gpu_shared_bytes",
)
STRICT_METADATA = METADATA_KEYS + (
    "gui_scale", "language", "main_arm", "open_block", "ui_fixture",
    "operating_system", "processor", "graphics_adapters", "gpu_driver",
    "gpu_measurement_provider", "java_runtime", "workload_fingerprint",
)


def evidence_path(directory: Path, row: dict, field: str) -> Path:
    path = (directory / row.get(field, "")).resolve()
    if not path.is_relative_to(directory) or not path.is_file() or not path.stat().st_size:
        raise ValueError(f"Missing {field}: {directory}")
    return path


def validate_process_evidence(directory: Path, row: dict, duration: float) -> None:
    telemetry = evidence_path(directory, row, "telemetry_file")
    window = evidence_path(directory, row, "telemetry_window_file")
    if (telemetry.name != "process-telemetry.jsonl" or window.name != "telemetry-window.txt"
            or telemetry.parent != window.parent):
        raise ValueError("Process counter evidence files do not share a run")
    measured = collect_metrics(telemetry.parent, int(row["frames"]), duration)
    if float(measured["external_gpu_peak_percent"]) > EXTERNAL_GPU_LIMIT:
        raise ValueError("External GPU contention invalidates the performance comparison")
    for key, value in measured.items():
        if not math.isclose(float(row[key]), float(value), rel_tol=1e-9, abs_tol=1e-8):
            raise ValueError(f"Reported {key} differs from raw process telemetry")


def strict_medians(directory: Path, metadata: dict) -> dict[str, float]:
    with (directory / "runs.csv").open(encoding="utf-8", newline="") as handle:
        rows = list(csv.DictReader(handle))
    if [int(row["run"]) for row in rows] != list(range(1, metadata["runs"] + 1)):
        raise ValueError(f"Incomplete replica evidence: {directory}")
    used_evidence = set()
    for row in rows:
        if metadata["backend_requested"].lower() not in row.get("backend", "").lower():
            raise ValueError(f"Effective backend mismatch: {directory}")
        duration = float(row["measured_seconds"])
        if not math.isfinite(duration) or duration < metadata["measure_seconds"] * .95:
            raise ValueError(f"Incomplete measurement interval: {directory}")
        recording = evidence_path(directory, row, "jfr_file")
        telemetry = evidence_path(directory, row, "telemetry_file")
        if recording in used_evidence or telemetry in used_evidence:
            raise ValueError("Duplicate replica evidence")
        used_evidence.update((recording, telemetry))
        validate_process_evidence(directory, row, duration)
        if metadata["scenario"].startswith("assembler-"):
            observed = read_single_csv(evidence_path(directory, row, "assembler_evidence_file"))
            _, count, state, view = metadata["scenario"].split("-")
            count = int(count)
            expected_running = count if state == "active" else 0
            if (int(observed["machines"]) != count
                    or int(observed["min_running"]) != expected_running
                    or int(observed["max_running"]) != expected_running
                    or int(observed["server_samples"]) < 2
                    or int(observed["render_samples"]) < 2
                    or (view == "away" and int(observed["max_visible"]) != 0)
                    or (view == "distant" and (int(observed["max_nearby"]) != 0 or int(observed["max_visible"]) == 0))
                    or (view == "visible" and int(observed["max_nearby"]) == 0)):
                raise ValueError("Observed assembler workload does not match the scenario")
    result = {}
    for metric in STRICT_METRICS:
        values = []
        for row in rows:
            try:
                value = float(row[metric])
            except (KeyError, TypeError, ValueError) as error:
                raise ValueError(f"Missing or invalid {metric}: {directory}") from error
            # Zero GPU/CPU/RSS can be missing counters. Allocation may genuinely be zero.
            if not math.isfinite(value) or value < 0 or (value == 0 and metric not in ("allocation_bytes_per_second", "gpu_shared_bytes")):
                raise ValueError(f"Invalid {metric}: {directory}")
            values.append(value)
        result[metric] = statistics.median(values)
    return result


def compare_strict_resources(baseline: Path, candidate: Path) -> bool:
    before, after = (json.loads((p / "metadata.json").read_text(encoding="utf8"))
                     for p in (baseline, candidate))
    for metadata in (before, after):
        missing = [key for key in STRICT_METADATA if key not in metadata]
        if missing:
            raise ValueError(f"Missing strict metadata: {', '.join(missing)}")
        for key in ("template_fingerprint", "workload_fingerprint", "operating_system",
                    "processor", "graphics_adapters", "gpu_driver", "gpu_measurement_provider", "java_runtime"):
            if not metadata[key]:
                raise ValueError(f"Empty strict metadata: {key}")
        if type(metadata["runs"]) is not int or metadata["runs"] < 3 or metadata["ui_fixture"]:
            raise ValueError("Strict resource comparison requires >=3 performance replicas, not UI fixtures")
        if metadata["gpu_measurement_provider"] != PROVIDER:
            raise ValueError("Unsupported or unverified process telemetry provider")
        if metadata["backend_requested"] not in ("opengl", "vulkan"):
            raise ValueError("Unknown graphics backend")
        for key in ("warmup_seconds", "measure_seconds"):
            if not isinstance(metadata[key], (float, int)) or not math.isfinite(metadata[key]) or metadata[key] <= 0:
                raise ValueError(f"Invalid duration: {key}")
    differences = [key for key in STRICT_METADATA if before[key] != after[key]]
    if differences:
        raise ValueError(f"Strict environment/workload mismatch: {', '.join(differences)}")
    if before["scenario"].startswith("assembler-"):
        for key in ("harness_fingerprint","resources_fingerprint"):
            if not before.get(key) or before[key] != after.get(key):
                raise ValueError(f"Missing or different {key}")
        if (not before.get("code_fingerprint") or not after.get("code_fingerprint")
                or before["code_fingerprint"] == after["code_fingerprint"]
                or before.get("candidate_overlay") is not False or after.get("candidate_overlay") is not True):
            raise ValueError("Assembler A/B must identify different baseline and detached candidate classes")
    old, new = strict_medians(baseline, before), strict_medians(candidate, after)
    accepted = True
    print("strict_metric,baseline,candidate,status")
    for metric in STRICT_METRICS:
        passed = new[metric] <= old[metric]
        accepted &= passed
        print(f"{metric},{old[metric]:.6f},{new[metric]:.6f},{'stable_or_better' if passed else 'regressed'}")
    return accepted


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("baseline", type=Path)
    parser.add_argument("candidate", type=Path)
    parser.add_argument("--risk", choices=("local", "structural"), default="structural")
    parser.add_argument("--minimum-improvement", type=float)
    parser.add_argument("--maximum-regression", type=float, default=1.0)
    parser.add_argument("--maximum-changed-pixels", type=int, default=0)
    parser.add_argument("--maximum-channel-delta", type=int, default=0)
    parser.add_argument("--skip-images", action="store_true")
    parser.add_argument("--strict-resources", action="store_true",
                        help="Require CPU, RAM, GPU and VRAM replica evidence and reject any median increase.")
    parser.add_argument(
        "--stability-only",
        action="store_true",
        help="Accept unchanged baselines without requiring an improvement.",
    )
    parser.add_argument(
        "--allow-mod-presence-difference",
        action="store_true",
        help="Permit the vanilla control to compare Trading Cells enabled and disabled.",
    )
    args = parser.parse_args()
    minimum = args.minimum_improvement
    if minimum is None:
        minimum = 3.0 if args.risk == "local" else 10.0

    baseline = args.baseline.resolve()
    candidate = args.candidate.resolve()
    validate_metadata(baseline, candidate, args.allow_mod_presence_difference)
    before = read_single_csv(baseline / "summary.csv")
    after = read_single_csv(candidate / "summary.csv")

    accepted_route = False
    regressed = False
    print("metric,baseline,candidate,improvement_percent,status")
    for metric in LOWER_IS_BETTER + HIGHER_IS_BETTER:
        if metric not in before or metric not in after:
            continue
        old = float(before[metric])
        new = float(after[metric])
        if old == 0.0:
            improvement = 0.0 if new == 0.0 else float("-inf")
        elif metric in HIGHER_IS_BETTER:
            improvement = 100.0 * (new - old) / old
        else:
            improvement = 100.0 * (old - new) / old
        accepted_route |= metric in PRIMARY_METRICS and improvement >= minimum
        metric_regressed = metric in PRIMARY_METRICS and improvement < -args.maximum_regression
        regressed |= metric_regressed
        status = "improved" if improvement >= minimum else "stable"
        if metric_regressed:
            status = "regressed"
        print(f"{metric},{old:.6f},{new:.6f},{improvement:.2f},{status}")

    images_accepted = args.skip_images or compare_images(
        baseline,
        candidate,
        args.maximum_changed_pixels,
        args.maximum_channel_delta,
    )
    strict_accepted = not args.strict_resources or compare_strict_resources(baseline, candidate)
    accepted = (accepted_route or args.stability_only) and not regressed and images_accepted and strict_accepted
    print(f"acceptance,{'accepted' if accepted else 'rejected'}")
    raise SystemExit(0 if accepted else 2)


if __name__ == "__main__":
    configure_utf8_stdio()
    main()
