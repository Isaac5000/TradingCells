#!/usr/bin/env python3
"""Prepare and verify a homogeneous 256-quarry active/blocked workload."""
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

ORIGIN = (64, 80, 64)
EDGE = 16
COUNT = EDGE * EDGE
FAMILY = "trading_cells:quarry"
WORKER = "trading_cells:unbreakable_villager_capturer"
TOOL = "minecraft:netherite_pickaxe"
SPEED = "trading_cells:speed_netherite_upgrade"
STATES = ("active", "blocked")
OUTPUTS = range(3, 30)
DURATION = 20


def positions(origin: tuple[int, int, int], *, edge: int = EDGE) -> set[tuple[int, int, int]]:
    x, y, z = origin
    if edge < 1:
        raise ValueError("Matrix edge must be positive")
    return {(x + dx, y, z + dz) for dx in range(edge) for dz in range(edge)}


def commands(origin: tuple[int, int, int], state: str) -> list[str]:
    if state not in STATES:
        raise ValueError(f"Unknown quarry state: {state}")
    x, y, z = origin
    fields = [
        "QuarryDataVersion:1", "Enabled:1b", "MaterialWhitelist:0b",
        "DeepMining:0b", "CycleTicks:0", f"CycleDurationTicks:{DURATION}",
        f'Slot0:{{id:"{WORKER}",count:1,components:{{"minecraft:custom_data":'
        '{Age:0,VillagerData:{type:"minecraft:plains",profession:"minecraft:none",level:1}}}}',
        f'Slot1:{{id:"{TOOL}",count:1}}',
        f'Slot30:{{id:"{SPEED}",count:1}}',
    ]
    result = [
        f"forceload add {x} {z} {x + EDGE - 1} {z + EDGE - 1}",
        "gamerule minecraft:advance_time false",
        "gamerule minecraft:advance_weather false",
        "gamerule minecraft:spawn_mobs false",
        "tick freeze", f"setblock {x} {y} {z} {FAMILY}",
        f"data merge block {x} {y} {z} " + "{" + ",".join(fields) + "}",
    ]
    if state == "blocked":
        # Vanilla RCON has a bounded packet size. Fill the source in small batches before cloning.
        for start in range(3, 30, 9):
            batch = [f'Slot{i}:{{id:"minecraft:cobblestone",count:64}}' for i in range(start, start + 9)]
            result.append(f"data merge block {x} {y} {z} " + "{" + ",".join(batch) + "}")
    for width in (1, 2, 4, 8):
        result.append(f"clone {x} {y} {z} {x + width - 1} {y} {z} {x + width} {y} {z} replace normal")
    for depth in (1, 2, 4, 8):
        result.append(f"clone {x} {y} {z} {x + EDGE - 1} {y} {z + depth - 1} {x} {y} {z + depth} replace normal")
    result.append("tick unfreeze")
    return result


@dataclass(frozen=True)
class QuarryState:
    damage: int
    progress: int
    items: int
    occupied: int
    output_stacks: tuple[str, ...]
    pending: tuple[str, ...]
    pending_material: str
    pending_preview: str


def canonical(value) -> str:
    return json.dumps(value, sort_keys=True, separators=(",", ":"))


def summarize(entities: dict, origin: tuple[int, int, int], state: str, *, edge: int = EDGE) -> dict:
    if state not in STATES or entities.keys() != positions(origin, edge=edge):
        raise ValueError("Invalid quarry state or matrix positions")
    result = {}
    for pos, entity in entities.items():
        if entity.get("id") != FAMILY or entity.get("Enabled") != 1 or entity.get("MaterialWhitelist") != 0:
            raise ValueError(f"Invalid quarry configuration at {pos}")
        worker = entity.get("Slot0", {})
        data = worker.get("components", {}).get("minecraft:custom_data", {})
        tool = entity.get("Slot1", {})
        speed = entity.get("Slot30", {})
        if (worker.get("id") != WORKER or worker.get("count") != 1
                or data.get("Age") != 0 or data.get("VillagerData", {}).get("profession") != "minecraft:none"
                or tool.get("id") != TOOL or tool.get("count") != 1
                or speed.get("id") != SPEED or speed.get("count") != 1
                or "Slot2" in entity or "Slot31" in entity or entity.get("DeepMining") != 0):
            raise ValueError(f"Invalid quarry worker, tool or upgrades at {pos}")
        components = tool.get("components", {})
        if components.keys() - {"minecraft:damage"}:
            raise ValueError(f"Unexpected tool components at {pos}")
        damage = components.get("minecraft:damage", 0)
        progress = entity.get("CycleTicks")
        if (entity.get("CycleDurationTicks") != DURATION or type(progress) is not int
                or not 0 <= progress < DURATION or type(damage) is not int or not 0 <= damage < 2031):
            raise ValueError(f"Invalid quarry cycle or tool wear at {pos}")
        output = [entity.get(f"Slot{i}", {}) for i in OUTPUTS]
        occupied = sum(bool(stack) for stack in output)
        counts = [stack.get("count", 0) for stack in output]
        if any(type(count) is not int or not 0 <= count <= 64 or (stack and (not stack.get("id") or count == 0))
               for stack, count in zip(output, counts)):
            raise ValueError(f"Invalid output count at {pos}")
        pending_count = entity.get("PendingResultCount", 0)
        if type(pending_count) is not int or not 0 <= pending_count <= len(OUTPUTS):
            raise ValueError(f"Invalid pending result count at {pos}")
        pending_stacks = [entity.get(f"PendingResult{i}", {}) for i in range(pending_count)]
        if any(not stack.get("id") or type(stack.get("count")) is not int or stack["count"] <= 0
               for stack in pending_stacks):
            raise ValueError(f"Invalid pending result at {pos}")
        pending = tuple(canonical(stack) for stack in pending_stacks)
        current = QuarryState(damage, progress, sum(counts), occupied,
                              tuple(canonical(stack) for stack in output), pending,
                              entity.get("PendingMaterial", ""), canonical(entity.get("PendingPreview", {})))
        if state == "active":
            if damage <= 0 or current.items < damage or occupied >= len(OUTPUTS):
                raise ValueError(f"Quarry has no real production or is full at {pos}")
        elif (damage != 0 or progress != 0 or any(stack != {"id": "minecraft:cobblestone", "count": 64}
                                                for stack in output) or not pending_count or not current.pending_material):
            raise ValueError(f"Blocked quarry not preserving state at {pos}")
        result[pos] = current
    return result


