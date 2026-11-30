#!/usr/bin/env python3
"""Create and verify real homogeneous or mixed 256-machine farm workloads."""
from __future__ import annotations

import argparse
import csv
from collections import Counter
from dataclasses import dataclass
import json
from pathlib import Path

from inspect_world_block_entities import read_overworld_entities
from mobfarm_targets import ZOMBIE, mixed_targets, module_snbt, profile_contract
from platform_tools import configure_utf8_stdio
from run_server_benchmark import free_tcp_port, prepare_template, read_gradle_properties
from template_contract import scenario_definition, template_fingerprint, write_manifest

ORIGIN = (64, 80, 64)
EDGE = 16
COUNT = EDGE * EDGE
FAMILY = "trading_cells:mob_farm"
WORKER = "trading_cells:unbreakable_villager_capturer"
TOOL = "minecraft:netherite_sword"
MODULE = "trading_cells:entity_module"
SPEED = "trading_cells:speed_netherite_upgrade"
TARGET = "minecraft:zombie"
STATES = ("active", "paused", "partial_output", "full_output", "xp_only")
OUTPUTS = range(5, 32)
DURATION = 26  # ceil(1200 / 32 / 1.48), plain netherite sword, no capacity upgrade.
FILL = {"id": "minecraft:cobblestone", "count": 64}
PENDING = {"id": "minecraft:rotten_flesh", "count": 1}
EVIDENCE = "mobfarm-workload-verification.json"


def positions(origin, *, edge=EDGE):
    x, y, z = origin
    if edge < 1:
        raise ValueError("Matrix edge must be positive")
    return {(x + dx, y, z + dz) for dx in range(edge) for dz in range(edge)}


def commands(origin, state, layout="zombie"):
    if state not in STATES:
        raise ValueError("Unknown mob-farm state")
    if layout not in ("zombie", "mixed") or layout == "mixed" and state == "full_output":
        raise ValueError("Unsupported layout/state; mixed blocked queues require target-specific fixtures")
    x, y, z = origin
    sword = 'Slot1:{id:"' + TOOL + '",count:1}'
    if state == "full_output":
        sword = 'Slot1:{id:"' + TOOL + '",count:1,components:{"minecraft:damage":1}}'
    fields = [
        f"Enabled:{0 if state == 'paused' else 1}b",
        f"LootWhitelist:{1 if state == 'xp_only' else 0}b",
        "DisabledLootCount:0", "CycleTicks:0", f"CycleDurationTicks:{DURATION}",
        'Slot0:{id:"' + WORKER + '",count:1,components:{"minecraft:custom_data":'
        '{Age:0,VillagerData:{type:"minecraft:plains",profession:"minecraft:none",level:1}}}}',
        sword,
        'Slot2:{id:"' + MODULE + '",count:1,components:{"minecraft:custom_data":'
        '{TradingCellsEssence:{Type:"' + TARGET + '",State:{IsBaby:0b}}}}}',
        'Slot3:{id:"' + SPEED + '",count:1}',
    ]
    # A blocked queue represents an already paid, persisted cycle, not a legacy unpaid queue.
    if state == "full_output":
        fields += ["StoredExperience:5", "PendingLootCount:1",
                   'PendingLoot0:{id:"minecraft:rotten_flesh",count:1}']
    result = [
        f"forceload add {x} {z} {x + EDGE - 1} {z + EDGE - 1}",
        "gamerule minecraft:advance_time false", "gamerule minecraft:advance_weather false",
        "gamerule minecraft:spawn_mobs false", "tick freeze",
        f"setblock {x} {y} {z} {FAMILY}",
        f"data merge block {x} {y} {z} " + "{" + ",".join(fields) + "}",
    ]
    slots = list(OUTPUTS) if state == "full_output" else list(OUTPUTS)[:13] if state == "partial_output" else []
    for start in range(0, len(slots), 9):
        batch = [f'Slot{i}:{{id:"minecraft:cobblestone",count:64}}' for i in slots[start:start+9]]
        result.append(f"data merge block {x} {y} {z} " + "{" + ",".join(batch) + "}")
    for width in (1, 2, 4, 8):
        result.append(f"clone {x} {y} {z} {x + width - 1} {y} {z} {x + width} {y} {z} replace normal")
    for depth in (1, 2, 4, 8):
        result.append(f"clone {x} {y} {z} {x + EDGE - 1} {y} {z + depth - 1} {x} {y} {z + depth} replace normal")
    if layout == "mixed":
        for (px, py, pz), profile in mixed_targets(origin).items():
            result.append(f"data merge block {px} {py} {pz} {{Slot2:{module_snbt(profile)}}}")
    result.append("tick unfreeze")
    return result


