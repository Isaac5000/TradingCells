#!/usr/bin/env python3
"""Prepare and verify an isolated 256-fuel-generator active/blocked benchmark."""
from __future__ import annotations

import argparse
import csv
from dataclasses import dataclass
import json
from pathlib import Path

from inspect_world_block_entities import read_overworld_entities
from platform_tools import configure_utf8_stdio
from run_server_benchmark import free_tcp_port, prepare_template, read_gradle_properties
from template_contract import scenario_definition, template_fingerprint, write_manifest

EDGE = 16
COUNT = EDGE * EDGE
GENERATOR = "trading_cells:fuel_generator"
FUEL = "minecraft:coal_block"
FE_PER_TICK = 4
BURN_TICKS = 16000
FUEL_COUNT = 63
CAPACITY = 32000
ORIGIN = (64, 80, 64)
STATES = ("active", "blocked")


@dataclass(frozen=True)
class GeneratorState:
    energy: int
    remaining: int
    fuel: int

    @property
    def potential(self) -> int:
        return self.energy + FE_PER_TICK * (self.remaining + self.fuel * BURN_TICKS)


def positions(origin: tuple[int, int, int], *, edge: int = EDGE) -> set[tuple[int, int, int]]:
    x, y, z = origin
    if edge < 1:
        raise ValueError("Matrix edge must be positive")
    return {(x + dx, y, z + dz) for dx in range(edge) for dz in range(edge)}


def commands(origin: tuple[int, int, int], state: str) -> list[str]:
    if state not in STATES:
        raise ValueError(f"Unknown generator workload: {state}")
    x, y, z = origin
    stored = CAPACITY if state == "blocked" else 0
    result = [
        f"forceload add {x} {z} {x + EDGE - 1} {z + EDGE - 1}",
        "gamerule minecraft:advance_time false",
        "gamerule minecraft:advance_weather false",
        "gamerule minecraft:spawn_mobs false",
        "tick freeze",
        f"setblock {x} {y} {z} {GENERATOR}",
        f'data merge block {x} {y} {z} {{Fuel:{{id:"{FUEL}",count:{FUEL_COUNT}}},'
        f'StoredFE:{stored},BurnRemaining:{BURN_TICKS},BurnTotal:{BURN_TICKS}}}',
    ]
    # Clone disjoint regions of 1, 2, 4, 8 blocks/rows. All machines start at the same state.
    for width in (1, 2, 4, 8):
        result.append(f"clone {x} {y} {z} {x + width - 1} {y} {z} {x + width} {y} {z} replace normal")
    for depth in (1, 2, 4, 8):
        result.append(f"clone {x} {y} {z} {x + EDGE - 1} {y} {z + depth - 1} {x} {y} {z + depth} replace normal")
    result.append("tick unfreeze")
    return result


def summarize(entities: dict, origin: tuple[int, int, int], state: str, *, edge: int = EDGE) -> dict[tuple[int, int, int], GeneratorState]:
    if state not in STATES:
        raise ValueError(f"Unknown generator workload: {state}")
    expected = positions(origin, edge=edge)
    if entities.keys() != expected:
        raise ValueError("Generator matrix positions differ")
    initial_potential = FE_PER_TICK * ((FUEL_COUNT + 1) * BURN_TICKS)
    if state == "blocked":
        initial_potential += CAPACITY
    result = {}
    for position, entity in entities.items():
        if entity.get("id") != GENERATOR or entity.get("BurnTotal") != BURN_TICKS:
            raise ValueError(f"Invalid generator at {position}")
        fuel = entity.get("Fuel", {})
        if fuel.get("id") != FUEL:
            raise ValueError(f"Incorrect fuel at {position}")
        values = (entity.get("StoredFE"), entity.get("BurnRemaining"), fuel.get("count"))
        if any(type(value) is not int for value in values):
            raise ValueError(f"Malformed generator state at {position}")
        machine = GeneratorState(*values)
        if not (0 <= machine.energy <= CAPACITY and 0 <= machine.remaining <= BURN_TICKS
                and 0 < machine.fuel <= FUEL_COUNT and machine.potential == initial_potential):
            raise ValueError(f"Invalid generator resource balance at {position}: {machine}")
        if state == "active" and not 0 < machine.energy < CAPACITY:
            raise ValueError(f"Active generator not producing or already full at {position}")
        if state == "blocked" and machine != GeneratorState(CAPACITY, BURN_TICKS, FUEL_COUNT):
            raise ValueError(f"Blocked generator consumed fuel or changed energy at {position}")
        result[position] = machine
    return result


