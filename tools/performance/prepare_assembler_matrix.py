"""Create an isolated assembler wall in a fresh flat development world."""
from __future__ import annotations

import argparse
import hashlib
import json
import math
from pathlib import Path

from inspect_world_block_entities import read_overworld_entities
from platform_tools import configure_utf8_stdio
from run_server_benchmark import free_tcp_port, prepare_template, read_gradle_properties
from template_contract import scenario_definition, template_fingerprint, write_manifest

COUNTS = (1, 64, 256, 1024)
ORIGIN = (64, 80, 64)
BLOCK = "trading_cells:electronics_assembler"
ENTITY = "trading_cells:industrial_machine"
EVIDENCE = "assembler-workload.json"


def positions(count: int) -> set[tuple[int, int, int]]:
    if count not in COUNTS:
        raise ValueError("Unsupported assembler count")
    edge = math.isqrt(count)
    x,y,z = ORIGIN
    return {(x+i,y+j,z) for i in range(edge) for j in range(edge)}


def camera(count: int, view: str) -> list[float]:
    edge = math.isqrt(count)
    x,y,z = ORIGIN
    if view not in ("visible","away","distant"):
        raise ValueError("Unknown view")
    # At 24 blocks the largest wall fits the nominal view; actual extracted
    # render-state counts must still be measured, not inferred from this.
    distance = 48 if view == "distant" else max(4, edge*.75)
    return [x+edge/2,y+edge/2-1.62,z-distance,180 if view=="away" else 0,0]


def commands(count: int) -> list[str]:
    x,y,z = ORIGIN
    edge = math.isqrt(count)
    return [
        f"forceload add {x} {z} {x+edge-1} {z}",
        "gamerule minecraft:advance_time false",
        "gamerule minecraft:advance_weather false",
        "gamerule minecraft:spawn_mobs false",
        "time set noon", "weather clear", "defaultgamemode spectator",
        f"setworldspawn {x} {y} {z-5}",
        f"fill {x} {y} {z} {x+edge-1} {y+edge-1} {z} {BLOCK}[facing=north] replace",
    ]


def verify_world(world: Path, count: int) -> None:
    entities = read_overworld_entities(world, positions(count))
    for pos,entity in entities.items():
        if entity.get("id") != ENTITY or entity.get("StoredFE") != 0 or entity.get("IndustrialProgress") != 0:
            raise ValueError(f"Invalid clean assembler fixture: {pos}")
        if any(f"Slot{i}" in entity for i in range(4)):
            raise ValueError(f"Unexpected inventory: {pos}")


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("output",type=Path)
    parser.add_argument("--count",type=int,choices=COUNTS,required=True)
    parser.add_argument("--state",choices=("idle","active"),required=True)
    parser.add_argument("--view",choices=("visible","away","distant"),required=True)
    args = parser.parse_args()
    root = Path(__file__).resolve().parents[2]
    tools = Path(__file__).resolve().parent
    scenario = f"assembler-{args.count}-{args.state}-{args.view}"
    definition = scenario_definition(tools,"client",scenario)
    output = args.output.resolve()
    output.mkdir(parents=True,exist_ok=False)
    prepare_template(root,output,commands(args.count),output,free_tcp_port())
    verify_world(output/"world",args.count)
    evidence = dict(scenario=scenario, verified_machine_count=args.count,
                    positions=sorted(positions(args.count)), camera=camera(args.count,args.view),
                    initial_state="empty_idle", activity="dev-only replenishment" if args.state=="active" else "idle")
    encoded=(json.dumps(evidence,indent=2)+"\n").encode("utf8")
    (output/EVIDENCE).write_bytes(encoded)
    properties=read_gradle_properties(root)
    write_manifest(output,"client",scenario,definition,properties["minecraft_version"],properties["neo_version"],
                   workload_sha256=hashlib.sha256(encoded).hexdigest(),notes="Fresh isolated flat world; no existing saves")
    print(f"Verified {args.count} assemblers; fingerprint {template_fingerprint(output)}")
    print("Camera:",*evidence["camera"])


if __name__ == "__main__":
    configure_utf8_stdio()
    main()
