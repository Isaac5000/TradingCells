#!/usr/bin/env python3
"""Compare two Trading Cells benchmark result sets using the acceptance gates."""

from __future__ import annotations

import argparse
import csv
import json
import math
from pathlib import Path
import statistics

from platform_tools import configure_utf8_stdio


LOWER_IS_BETTER = (
    "mean_mspt",
    "p95_mspt",
    "jvm_cpu_percent",
    "allocation_bytes_per_second",
    "packets_sent",
    "packet_bytes_sent",
    "chunks_written",
)
PRIMARY_METRICS = ("mean_mspt", "p95_mspt")
METADATA_KEYS = (
    "minecraft_version",
    "neo_version",
    "scenario",
    "runs",
    "warmup_seconds",
    "measure_seconds",
    "template_fingerprint",
    "setup_commands",
    "java_home",
    "operating_system",
    "processor",
)


def result_directory(path: Path) -> Path:
    return path if path.is_dir() else path.parent


def validate_metadata(baseline: Path, candidate: Path, *, minimum_runs: int = 3) -> int:
    before = json.loads(
        (result_directory(baseline) / "metadata.json").read_text(encoding="utf-8")
    )
    after = json.loads(
        (result_directory(candidate) / "metadata.json").read_text(encoding="utf-8")
    )
    for label, metadata in (("baseline", before), ("candidate", after)):
        missing = [key for key in METADATA_KEYS if key not in metadata]
        if missing:
            raise ValueError(f"Incomplete {label} metadata: {', '.join(missing)}")
        if type(metadata["runs"]) is not int or metadata["runs"] < minimum_runs:
            raise ValueError(f"{label} requires at least {minimum_runs} runs")
        if not metadata["template_fingerprint"] or not metadata["processor"] or not metadata["operating_system"]:
            raise ValueError(f"Incomplete {label} environment or template identity")
    differences = [key for key in METADATA_KEYS if before[key] != after[key]]
    if differences:
        details = ", ".join(
            f"{key}={before.get(key)!r}/{after.get(key)!r}" for key in differences
        )
        raise ValueError(f"Benchmark metadata differs: {details}")
    return before["runs"]


def read_medians(path: Path, expected_runs: int) -> dict[str, float]:
    runs_file = path / "runs.csv" if path.is_dir() else path
    with runs_file.open(encoding="utf-8", newline="") as handle:
        rows = list(csv.DictReader(handle))
    if not rows or [int(row["run"]) for row in rows] != list(range(1, expected_runs + 1)):
        raise ValueError(f"Incomplete or inconsistent measurements in {runs_file}")
    metrics = {}
    for metric in LOWER_IS_BETTER:
        if metric not in rows[0]:
            if metric in PRIMARY_METRICS:
                raise ValueError(f"Missing primary metric {metric} in {runs_file}")
            continue
        values = [float(row[metric]) for row in rows]
        if any(not math.isfinite(value) or value < 0
               or (metric in PRIMARY_METRICS and value == 0) for value in values):
            raise ValueError(f"Invalid metric {metric} in {runs_file}")
        metrics[metric] = statistics.median(values)
    return metrics


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("baseline", type=Path)
    parser.add_argument("candidate", type=Path)
    parser.add_argument(
        "--risk",
        choices=("local", "structural"),
        default="structural",
        help="Local changes require 3%%; shared/structural changes require 10%%.",
    )
    parser.add_argument("--minimum-improvement", type=float)
    parser.add_argument("--maximum-regression", type=float, default=1.0)
    parser.add_argument(
        "--no-allocation-regression", action="store_true",
        help="Require allocation evidence and reject any increase in median allocation rate.",
    )
    args = parser.parse_args()
    minimum_improvement = (
        args.minimum_improvement
        if args.minimum_improvement is not None
        else (3.0 if args.risk == "local" else 10.0)
    )

    expected_runs = validate_metadata(args.baseline, args.candidate,
                                      minimum_runs=5 if args.risk == "local" else 3)
    baseline = read_medians(args.baseline, expected_runs)
    candidate = read_medians(args.candidate, expected_runs)
    if baseline.keys() != candidate.keys():
        raise ValueError("Benchmark metric sets differ")
    allocation_metric = "allocation_bytes_per_second"
    if args.no_allocation_regression and allocation_metric not in baseline:
        raise ValueError(f"Missing required metric {allocation_metric}")
    print("metric,baseline,candidate,improvement_percent,status")
    accepted_route = False
    regressed = False
    for metric in sorted(baseline.keys() & candidate.keys()):
        before = baseline[metric]
        after = candidate[metric]
        if before == 0.0:
            improvement = 0.0 if after == 0.0 else float("-inf")
        else:
            improvement = 100.0 * (before - after) / before
        accepted_route |= metric in PRIMARY_METRICS and improvement >= minimum_improvement
        if metric == "jvm_cpu_percent":
            metric_regressed = after - before > args.maximum_regression
        else:
            metric_regressed = improvement < -args.maximum_regression
        if args.no_allocation_regression and metric == allocation_metric:
            metric_regressed = after > before
            regressed |= metric_regressed
        regressed |= metric in PRIMARY_METRICS and metric_regressed
        status = "improved" if improvement >= minimum_improvement else "stable"
        if metric_regressed:
            status = "regressed"
        print(f"{metric},{before:.6f},{after:.6f},{improvement:.2f},{status}")

    accepted = accepted_route and not regressed
    print(f"acceptance,{'accepted' if accepted else 'rejected'}")
    raise SystemExit(0 if accepted else 2)


if __name__ == "__main__":
    configure_utf8_stdio()
    main()
