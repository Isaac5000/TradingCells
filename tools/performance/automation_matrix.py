#!/usr/bin/env python3
"""64 isolated automation cells: hopper -> infuser -> hopper/chest, XP pipe, FE charger."""
from __future__ import annotations
import argparse
import csv
import json
from dataclasses import dataclass
from pathlib import Path

from inspect_world_block_entities import read_overworld_entities
from platform_tools import configure_utf8_stdio
from run_server_benchmark import free_tcp_port, prepare_template, read_gradle_properties
from template_contract import scenario_definition, template_fingerprint, write_manifest

ORIGIN = (64, 80, 64)
EDGE = 8
STRIDE = 4
COUNT = EDGE * EDGE
SCENARIO = "automation"
EVIDENCE = "automation-workload-verification.json"
RECIPE = "trading_cells:experience_bottle_infusion"
XP_TOTAL = 100000
BOTTLES = 320
FUEL = 63
BURN_TICKS = 16000
CAPACITOR = "trading_cells:voltaic_capacitor"
PARTS = {
    "infuser": ((0,0,0), "trading_cells:arcane_infuser"),
    "input": ((0,1,0), "minecraft:hopper"),
    "output": ((0,-1,0), "minecraft:hopper"),
    "chest": ((0,-2,0), "minecraft:chest"),
    "pipe": ((1,0,0), "trading_cells:logistics_pipe"),
    "xp": ((2,0,0), "trading_cells:experience_storage"),
    "generator": ((0,0,2), "trading_cells:fuel_generator"),
    "station": ((1,0,2), "trading_cells:storm_station"),
}


def cells(origin):
    x,y,z = origin
    return [(x+STRIDE*i,y,z+STRIDE*j) for i in range(EDGE) for j in range(EDGE)]


def part_positions(origin):
    return {name: tuple(a+b for a,b in zip(origin,offset)) for name,(offset,_) in PARTS.items()}


def positions(origin):
    return {p for cell in cells(origin) for p in part_positions(cell).values()}


def commands(origin):
    x,y,z = origin
    result = [
        f"forceload add {x} {z} {x+STRIDE*EDGE-1} {z+STRIDE*EDGE-1}",
        "gamerule minecraft:advance_time false", "gamerule minecraft:advance_weather false",
        "gamerule minecraft:spawn_mobs false", "tick freeze",
        f"setblock {x} {y} {z} trading_cells:arcane_infuser",
        f'data merge block {x} {y} {z} {{InventoryVersion:2,LockedRecipe:"{RECIPE}",StoredExperience:0,FillExperienceStorage:0b}}',
        f"setblock {x} {y+1} {z} minecraft:hopper[facing=down,enabled=true]",
        f"data merge block {x} {y+1} {z} {{Items:[" + ",".join(
            f'{{Slot:{i}b,id:"minecraft:glass_bottle",count:64}}' for i in range(5)) + "]}",
        f"setblock {x} {y-1} {z} minecraft:hopper[facing=down,enabled=true]",
        f"setblock {x} {y-2} {z} minecraft:chest",
        f"setblock {x+1} {y} {z} trading_cells:universal_pipe",
        f"data merge block {x+1} {y} {z} " +
        '{UpgradeSlotsVersion:2,LogisticsFaceeast:{SchemaVersion:1,Mode:"extract",ExplicitMode:1b},LogisticsFacewest:{SchemaVersion:1,Mode:"insert",ExplicitMode:1b}}',
        f"setblock {x+2} {y} {z} trading_cells:experience_storage",
        f"data merge block {x+2} {y} {z} {{StoredExperience:{XP_TOTAL}}}",
        f"setblock {x} {y} {z+2} trading_cells:fuel_generator",
        f'data merge block {x} {y} {z+2} {{Fuel:{{id:"minecraft:coal_block",count:{FUEL}}},StoredFE:0,BurnRemaining:{BURN_TICKS},BurnTotal:{BURN_TICKS}}}',
        f"setblock {x+1} {y} {z+2} trading_cells:storm_station",
        f'data merge block {x+1} {y} {z+2} {{Slot1:{{id:"{CAPACITOR}",count:1}},StoredFE:0}}',
    ]
    for width in (4,8,16):
        result.append(f"clone {x} {y-2} {z} {x+width-1} {y+1} {z+3} {x+width} {y-2} {z} replace normal")
    for depth in (4,8,16):
        result.append(f"clone {x} {y-2} {z} {x+31} {y+1} {z+depth-1} {x} {y-2} {z+depth} replace normal")
    return result + ["tick unfreeze"]


