#!/usr/bin/env python3
"""Verify the exact empty 1024-machine workload and its saved outcomes."""
from __future__ import annotations

import argparse
from collections import Counter
import csv
import hashlib
import json
from pathlib import Path

from inspect_world_block_entities import read_overworld_entities
from platform_tools import configure_utf8_stdio
from template_contract import template_fingerprint

# Independent contract for idle-machines.txt; four columns, two rows.
FAMILIES = (("farmer", "piglin_farmer", "quarry", "autotrader"),
            ("converter", "iron_farm", "villager_breeder", "piglin_breeder"))
COUNT = 1024


def expected_state():
    result = {}
    for z in range(16):
        for x in range(64):
            family = FAMILIES[z // 8][x // 16]
            state = {"id": "trading_cells:" + family, "x": x, "y": 80, "z": z,
                     "keepPacked": 0, "components": {}}
            if family == "iron_farm":
                state["FlowersEnabled"] = 1
            elif family == "quarry":
                state.update(CycleTicks=0, MaterialWhitelist=0, QuarryDataVersion=1,
                             Enabled=1, DeepMining=0, CycleDurationTicks=2400,
                             ListedMaterialCount=0)
            result[(x, 80, z)] = state
    return result


def verify_state(entities):
    expected = expected_state()
    if entities.keys() != expected.keys():
        raise ValueError("Idle machine positions differ from the contract")
    for pos, state in expected.items():
        if entities[pos] != state:
            raise ValueError(f"Idle machine state mismatch at {pos}: {entities[pos]!r}")
    digest = hashlib.sha256(json.dumps([entities[pos] for pos in sorted(entities)],
                                      sort_keys=True, separators=(",", ":")).encode()).hexdigest()
    return {"machines": COUNT, "families": dict(Counter(e["id"] for e in entities.values())),
            "state_sha256": digest}


def snapshot(world):
    return verify_state(read_overworld_entities(world, set(expected_state())))


def verify_results(results):
    metadata = json.loads((results / "metadata.json").read_text(encoding="utf-8"))
    if metadata["scenario"] != "idle-machines":
        raise ValueError("Not the idle machine scenario")
    template = Path(metadata["template_directory"])
    if template_fingerprint(template) != metadata["template_fingerprint"]:
        raise ValueError("Idle template fingerprint changed")
    before = snapshot(template / "world")
    with (results / "runs.csv").open(encoding="utf-8", newline="") as stream:
        rows = list(csv.DictReader(stream))
    if not rows or [int(row["run"]) for row in rows] != list(range(1, metadata["runs"] + 1)):
        raise ValueError("Incomplete idle-machine measurement series")
    runs = []
    for row in rows:
        i = int(row["run"])
        after = snapshot(results / f"run-{i}/game/world")
        if after != before:
            raise ValueError(f"Idle machine state changed in run {i}")
        runs.append({"run": i, **after})
    report = {"scenario": "idle-machines", "template_fingerprint": metadata["template_fingerprint"],
              "before": before, "runs": runs,
              "scope": "Exact persisted block entities at the 1024 expected positions; not a global scan for extras."}
    with (results / "saved-idle-machine-verification.json").open("x", encoding="utf-8") as stream:
        json.dump(report, stream, indent=2)
    return report


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("results", type=Path)
    args = parser.parse_args()
    print(json.dumps(verify_results(args.results), indent=2))


if __name__ == "__main__":
    configure_utf8_stdio()
    main()
