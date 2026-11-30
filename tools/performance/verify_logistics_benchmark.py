#!/usr/bin/env python3
"""Check saved logistics worlds independently of server counters and JFR."""
from __future__ import annotations

import argparse
import csv
import json
from pathlib import Path

from inspect_world_block_entities import read_overworld_entities
from template_contract import template_fingerprint

TOTAL_XP = 2_147_483_647
PIPE_ID = "trading_cells:logistics_pipe"
UPGRADE_ID = "trading_cells:diamond_pipe_upgrade"
SCENARIOS = {f"logistics-{count}-{state}": (count, state == "active")
             for count in (1024, 4096) for state in ("idle", "active")}


def expected_positions(origin: tuple[int, int, int], count: int):
    x, y, z = origin
    edge = {1024: 32, 4096: 64}[count]
    pipes = {(x + dx, y, z + dz) for dx in range(edge) for dz in range(edge)}
    return pipes, (x, y, z - 1), (x + edge - 1, y, z + edge)


def summarize(entities: dict, origin: tuple[int, int, int], count: int, active: bool) -> dict:
    pipes, source, sink = expected_positions(origin, count)
    invalid = [position for position in pipes if entities.get(position, {}).get("id") != PIPE_ID]
    if invalid:
        raise ValueError(f"{len(invalid)} expected logistics pipes missing or incorrect")
    inlet = entities[origin]
    mode = "extract" if active else "none"
    face = inlet.get("LogisticsFacenorth", {})
    upgrade = inlet.get("Upgradenorth0", {})
    if face.get("Mode") != mode or face.get("ExplicitMode") != 1:
        raise ValueError("Source face mode differs from scenario")
    if upgrade.get("id") != UPGRADE_ID or upgrade.get("count") != 1 or face.get("UpgradeTier") != 4:
        raise ValueError("Physical diamond upgrade not installed")
    outlet = entities[(sink[0], sink[1], sink[2] - 1)].get("LogisticsFacesouth", {})
    if outlet.get("Mode") != "insert" or outlet.get("ExplicitMode") != 1:
        raise ValueError("Destination face mode differs from scenario")
    a, b = entities[source], entities[sink]
    if a.get("id") != "trading_cells:experience_storage" or b.get("id") != "trading_cells:arcane_infuser":
        raise ValueError("Endpoint type differs from scenario")
    if b.get("FillExperienceStorage") != 1:
        raise ValueError("Receiver cannot accept arbitrary experience")
    source_xp, sink_xp = a.get("StoredExperience"), b.get("StoredExperience")
    if (type(source_xp) is not int or type(sink_xp) is not int
            or source_xp <= 0 or sink_xp < 0 or source_xp + sink_xp != TOTAL_XP):
        raise ValueError(f"Invalid resource balance or depleted source: {source_xp}, {sink_xp}")
    if not active and sink_xp != 0:
        raise ValueError("Idle fixture already transferred experience")
    return {"pipes": count, "source_xp": source_xp, "sink_xp": sink_xp, "total_xp": TOTAL_XP}


def snapshot(world: Path, origin: tuple[int, int, int], count: int, active: bool) -> dict:
    pipes, source, sink = expected_positions(origin, count)
    return summarize(read_overworld_entities(world, pipes | {source, sink}), origin, count, active)


def verify_transition(before: dict, after: dict, active: bool) -> int:
    received = after["sink_xp"] - before["sink_xp"]
    sent = before["source_xp"] - after["source_xp"]
    if sent != received or (received <= 0 if active else received != 0):
        raise ValueError(f"Unexpected movement: source sent {sent}, sink received {received}, active={active}")
    return received


def verify_results(results: Path, origin: tuple[int, int, int]) -> dict:
    metadata = json.loads((results / "metadata.json").read_text(encoding="utf-8"))
    count, active = SCENARIOS[metadata["scenario"]]
    template = Path(metadata["template_directory"])
    if template_fingerprint(template) != metadata["template_fingerprint"]:
        raise ValueError("Template changed since the campaign")
    with (results / "runs.csv").open(encoding="utf-8", newline="") as stream:
        rows = list(csv.DictReader(stream))
    if [int(row["run"]) for row in rows] != list(range(1, metadata["runs"] + 1)) or not rows:
        raise ValueError("Incomplete or inconsistent run list")
    before = snapshot(template / "world", origin, count, active)
    verified = []
    for row in rows:
        run = int(row["run"])
        after = snapshot(results / f"run-{run}/game/world", origin, count, active)
        moved = verify_transition(before, after, active)
        verified.append({"run": run, "after": after, "transferred_xp": moved})
    return {"scenario": metadata["scenario"], "template_fingerprint": metadata["template_fingerprint"],
            "origin": list(origin), "before": before, "runs": verified,
            "scope": "Whole server run, including startup, warmup, measurement and stop"}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("results", type=Path)
    parser.add_argument("--origin", nargs=3, type=int, required=True)
    args = parser.parse_args()
    report = verify_results(args.results, tuple(args.origin))
    path = args.results / "saved-matrix-verification.json"
    with path.open("x", encoding="utf-8") as stream:
        json.dump(report, stream, indent=2)
        stream.write("\n")
    print(json.dumps(report, indent=2))


if __name__ == "__main__":
    main()