def snapshot(world: Path, origin: tuple[int, int, int], state: str) -> dict:
    return summarize(read_overworld_entities(world, positions(origin)), origin, state)


def verify_transition(before: dict, after: dict, state: str, *, edge: int = EDGE) -> dict:
    if state not in STATES:
        raise ValueError(f"Unknown generator workload: {state}")
    if before.keys() != after.keys() or edge < 1 or len(before) != edge * edge:
        raise ValueError("Generator matrix changed")
    deltas = []
    for position, previous in before.items():
        current = after[position]
        delta = current.energy - previous.energy
        if previous.potential != current.potential or (delta <= 0 if state == "active" else current != previous):
            raise ValueError(f"Unexpected generator transition at {position}: {previous} -> {current}")
        deltas.append(delta)
    return {"machines": edge * edge, "total_fe_generated": sum(deltas),
            "min_fe_generated_per_machine": min(deltas), "max_fe_generated_per_machine": max(deltas)}


def totals(values: dict) -> dict:
    return {"machines": len(values), "stored_fe": sum(value.energy for value in values.values()),
            "potential_fe": sum(value.potential for value in values.values())}


def prepare(template: Path, origin: tuple[int, int, int], state: str) -> None:
    root = Path(__file__).resolve().parents[2]
    tools = Path(__file__).resolve().parent
    template = template.resolve()
    template.mkdir(parents=True, exist_ok=False)
    prepare_template(root, template, commands(origin, state), template, free_tcp_port())
    initial = snapshot(template / "world", origin, state)
    evidence = {"family": GENERATOR, "origin": list(origin), "state": state, **totals(initial)}
    (template / "generator-workload-verification.json").write_text(json.dumps(evidence, indent=2) + "\n", encoding="utf-8")
    scenario = f"{state}-machines"
    definition = scenario_definition(tools, "server", scenario)
    properties = read_gradle_properties(root)
    write_manifest(template, "server", scenario, definition, properties["minecraft_version"], properties["neo_version"],
                   notes=f"256 homogeneous fuel generators ({state}) at {origin}; energy buffer, not item-output machines.")
    print(json.dumps(evidence, indent=2))
    print(f"Template fingerprint: {template_fingerprint(template)}")


def verify_results(results: Path) -> dict:
    metadata = json.loads((results / "metadata.json").read_text(encoding="utf-8"))
    template = Path(metadata["template_directory"])
    if template_fingerprint(template) != metadata["template_fingerprint"]:
        raise ValueError("Template changed since measurement")
    evidence = json.loads((template / "generator-workload-verification.json").read_text(encoding="utf-8"))
    state = evidence["state"]
    if state not in STATES or metadata["scenario"] != f"{state}-machines" or evidence["family"] != GENERATOR:
        raise ValueError("Result is not an admitted generator matrix")
    origin = tuple(evidence["origin"])
    before = snapshot(template / "world", origin, state)
    if totals(before) != {key: evidence[key] for key in totals(before)}:
        raise ValueError("Saved generator state differs from admission")
    with (results / "runs.csv").open(encoding="utf-8", newline="") as stream:
        rows = list(csv.DictReader(stream))
    if [int(row["run"]) for row in rows] != list(range(1, metadata["runs"] + 1)) or not rows:
        raise ValueError("Incomplete generator measurement list")
    verified = []
    for row in rows:
        run = int(row["run"])
        after = snapshot(results / f"run-{run}/game/world", origin, state)
        verified.append({"run": run, **verify_transition(before, after, state)})
    report = {"scenario": metadata["scenario"], "family": GENERATOR, "template_fingerprint": metadata["template_fingerprint"],
              "before": totals(before), "runs": verified, "scope": "Whole server run, not JFR measurement window"}
    with (results / "saved-generator-verification.json").open("x", encoding="utf-8") as stream:
        json.dump(report, stream, indent=2)
        stream.write("\n")
    return report


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    sub = parser.add_subparsers(dest="command", required=True)
    create = sub.add_parser("prepare")
    create.add_argument("template", type=Path)
    create.add_argument("--state", choices=STATES, required=True)
    create.add_argument("--origin", nargs=3, type=int, default=ORIGIN)
    verify = sub.add_parser("verify")
    verify.add_argument("results", type=Path)
    args = parser.parse_args()
    if args.command == "prepare":
        prepare(args.template, tuple(args.origin), args.state)
    else:
        print(json.dumps(verify_results(args.results), indent=2))


if __name__ == "__main__":
    configure_utf8_stdio()
    main()