def snapshot(world: Path, origin: tuple[int, int, int], state: str) -> dict:
    return summarize(read_overworld_entities(world, positions(origin)), origin, state)


def verify_transition(before: dict, after: dict, state: str, *, edge: int = EDGE) -> dict:
    if state not in STATES or before.keys() != after.keys() or edge < 1 or len(before) != edge * edge:
        raise ValueError("Quarry matrix changed")
    cycles, items = [], []
    for pos, a in before.items():
        b = after[pos]
        dc, di = b.damage - a.damage, b.items - a.items
        if state == "blocked":
            if a != b:
                raise ValueError(f"Blocked quarry changed at {pos}")
        else:
            if dc <= 0 or di < dc:
                raise ValueError(f"Quarry did not produce enough output for its wear at {pos}")
            for old, new in zip(a.output_stacks, b.output_stacks):
                previous, current = json.loads(old), json.loads(new)
                if previous:
                    old_count, new_count = previous.pop("count"), current.pop("count", 0)
                    if previous != current or new_count < old_count:
                        raise ValueError(f"Existing quarry output was lost or replaced at {pos}")
        cycles.append(dc)
        items.append(di)
    return {"machines": edge * edge, "completed_cycles": sum(cycles), "items_generated": sum(items),
            "min_cycles": min(cycles), "max_cycles": max(cycles)}


def totals(values: dict) -> dict:
    return {"machines": len(values), "items": sum(v.items for v in values.values()),
            "tool_wear": sum(v.damage for v in values.values())}


def prepare(template: Path, origin: tuple[int, int, int], state: str) -> None:
    root = Path(__file__).resolve().parents[2]
    template = template.resolve()
    template.mkdir(parents=True, exist_ok=False)
    prepare_template(root, template, commands(origin, state), template, free_tcp_port())
    initial = snapshot(template / "world", origin, state)
    evidence = {"family": FAMILY, "origin": list(origin), "state": state, **totals(initial)}
    (template / "quarry-workload-verification.json").write_text(json.dumps(evidence, indent=2) + "\n", encoding="utf-8")
    scenario = f"{state}-machines"
    definition = scenario_definition(Path(__file__).resolve().parent, "server", scenario)
    properties = read_gradle_properties(root)
    write_manifest(template, "server", scenario, definition, properties["minecraft_version"], properties["neo_version"],
                   notes=f"256 homogeneous quarries ({state}); randomized vanilla loot, full item slots when blocked.")
    print(json.dumps(evidence, indent=2))
    print(f"Template fingerprint: {template_fingerprint(template)}")


def verify_results(results: Path) -> dict:
    metadata = json.loads((results / "metadata.json").read_text(encoding="utf-8"))
    template = Path(metadata["template_directory"])
    if template_fingerprint(template) != metadata["template_fingerprint"]:
        raise ValueError("Template changed since measurement")
    evidence = json.loads((template / "quarry-workload-verification.json").read_text(encoding="utf-8"))
    state = evidence["state"]
    if state not in STATES or evidence["family"] != FAMILY or metadata["scenario"] != f"{state}-machines":
        raise ValueError("Not an admitted quarry matrix")
    origin = tuple(evidence["origin"])
    before = snapshot(template / "world", origin, state)
    if totals(before) != {key: evidence[key] for key in totals(before)}:
        raise ValueError("Initial state differs from admission")
    with (results / "runs.csv").open(encoding="utf-8", newline="") as stream:
        rows = list(csv.DictReader(stream))
    if [int(row["run"]) for row in rows] != list(range(1, metadata["runs"] + 1)) or not rows:
        raise ValueError("Incomplete quarry measurements")
    runs = [{"run": int(row["run"]), **verify_transition(before, snapshot(
        results / f'run-{row["run"]}/game/world', origin, state), state)} for row in rows]
    report = {"scenario": metadata["scenario"], "family": FAMILY, "before": totals(before),
              "template_fingerprint": metadata["template_fingerprint"], "runs": runs,
              "scope": "Whole server run; randomized output, not an exact loot-sequence oracle"}
    with (results / "saved-quarry-verification.json").open("x", encoding="utf-8") as stream:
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
