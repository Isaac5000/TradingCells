#!/usr/bin/env python3
"""Prepare loaded-chunk stress templates for the universal logistics network."""

from __future__ import annotations

import argparse
import json
import re
import time
from pathlib import Path
import shutil

from platform_tools import configure_utf8_stdio
from run_server_benchmark import free_tcp_port, prepare_template, read_gradle_properties, rcon_command
from template_contract import scenario_definition, template_fingerprint, write_manifest


SYSTEMS = {f"logistics-{size}-{state}": size
           for size in (1024, 4096) for state in ("idle", "active")}


def parse_args() -> argparse.Namespace:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("source_world", type=Path, help="Existing world to copy, or - for a fresh isolated world")
    parser.add_argument("output_template", type=Path)
    parser.add_argument("--system", choices=tuple(SYSTEMS), required=True)
    parser.add_argument("--origin", nargs=3, type=int, default=(4096, -60, 4096))
    parser.add_argument("--category", choices=("server", "client"), default="server")
    parser.add_argument("--notes", default="")
    return parser.parse_args()


def logistics_commands(origin: tuple[int, int, int], system: str) -> tuple[list[str], str]:
    x, y, z = origin
    edge = 32 if SYSTEMS[system] == 1024 else 64
    end_x, end_z = x + edge - 1, z + edge - 1
    # The benchmark harness holds this fixed workload loaded; the pipes never create tickets.
    commands = [
        f"forceload add {x - 1} {z - 1} {end_x + 1} {end_z + 1}",
        "gamerule minecraft:advance_time false", "gamerule minecraft:advance_weather false",
        "weather clear", "time set noon",
        f"fill {x} {y} {z} {end_x} {y} {end_z} trading_cells:universal_pipe replace",
        f"setblock {x} {y} {z - 1} trading_cells:experience_storage",
        f"data merge block {x} {y} {z - 1} {{StoredExperience:2147483647}}",
        f"setblock {end_x} {y} {end_z + 1} trading_cells:arcane_infuser",
        f"data merge block {end_x} {y} {end_z + 1} {{FillExperienceStorage:1b,StoredExperience:0}}",
        f"setblock {x - 1} {y} {z} trading_cells:network_terminal",
    ]
    mode = "extract" if system.endswith("active") else "none"
    commands.append(f'data merge block {x} {y} {z} '
                    f'{{UpgradeSlotsVersion:2,Upgradenorth0:{{id:"trading_cells:diamond_pipe_upgrade",count:1}},'
                    f'LogisticsFacenorth:{{SchemaVersion:1,Mode:"{mode}",ExplicitMode:1b,UpgradeTier:4}}}}')
    commands.append(f'data merge block {end_x} {y} {end_z} '
                    '{LogisticsFacesouth:{SchemaVersion:1,Mode:"insert",ExplicitMode:1b}}')
    return commands, f"{x - 1},{y},{z}"


def read_int(port: int, position: str, key: str) -> int:
    response = rcon_command(port, f"data get block {position} {key}")
    match = re.search(r"has the following block data:\s*(-?\d+)\s*$", response)
    if match is None:
        raise RuntimeError(f"Cannot verify {key} at {position}: {response!r}")
    return int(match.group(1))


def verify_workload(port: int, origin: tuple[int, int, int], system: str, template: Path) -> None:
    x, y, z = origin
    edge = 32 if SYSTEMS[system] == 1024 else 64
    source = f"{x} {y} {z - 1}"
    sink = f"{x + edge - 1} {y} {z + edge}"
    upgrade = rcon_command(port, f"data get block {x} {y} {z} Upgradenorth0.id")
    if "trading_cells:diamond_pipe_upgrade" not in upgrade:
        raise RuntimeError(f"Physical diamond upgrade missing: {upgrade!r}")
    active = system.endswith("-active")
    deadline = time.monotonic() + 25
    while active and read_int(port, sink, "StoredExperience") == 0:
        if time.monotonic() >= deadline:
            raise RuntimeError("Active fixture never transferred experience to its sink")
        time.sleep(0.5)
    if not active:
        time.sleep(2)
    # Sample both endpoints at the same frozen simulation state.
    freeze = rcon_command(port, "tick freeze")
    if "frozen" not in freeze.lower():
        raise RuntimeError(f"Cannot freeze fixture for conservation check: {freeze!r}")
    try:
        before = read_int(port, source, "StoredExperience")
        after = read_int(port, sink, "StoredExperience")
        if before + after != 2147483647:
            raise RuntimeError(f"Experience conservation failed: source={before}, sink={after}")
        if (after > 0) != active:
            raise RuntimeError(f"Incorrect {system} activity: source={before}, sink={after}")
        evidence = {"scenario": system, "source_xp": before, "sink_xp": after,
                    "total_xp": before + after, "physical_upgrade": upgrade,
                    "verified_activity": active}
        (template / "workload-verification.json").write_text(
            json.dumps(evidence, indent=2) + "\n", encoding="utf-8")
        print(f"Verified {system}: source={before}, sink={after}", flush=True)
    finally:
        rcon_command(port, "tick unfreeze")


def main() -> None:
    args = parse_args()
    root = Path(__file__).resolve().parents[2]
    tools = Path(__file__).resolve().parent
    source_world = None if str(args.source_world) == "-" else args.source_world.resolve()
    template = args.output_template.resolve()
    if source_world is not None and not (source_world / "level.dat").is_file():
        raise ValueError(f"Source world is invalid: {source_world}")
    if template.exists():
        raise ValueError(f"Output template already exists: {template}")

    template.mkdir(parents=True)
    if source_world is not None:
        shutil.copytree(
            source_world,
            template / "world",
            ignore=shutil.ignore_patterns("session.lock"),
        )
    origin = tuple(args.origin)
    commands, interaction = logistics_commands(origin, args.system)
    prepare_template(root, template, commands, template, free_tcp_port(),
                     verify=lambda port: verify_workload(port, origin, args.system, template))

    server_log = (template / "template-server.log").read_text(encoding="utf-8", errors="replace")
    fills = [int(value) for value in re.findall(r"System chat: \[Rcon: Successfully filled (\d+) block\(s\)\]", server_log)]
    if fills != [SYSTEMS[args.system]]:
        raise RuntimeError(f"Pipe placement not verified for {args.system}: {fills}")
    evidence_path = template / "workload-verification.json"
    evidence = json.loads(evidence_path.read_text(encoding="utf-8"))
    evidence["verified_pipe_count"] = fills[0]
    evidence_path.write_text(json.dumps(evidence, indent=2) + "\n", encoding="utf-8")

    category, scenario = args.category, args.system
    properties = read_gradle_properties(root)
    definition = scenario_definition(tools, category, scenario)
    default_notes = f"Generated {args.system} stress template at {origin}."
    if interaction:
        default_notes += f" Open block: {interaction}."
    path = write_manifest(
        template,
        category,
        scenario,
        definition,
        properties.get("minecraft_version", ""),
        properties.get("neo_version", ""),
        notes=args.notes or default_notes,
    )
    print(f"Template: {template}")
    print(f"Manifest: {path}")
    print(f"Fingerprint: {template_fingerprint(template)}")
    if interaction:
        print(f"Open block: {interaction}")


if __name__ == "__main__":
    configure_utf8_stdio()
    main()