def stack_count(stack, expected):
    if not stack:
        return 0
    if stack.get("id") != expected or type(stack.get("count")) is not int or not 1 <= stack["count"] <= 64 or stack.get("components"):
        raise ValueError(f"Unexpected item: {stack!r}")
    return stack["count"]


def inventory(entity, expected, slots):
    seen = set()
    total = 0
    for stack in entity.get("Items", []):
        slot = stack.get("Slot")
        if type(slot) is not int or not 0 <= slot < slots or slot in seen:
            raise ValueError("Invalid vanilla inventory slot")
        seen.add(slot)
        total += stack_count(stack, expected)
    return total


def bounded(entity, key, maximum):
    value = entity.get(key)
    if type(value) is not int or not 0 <= value <= maximum:
        raise ValueError(f"Invalid {key}: {value!r}")
    return value


@dataclass(frozen=True)
class Cell:
    input_hopper: int
    input_machine: int
    output_machine: int
    output_hopper: int
    output_chest: int
    source_xp: int
    machine_xp: int
    remaining_burn: int
    generator_fe: int
    station_fe: int
    charge: int

    @property
    def produced(self):
        return self.output_machine + self.output_hopper + self.output_chest

    @property
    def energy(self):
        return self.generator_fe + self.station_fe + self.charge


def summarize(entities, origin):
    if entities.keys() != positions(origin):
        raise ValueError("Automation positions differ")
    result = {}
    for pos in cells(origin):
        parts = {name: entities[p] for name,p in part_positions(pos).items()}
        if any(parts[name].get("id") != spec[1] for name,spec in PARTS.items()):
            raise ValueError(f"Wrong automation part at {pos}")
        m, pipe, gen, station = (parts[k] for k in ("infuser","pipe","generator","station"))
        if m.get("InventoryVersion") != 2 or m.get("LockedRecipe") != RECIPE or m.get("FillExperienceStorage") != 0:
            raise ValueError("Infuser recipe or mode changed")
        for face in ("east","west","up","down","north","south"):
            mode = {"east":"extract","west":"insert"}.get(face,"none")
            data = pipe.get("LogisticsFace"+face,{})
            if (data.get("Mode","none") != mode or data.get("ExplicitMode",0) != int(mode!="none")
                    or data.get("UpgradeTier",0) != 0 or data.get("PipeDisconnected",0) != 0):
                raise ValueError("XP pipe face changed")
        if pipe.get("UpgradeSlotsVersion") != 2 or any(
                v for k,v in pipe.items() if k.startswith("Upgrade") and k != "UpgradeSlotsVersion"):
            raise ValueError("Unexpected pipe upgrade")
        if gen.get("Fuel") != {"id":"minecraft:coal_block","count":FUEL} or gen.get("BurnTotal") != BURN_TICKS:
            raise ValueError("Generator fuel changed")
        battery = station.get("Slot1",{})
        if battery.get("id") != CAPACITOR or battery.get("count") != 1 or any("Slot"+str(i) in station for i in (0,2,3)):
            raise ValueError("Charger battery changed")
        tag = battery.get("components",{}).get("minecraft:custom_data",{})
        charge = bounded(tag,"TradingCellsFE",1024)
        if tag.get("TradingCellsFEVersion") != 2:
            raise ValueError("Invalid capacitor version")
        row = Cell(inventory(parts["input"],"minecraft:glass_bottle",5),
                   sum(stack_count(m.get("Slot"+str(i),{}),"minecraft:glass_bottle") for i in range(9)),
                   stack_count(m.get("Slot9",{}),"minecraft:experience_bottle"),
                   inventory(parts["output"],"minecraft:experience_bottle",5),
                   inventory(parts["chest"],"minecraft:experience_bottle",27),
                   bounded(parts["xp"],"StoredExperience",XP_TOTAL),
                   bounded(m,"StoredExperience",11),
                   bounded(gen,"BurnRemaining",BURN_TICKS),
                   bounded(gen,"StoredFE",32000),
                   bounded(station,"StoredFE",4096),charge)
        if row.input_hopper + row.input_machine + row.produced != BOTTLES or row.source_xp + row.machine_xp + 11*row.produced != XP_TOTAL:
            raise ValueError(f"Bottle/XP conservation failed at {pos}: {row}")
        if row.energy != 4*(BURN_TICKS-row.remaining_burn):
            raise ValueError(f"FE conservation failed at {pos}: {row}")
        if not (row.input_hopper > 0 and row.output_chest > 0 and row.source_xp > 0 and row.charge > 0 and row.station_fe < 4096):
            raise ValueError(f"Inactive or saturated cell at {pos}: {row}")
        result[pos] = row
    return result


