"""Windows process counters for the development client. No GPU API in the mod."""
from __future__ import annotations

import base64
import json
import math
import os
from pathlib import Path
import statistics
import subprocess

PROVIDER = "wddm-cim-raw-engine-100ns-v2"
UINT64 = 1 << 64
EXTERNAL_GPU_LIMIT = 20.0
MAX_GAP_MS = 2500
MAX_QUERY_MS = 1000


def collect_metrics(directory: Path, frames: int, measured_seconds: float) -> dict[str, str]:
    """Require bracketed coverage; interpolate cumulative counters at exact boundaries.

    GPU busy is the sum of per-engine running time, not GPU wall-clock latency.
    Dedicated/shared bytes are medians of sampled process allocations.
    """
    pid, start, end = map(int, (directory / "telemetry-window.txt").read_text().strip().split(","))
    rows = [json.loads(line) for line in
            (directory / "process-telemetry.jsonl").read_text(encoding="utf8").splitlines()]
    if frames <= 0 or end <= start or abs((end-start)/1000-measured_seconds) > .15:
        raise ValueError("Invalid client measurement window")
    if not rows or any(r["pid"] != pid or r["identity"] != rows[0]["identity"] for r in rows):
        raise ValueError("Missing or mismatched process identity")
    times = [(r["before_ms"]+r["after_ms"])/2 for r in rows]
    left = max((i for i,t in enumerate(times) if t <= start), default=-1)
    right = next((i for i,t in enumerate(times) if t >= end), -1)
    if left < 0 or right <= left:
        raise ValueError("GPU telemetry does not bracket the measurement")
    rows, times = rows[left:right+1], times[left:right+1]
    if len(rows) < 3 or any(not 0 < b-a <= MAX_GAP_MS for a,b in zip(times,times[1:])):
        raise ValueError("Incomplete GPU telemetry coverage")
    engines, adapters = set(rows[0]["engines"]), rows[0]["adapters"]
    logical_cpus = rows[0]["logical_cpus"]
    if not engines or not adapters or type(logical_cpus) is not int or logical_cpus <= 0:
        raise ValueError("No GPU engine or memory counters for measured process")
    for row in rows:
        if (not 0 <= row["after_ms"]-row["before_ms"] <= MAX_QUERY_MS
                or set(row["engines"]) != engines or row["adapters"] != adapters
                or row["logical_cpus"] != logical_cpus
                or not 0 <= row["external_gpu_peak_percent"] <= 1000
                or any(type(v) is not int or not 0 <= v < UINT64 for v in row["engines"].values())
                or row["rss_bytes"] <= 0 or row["dedicated_bytes"] <= 0
                or row["shared_bytes"] < 0 or not math.isfinite(row["cpu_seconds"])):
            raise ValueError("Invalid or changing GPU counter identity")
    busy = [0]
    for a,b in zip(rows,rows[1:]):
        elapsed = b["gpu_timestamp"] - a["gpu_timestamp"]
        # GPU raw counters and provider timestamps use 100 ns units.
        if elapsed <= 0 or elapsed > MAX_GAP_MS * 10000 or b["cpu_seconds"] < a["cpu_seconds"]:
            raise ValueError("Cumulative counter reset or stale GPU sample")
        delta = [(b["engines"][key]-a["engines"][key]) % UINT64 for key in engines]
        if any(value > elapsed * 1.25 for value in delta):
            raise ValueError("GPU engine counter reset or implausible rate")
        busy.append(busy[-1] + sum(delta))
    def interpolate(time, values):
        for i in range(1,len(times)):
            if times[i] >= time:
                return values[i-1]+(values[i]-values[i-1])*(time-times[i-1])/(times[i]-times[i-1])
        raise ValueError("Uncovered boundary")
    cpu = [r["cpu_seconds"] for r in rows]
    busy_ms = (interpolate(end,busy)-interpolate(start,busy))/10000
    cpu_seconds = interpolate(end,cpu)-interpolate(start,cpu)
    inside = [row for t,row in zip(times,rows) if start <= t <= end]
    if len(inside) < 2 or busy_ms <= 0 or cpu_seconds <= 0:
        raise ValueError("Insufficient nonzero in-window process telemetry")
    return {
        "gpu_busy_ms_per_frame": f"{busy_ms/frames:.9f}",
        "gpu_dedicated_bytes": str(int(statistics.median(r["dedicated_bytes"] for r in inside))),
        "gpu_shared_bytes": str(int(statistics.median(r["shared_bytes"] for r in inside))),
        "resident_bytes": str(int(statistics.median(r["rss_bytes"] for r in inside))),
        "jvm_cpu_percent": f"{100*cpu_seconds/measured_seconds/logical_cpus:.9f}",
        "telemetry_samples": str(len(inside)),
        "external_gpu_peak_percent": str(max(r["external_gpu_peak_percent"] for r in inside)),
    }