def canonical(value):
    return json.dumps(value, sort_keys=True, separators=(",", ":"))


@dataclass(frozen=True)
class FarmState:
    wear: int
    experience: int
    progress: int
    output: tuple[str, ...]
    pending: tuple[str, ...]
    inputs: tuple[str, ...]

    @property
    def items(self):
        return sum(json.loads(s).get("count", 0) for s in self.output)


def checked_stack(stack):
    if stack and (not isinstance(stack.get("id"), str) or type(stack.get("count")) is not int
                  or not 1 <= stack["count"] <= 64):
        raise ValueError("Invalid output stack")
    return canonical(stack)


def summarize(entities, origin, state, targets=None, *, edge=EDGE):
    if state not in STATES or entities.keys() != positions(origin, edge=edge):
        raise ValueError("Invalid mob-farm positions or state")
    if targets is not None and (targets.keys() != entities.keys() or state == "full_output"):
        raise ValueError("Invalid mixed-target assignment or state")
    result = {}
    for pos, e in entities.items():
        profile = ZOMBIE if targets is None else targets[pos]
        if (e.get("id") != FAMILY or e.get("Enabled") != int(state != "paused")
                or e.get("LootWhitelist") != int(state == "xp_only")
                or e.get("DisabledLootCount", 0) != 0 or e.get("LegacyCycleKills", 0) != 0
                or e.get("LegacyPendingReady", 0) != 0):
            raise ValueError(f"Invalid configuration at {pos}")
        worker, sword, module, speed = (e.get(f"Slot{i}", {}) for i in range(4))
        worker_data = worker.get("components", {}).get("minecraft:custom_data", {})
        essence = module.get("components", {}).get("minecraft:custom_data", {}).get("TradingCellsEssence", {})
        if (worker.get("id") != WORKER or worker.get("count") != 1 or worker_data.get("Age") != 0
                or worker_data.get("VillagerData", {}).get("profession") != "minecraft:none"
                or sword.get("id") != TOOL or sword.get("count") != 1
                or module.get("id") != MODULE or module.get("count") != 1 or essence.get("Type") != profile.entity_id
                or essence.get("State", {}).get("IsBaby", 0) != 0
                or essence.get("State", {}).get("Age", 0) != 0
                or (profile.family == "slime" and essence.get("State", {}).get("Size", 0) != 0)
                or speed != {"id": SPEED, "count": 1} or "Slot4" in e):
            raise ValueError(f"Invalid worker, weapon, target or upgrade at {pos}")
        if targets is not None and essence.get("State") != profile.state:
            raise ValueError(f"Unexpected captured target state at {pos}")
        components = sword.get("components", {})
        if components.keys() - {"minecraft:damage"}:
            raise ValueError(f"Unexpected sword components at {pos}")
        wear, xp, progress = components.get("minecraft:damage", 0), e.get("StoredExperience"), e.get("CycleTicks")
        if (any(type(v) is not int for v in (wear, xp, progress)) or not 0 <= wear < 2031
                or not 0 <= xp <= 2147483647 or not 0 <= progress < DURATION
                or e.get("CycleDurationTicks") != DURATION):
            raise ValueError(f"Invalid progress, wear or XP at {pos}")
        output = [e.get(f"Slot{i}", {}) for i in OUTPUTS]
        n = e.get("PendingLootCount", 0)
        if type(n) is not int or not 0 <= n <= 4096:
            raise ValueError(f"Invalid pending count at {pos}")
        pending = [e.get(f"PendingLoot{i}", {}) for i in range(n)]
        if any(not stack for stack in pending):
            raise ValueError(f"Missing pending loot at {pos}")
        if state == "full_output":
            if any(stack != FILL for stack in output) or pending != [PENDING] or (wear, xp, progress) != (1, 5, 0):
                raise ValueError(f"Blocked farm changed at {pos}")
        elif state == "paused":
            if any(output) or pending or (wear, xp, progress) != (0, 0, 0):
                raise ValueError(f"Paused farm changed at {pos}")
        else:
            if wear <= 0 or not profile.accepts_xp(wear, xp) or pending:
                raise ValueError(f"Farm has no valid paid production at {pos}")
            if state == "xp_only":
                if any(output):
                    raise ValueError(f"XP-only farm produced items at {pos}")
            elif (state == "partial_output" and any(stack != FILL for stack in output[:13])
                    or all(output)):
                raise ValueError(f"Active inventory unexpectedly filled or changed at {pos}")
        result[pos] = FarmState(wear, xp, progress, tuple(map(checked_stack, output)),
                                tuple(map(checked_stack, pending)), tuple(map(canonical, (worker, module, speed))))
    return result


