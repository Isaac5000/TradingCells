#!/usr/bin/env python3
"""An isolated 9x9x5 machine grid, with independent per-layer resource oracles."""
from __future__ import annotations

import argparse
import csv
from dataclasses import dataclass
import json
from pathlib import Path

import generator_matrix as generators
import quarry_matrix as quarries
import mobfarm_matrix as farms
from mobfarm_targets import mixed_targets, module_snbt, profile_contract
from inspect_world_block_entities import read_overworld_entities
from platform_tools import configure_utf8_stdio
from run_server_benchmark import free_tcp_port, prepare_template, read_gradle_properties
from template_contract import scenario_definition, template_fingerprint, write_manifest

SCENARIO = "machine-grid-405"
EDGE = 9
ORIGIN = (64, 80, 64)
EVIDENCE = "mixed-machine-grid-verification.json"


@dataclass(frozen=True)
class Layer:
    name: str
    module: object
    state: str
    mixed: bool = False

    def targets(self, origin):
        return (mixed_targets(origin, EDGE),) if self.mixed else ()


LAYERS = (
    Layer("generator_active", generators, "active"),
    Layer("quarry_active", quarries, "active"),
    Layer("zombie_active", farms, "active"),
    Layer("mixed_xp_only", farms, "xp_only", True),
    Layer("generator_blocked", generators, "blocked"),
)
COUNT = EDGE * EDGE * len(LAYERS)


def layers(origin):
    x, y, z = origin
    return [(layer, (x, y+i, z)) for i, layer in enumerate(LAYERS)]


def commands(origin):
    x, y, z = origin
    result = [
        f"forceload add {x} {z} {x+EDGE-1} {z+EDGE-1}",
        "gamerule minecraft:advance_time false",
        "gamerule minecraft:advance_weather false",
        "gamerule minecraft:spawn_mobs false",
        "tick freeze",
    ]
    for layer, pos in layers(origin):
        px, py, pz = pos
        # Reuse the admitted fixture seed, not its 16x16 cloning commands.
        for command in layer.module.commands(pos, layer.state):
            if command.startswith("clone "):
                break
            if command.startswith(("setblock ", "data merge block ")):
                result.append(command)
        # Clone a row, then rows, in non-overlapping powers of two.
        for offset in (1, 2, 4, 8):
            width = min(offset, EDGE-offset)
            result.append(f"clone {px} {py} {pz} {px+width-1} {py} {pz} {px+offset} {py} {pz} replace normal")
        for offset in (1, 2, 4, 8):
            depth = min(offset, EDGE-offset)
            result.append(f"clone {px} {py} {pz} {px+EDGE-1} {py} {pz+depth-1} {px} {py} {pz+offset} replace normal")
        if layer.mixed:
            for (a,b,c), target in mixed_targets(pos, EDGE).items():
                result.append(f"data merge block {a} {b} {c} {{Slot2:{module_snbt(target)}}}")
    result.append("tick unfreeze")
    return result


def positions(origin):
    return set().union(*(layer.module.positions(pos, edge=EDGE) for layer,pos in layers(origin)))


def summarize(entities, origin):
    if entities.keys() != positions(origin):
        raise ValueError("Incorrect mixed grid positions")
    return {
        layer.name: layer.module.summarize(
            {p: entities[p] for p in layer.module.positions(pos, edge=EDGE)},
            pos, layer.state, *layer.targets(pos), edge=EDGE)
        for layer,pos in layers(origin)
    }


def snapshot(world, origin):
    return summarize(read_overworld_entities(world, positions(origin)), origin)


def totals(values):
    return {layer.name: layer.module.totals(values[layer.name]) for layer in LAYERS}


def verify_transition(before, after, origin):
    if before.keys() != after.keys() or before.keys() != {layer.name for layer in LAYERS}:
        raise ValueError("Missing or unexpected mixed grid layer")
    report = {}
    for layer, pos in layers(origin):
        expected = layer.module.positions(pos, edge=EDGE)
        if before[layer.name].keys() != expected or after[layer.name].keys() != expected:
            raise ValueError("Layer positions changed")
        report[layer.name] = layer.module.verify_transition(
            before[layer.name], after[layer.name], layer.state, *layer.targets(pos), edge=EDGE)
    return report


def prepare(template, origin):
    root = Path(__file__).resolve().parents[2]
    template = template.resolve()
    template.mkdir(parents=True, exist_ok=False)
    prepare_template(root, template, commands(origin), template, free_tcp_port())
    before = snapshot(template / "world", origin)
    evidence = {"scenario": SCENARIO, "origin": list(origin), "machines": COUNT,
                "profiles": profile_contract(), "layers": totals(before)}
    (template / EVIDENCE).write_text(json.dumps(evidence, indent=2) + "\n", encoding="utf-8")
    props = read_gradle_properties(root)
    definition = scenario_definition(Path(__file__).resolve().parent, "server", SCENARIO)
    write_manifest(template, "server", SCENARIO, definition, props["minecraft_version"], props["neo_version"],
                   notes="405 configured machines; 5 layers of 81; active/blocked generators, quarries, zombie farms, mixed XP-only farms.")
    print(json.dumps(evidence, indent=2))
    print("Template fingerprint:", template_fingerprint(template))


def verify_results(results):
    metadata = json.loads((results / "metadata.json").read_text(encoding="utf-8"))
    template = Path(metadata["template_directory"])
    if metadata["scenario"] != SCENARIO or template_fingerprint(template) != metadata["template_fingerprint"]:
        raise ValueError("Incorrect scenario or changed template")
    evidence = json.loads((template / EVIDENCE).read_text(encoding="utf-8"))
    if evidence["scenario"] != SCENARIO or evidence["machines"] != COUNT or evidence["profiles"] != profile_contract():
        raise ValueError("Incorrect grid admission contract")
    origin = tuple(evidence["origin"])
    before = snapshot(template / "world", origin)
    if totals(before) != evidence["layers"]:
        raise ValueError("Grid initial totals differ from admission")
    with (results / "runs.csv").open(encoding="utf-8", newline="") as stream:
        rows = list(csv.DictReader(stream))
    if not rows or [int(row["run"]) for row in rows] != list(range(1, metadata["runs"]+1)):
        raise ValueError("Incomplete grid series")
    runs = [{"run": i, "layers": verify_transition(before, snapshot(results / f"run-{i}/game/world", origin), origin)}
            for i in range(1, len(rows)+1)]
    report = {"scenario": SCENARIO, "template_fingerprint": metadata["template_fingerprint"],
              "before": evidence, "runs": runs,
              "scope": "Five configured layers; whole-server-run resource deltas, not JFR-window deltas; no global scan for extras."}
    with (results / "saved-mixed-machine-grid-verification.json").open("x", encoding="utf-8") as stream:
        json.dump(report, stream, indent=2)
    print(json.dumps(report, indent=2))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    sub = parser.add_subparsers(dest="command", required=True)
    create = sub.add_parser("prepare")
    create.add_argument("template", type=Path)
    verify = sub.add_parser("verify")
    verify.add_argument("results", type=Path)
    args = parser.parse_args()
    if args.command == "prepare":
        prepare(args.template, ORIGIN)
    else:
        verify_results(args.results)


if __name__ == "__main__":
    configure_utf8_stdio()
    main()