# WDDM is a platform-specific optional provider behind a portable Python CLI.
# Non-Windows runs without --process-telemetry are unaffected.
WINDOWS_SAMPLER = r"""$ResultDirectory = $env:TRADING_CELLS_TELEMETRY_DIRECTORY
$ErrorActionPreference = 'Stop'
$startFile = Join-Path $ResultDirectory 'telemetry-ready.txt'
$windowFile = Join-Path $ResultDirectory 'telemetry-window.txt'
$sampleFile = Join-Path $ResultDirectory 'process-telemetry.jsonl'
$deadline = [DateTimeOffset]::UtcNow.AddMinutes(8)
while (!(Test-Path $startFile)) {
    if ([DateTimeOffset]::UtcNow -gt $deadline) { throw 'Client did not announce PID' }
    Start-Sleep -Milliseconds 250
}
$target = [int](Get-Content $startFile -Raw).Trim()
$identity = (Get-Process -Id $target).StartTime.ToUniversalTime().Ticks
$prefix = "pid_${target}_"
$filter = "Name LIKE '$prefix%'"
$utf8 = New-Object System.Text.UTF8Encoding($false)
while ($true) {
    $before = [DateTimeOffset]::UtcNow.ToUnixTimeMilliseconds()
    $process = Get-Process -Id $target
    if ($process.StartTime.ToUniversalTime().Ticks -ne $identity) { throw 'PID reused' }
    $engines = @(Get-CimInstance Win32_PerfRawData_GPUPerformanceCounters_GPUEngine -Filter $filter |
        Where-Object { $_.Name.StartsWith($prefix) })
    $memory = @(Get-CimInstance Win32_PerfRawData_GPUPerformanceCounters_GPUProcessMemory -Filter $filter |
        Where-Object { $_.Name.StartsWith($prefix) })
    $otherEngines = @(Get-CimInstance Win32_PerfFormattedData_GPUPerformanceCounters_GPUEngine |
        Where-Object { !$_.Name.StartsWith($prefix) })
    $otherByEngine = @{}
    foreach ($engine in $otherEngines) {
        $key = $engine.Name -replace '^pid_\d+_', ''
        $otherByEngine[$key] = [double]$otherByEngine[$key] + [double]$engine.UtilizationPercentage
    }
    $externalPeak = 0.0
    foreach ($load in $otherByEngine.Values) { $externalPeak = [Math]::Max($externalPeak, $load) }
    $after = [DateTimeOffset]::UtcNow.ToUnixTimeMilliseconds()
    $values = @{}
    foreach ($engine in $engines) {
        if ($engine.Frequency_Sys100NS -ne 10000000) { throw 'Unexpected GPU counter frequency' }
        $values[$engine.Name] = [uint64]$engine.RunningTime
    }
    $dedicated = 0L
    $shared = 0L
    foreach ($adapter in $memory) {
        $dedicated += [long]$adapter.DedicatedUsage
        $shared += [long]$adapter.SharedUsage
    }
    $row = [ordered]@{pid=$target; identity=[string]$identity;
        before_ms=$before; after_ms=$after;
        gpu_timestamp=[long]($engines | Select-Object -First 1).Timestamp_Sys100NS;
        logical_cpus=[Environment]::ProcessorCount; external_gpu_peak_percent=$externalPeak;
        rss_bytes=[long]$process.WorkingSet64; cpu_seconds=$process.TotalProcessorTime.TotalSeconds;
        engines=$values; adapters=@($memory | ForEach-Object {$_.Name} | Sort-Object);
        dedicated_bytes=$dedicated; shared_bytes=$shared}
    [IO.File]::AppendAllText($sampleFile, (($row | ConvertTo-Json -Compress -Depth 4) + "`n"), $utf8)
    if (Test-Path $windowFile) {
        $window = (Get-Content $windowFile -Raw).Trim().Split(',')
        if ($window.Length -ne 3 -or [int]$window[0] -ne $target) { throw 'Invalid measurement marker' }
        if (($before + $after) / 2 -ge [long]$window[2]) { break }
        # Obtain the right bracket immediately; the JVM exits shortly after capture.
        continue
    }
    if ([DateTimeOffset]::UtcNow -gt $deadline) { throw 'Measurement window did not close' }
    Start-Sleep -Milliseconds 500
}
"""


def start_sampler(directory: Path, log):
    if os.name != "nt":
        raise RuntimeError("Per-process WDDM telemetry requires Windows")
    environment = os.environ.copy()
    environment["TRADING_CELLS_TELEMETRY_DIRECTORY"] = str(directory)
    encoded = base64.b64encode(WINDOWS_SAMPLER.encode("utf-16-le")).decode("ascii")
    return subprocess.Popen(["powershell.exe", "-NoProfile", "-NonInteractive",
                             "-EncodedCommand", encoded], env=environment,
                            stdout=log, stderr=subprocess.STDOUT)