def snapshot(world, origin, state, targets=None):
    return summarize(read_overworld_entities(world, positions(origin)), origin, state, targets)


def verify_transition(before, after, state, targets=None, *, edge=EDGE):
    if state not in STATES or before.keys() != after.keys() or edge < 1 or len(before) != edge * edge:
        raise ValueError("Mob-farm matrix changed")
    if targets is not None and (targets.keys() != before.keys() or state == "full_output"):
        raise ValueError("Invalid mixed-target assignment or state")
    cycles, items, xp = [], [], []
    families = {}
    for pos, a in before.items():
        profile = ZOMBIE if targets is None else targets[pos]
        b = after[pos]
        dc, di, dx = b.wear-a.wear, b.items-a.items, b.experience-a.experience
        if a.inputs != b.inputs:
            raise ValueError(f"Farm inputs changed at {pos}")
        if state in ("paused", "full_output"):
            if a != b:
                raise ValueError(f"Inactive farm changed at {pos}")
        else:
            if dc <= 0 or not profile.accepts_xp(dc, dx) or di < 0:
                raise ValueError(f"Invalid paid-cycle advance at {pos}")
            if state == "xp_only" and di != 0:
                raise ValueError(f"XP-only item generation at {pos}")
            for old, new in zip(a.output, b.output):
                previous, current = json.loads(old), json.loads(new)
                if previous:
                    old_count, new_count = previous.pop("count"), current.pop("count", 0)
                    if previous != current or new_count < old_count:
                        raise ValueError(f"Existing farm output lost or replaced at {pos}")
        cycles.append(dc)
        items.append(di)
        xp.append(dx)
        family = families.setdefault(profile.family, {"machines": 0, "cycles": 0, "items": 0, "xp": 0})
        for key, value in (("machines", 1), ("cycles", dc), ("items", di), ("xp", dx)):
            family[key] += value
    if state in ("active", "partial_output") and sum(items) <= 0:
        raise ValueError("No loot produced by active matrix")
    report = {"machines": edge * edge, "cycles": sum(cycles), "items": sum(items), "xp": sum(xp),
              "min_cycles": min(cycles), "max_cycles": max(cycles)}
    if targets is not None:
        report["families"] = families
    return report


def totals(values):
    return {"machines": len(values), "items": sum(v.items for v in values.values()),
            "wear": sum(v.wear for v in values.values()), "xp": sum(v.experience for v in values.values()),
            "pending_stacks": sum(len(v.pending) for v in values.values())}