def snapshot(world, origin=ORIGIN):
    return summarize(read_overworld_entities(world,positions(origin)),origin)


def totals(data):
    return {"cells":len(data),"bottles":sum(r.produced for r in data.values()),
            "chest_bottles":sum(r.output_chest for r in data.values()),
            "xp_consumed":11*sum(r.produced for r in data.values()),
            "fe_generated":sum(r.energy for r in data.values()),
            "battery_fe":sum(r.charge for r in data.values())}


def verify_transition(before,after):
    if before.keys() != after.keys() or len(before) != COUNT:
        raise ValueError("Automation cells changed")
    for p,a in before.items():
        b = after[p]
        if b.output_chest <= a.output_chest or b.produced <= a.produced or b.input_hopper >= a.input_hopper or b.energy <= a.energy or b.charge < a.charge:
            raise ValueError(f"No sustained progress at {p}: {a} -> {b}")
    a,b = totals(before),totals(after)
    return {"cells":COUNT,**{k:b[k]-a[k] for k in b if k!="cells"}}


def prepare(template):
    template = template.resolve()
    template.mkdir(parents=True,exist_ok=False)
    root = Path(__file__).resolve().parents[2]
    prepare_template(root,template,commands(ORIGIN),template,free_tcp_port())
    evidence = {"scenario":SCENARIO,"origin":list(ORIGIN),"initial":totals(snapshot(template/"world"))}
    (template/EVIDENCE).write_text(json.dumps(evidence,indent=2),encoding="utf-8")
    props = read_gradle_properties(root)
    definition = scenario_definition(Path(__file__).resolve().parent,"server",SCENARIO)
    write_manifest(template,"server",SCENARIO,definition,props["minecraft_version"],props["neo_version"],
                   notes="64 isolated automation cells, 512 block entities, real vanilla hoppers and XP/FE capabilities.")
    print(json.dumps(evidence,indent=2))
    print("Fingerprint:",template_fingerprint(template))


def verify(results):
    meta = json.loads((results/"metadata.json").read_text(encoding="utf-8"))
    template = Path(meta["template_directory"])
    if meta["scenario"] != SCENARIO or template_fingerprint(template) != meta["template_fingerprint"]:
        raise ValueError("Wrong scenario or template")
    evidence = json.loads((template/EVIDENCE).read_text(encoding="utf-8"))
    before = snapshot(template/"world")
    if evidence != {"scenario":SCENARIO,"origin":list(ORIGIN),"initial":totals(before)}:
        raise ValueError("Admission changed")
    with (results/"runs.csv").open(encoding="utf-8",newline="") as f:
        rows = list(csv.DictReader(f))
    if not rows or [int(r["run"]) for r in rows] != list(range(1,meta["runs"]+1)):
        raise ValueError("Incomplete measurements")
    report = {"scenario":SCENARIO,"template_fingerprint":meta["template_fingerprint"],"before":evidence,
              "runs":[{"run":i,**verify_transition(before,snapshot(results/f"run-{i}/game/world"))} for i in range(1,len(rows)+1)],
              "scope":"Whole-run resource conservation; no external mod or client; finite stocked inputs."}
    with (results/"saved-automation-verification.json").open("x",encoding="utf-8") as f:
        json.dump(report,f,indent=2)
    print(json.dumps(report,indent=2))


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("action",choices=("prepare","verify"))
    p.add_argument("path",type=Path)
    args = p.parse_args()
    (prepare if args.action == "prepare" else verify)(args.path)


if __name__ == "__main__":
    configure_utf8_stdio()
    main()