def prepare(template, origin, state, layout="zombie"):
    root = Path(__file__).resolve().parents[2]
    template = template.resolve()
    workload = commands(origin, state, layout)
    targets = mixed_targets(origin) if layout == "mixed" else None
    template.mkdir(parents=True, exist_ok=False)
    prepare_template(root, template, workload, template, free_tcp_port())
    initial = snapshot(template / "world", origin, state, targets)
    evidence = {"family": FAMILY, "target": TARGET if targets is None else "mixed",
                "origin": list(origin), "state": state, **totals(initial)}
    if targets is not None:
        evidence.update(layout=layout, family_counts=dict(Counter(p.family for p in targets.values())),
                        profiles=profile_contract())
    (template / EVIDENCE).write_text(json.dumps(evidence, indent=2) + "\n", encoding="utf-8")
    scenario = "mob-farms"
    definition = scenario_definition(Path(__file__).resolve().parent, "server", scenario)
    props = read_gradle_properties(root)
    write_manifest(template, "server", scenario, definition, props["minecraft_version"], props["neo_version"],
                   notes=f"256 {layout} farms, {state}; see persisted admission evidence for exact target coverage.")
    print(json.dumps(evidence, indent=2))
    print(f"Template fingerprint: {template_fingerprint(template)}")


def verify_results(results):
    metadata = json.loads((results / "metadata.json").read_text(encoding="utf-8"))
    template = Path(metadata["template_directory"])
    if template_fingerprint(template) != metadata["template_fingerprint"]:
        raise ValueError("Template changed")
    evidence = json.loads((template / EVIDENCE).read_text(encoding="utf-8"))
    state, origin = evidence["state"], tuple(evidence["origin"])
    layout = evidence.get("layout", "zombie")
    if layout not in ("zombie", "mixed"):
        raise ValueError("Invalid admitted layout")
    targets = mixed_targets(origin) if layout == "mixed" else None
    expected_target = TARGET if targets is None else "mixed"
    if metadata["scenario"] != "mob-farms" or evidence["family"] != FAMILY or evidence["target"] != expected_target:
        raise ValueError("Invalid admitted scenario")
    if targets is not None and (evidence.get("family_counts") != dict(Counter(p.family for p in targets.values()))
                                or evidence.get("profiles") != profile_contract()):
        raise ValueError("Mixed family admission changed")
    before = snapshot(template / "world", origin, state, targets)
    if totals(before) != {k: evidence[k] for k in totals(before)}:
        raise ValueError("Initial state changed")
    with (results / "runs.csv").open(encoding="utf-8", newline="") as stream:
        rows = list(csv.DictReader(stream))
    if not rows or [int(row["run"]) for row in rows] != list(range(1, metadata["runs"] + 1)):
        raise ValueError("Incomplete measurements")
    runs = [{"run": int(row["run"]), **verify_transition(before, snapshot(
        results / f'run-{row["run"]}/game/world', origin, state, targets), state, targets)} for row in rows]
    report = {"scenario": "mob-farms", "state": state, "target": expected_target, "before": totals(before),
              "template_fingerprint": metadata["template_fingerprint"], "runs": runs,
              "scope": "Whole server run; random loot, not an exact loot-sequence oracle"}
    with (results / "saved-mobfarm-verification.json").open("x", encoding="utf-8") as stream:
        json.dump(report, stream, indent=2)
    return report


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    sub = parser.add_subparsers(dest="command", required=True)
    create = sub.add_parser("prepare")
    create.add_argument("template", type=Path)
    create.add_argument("--state", choices=STATES, required=True)
    create.add_argument("--layout", choices=("zombie", "mixed"), default="zombie")
    create.add_argument("--origin", type=int, nargs=3, default=ORIGIN)
    verify = sub.add_parser("verify")
    verify.add_argument("results", type=Path)
    args = parser.parse_args()
    if args.command == "prepare":
        prepare(args.template, tuple(args.origin), args.state, args.layout)
    else:
        print(json.dumps(verify_results(args.results), indent=2))


if __name__ == "__main__":
    configure_utf8_stdio()
    main()
