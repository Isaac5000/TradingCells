#!/usr/bin/env python3
"""Verify compatibility identifiers frozen for the Trading Cells 1.0 line."""

from __future__ import annotations

import json
import hashlib
import re
import sys
from pathlib import Path


PROJECT_ROOT = Path(__file__).resolve().parents[2]
CONTRACT_PATH = Path(__file__).with_name("contracts-1.0.0.json")
JAVA_ROOT = PROJECT_ROOT / "src/main/java/com/cosmocraft/trading_cells"
NETWORK_ROOT = JAVA_ROOT / "platform/neoforge/network"
RECIPE_ROOT = PROJECT_ROOT / "src/main/resources/data/trading_cells/recipe"

# Immutable 1.0.0 catalog remains hashed exactly as released.  New feature
# recipes are explicitly additive and validated against their own complete
# schema instead of silently rewriting the historical release baseline.
APPROVED_ADDITIVE_RECIPES = {
    "fuel_generator.json": {
        "type": "minecraft:crafting_shaped",
        "category": "equipment",
        "pattern": ["CRC", "IFI", "CIC"],
        "key": {
            "C": "minecraft:copper_ingot",
            "R": "minecraft:redstone",
            "I": "minecraft:iron_ingot",
            "F": "minecraft:furnace",
        },
        "result": {"id": "trading_cells:fuel_generator", "count": 1},
        "show_notification": False,
    },
}
APPROVED_ADDITIVE_RECIPES.update({'electronics/industrial_press.json': {'type': 'minecraft:crafting_shaped',
                                       'category': 'equipment',
                                       'pattern': ['IRI', 'CPC', 'III'],
                                       'key': {'I': 'minecraft:iron_ingot',
                                               'R': 'minecraft:redstone',
                                               'C': 'minecraft:copper_ingot',
                                               'P': 'minecraft:piston'},
                                       'result': {'id': 'trading_cells:industrial_press',
                                                  'count': 1},
                                       'show_notification': False},
 'electronics/material_refinery.json': {'type': 'minecraft:crafting_shaped',
                                        'category': 'equipment',
                                        'pattern': ['IRI', 'CFC', 'III'],
                                        'key': {'I': 'minecraft:iron_ingot',
                                                'R': 'minecraft:redstone',
                                                'C': 'minecraft:copper_ingot',
                                                'F': 'minecraft:furnace'},
                                        'result': {'id': 'trading_cells:material_refinery',
                                                   'count': 1},
                                        'show_notification': False},
 'electronics/lithography_machine.json': {'type': 'minecraft:crafting_shaped',
                                          'category': 'equipment',
                                          'pattern': ['GSG', 'CQC', 'IRI'],
                                          'key': {'G': 'trading_cells:gold_plate',
                                                  'S': 'minecraft:spyglass',
                                                  'C': 'trading_cells:copper_plate',
                                                  'Q': 'trading_cells:silicon_wafer',
                                                  'I': 'trading_cells:iron_plate',
                                                  'R': 'minecraft:redstone'},
                                          'result': {'id': 'trading_cells:lithography_machine',
                                                     'count': 1},
                                          'show_notification': False},
 'electronics/electronics_assembler.json': {'type': 'minecraft:crafting_shaped',
                                            'category': 'equipment',
                                            'pattern': ['IRI', 'CMC', 'ILI'],
                                            'key': {'I': 'trading_cells:iron_plate',
                                                    'R': 'minecraft:redstone',
                                                    'C': 'trading_cells:copper_plate',
                                                    'M': 'trading_cells:logic_microchip',
                                                    'L': 'minecraft:dispenser'},
                                            'result': {'id': 'trading_cells:electronics_assembler',
                                                       'count': 1},
                                            'show_notification': False},
 'electronics/quantum_synthesizer.json': {'type': 'minecraft:crafting_shaped',
                                          'category': 'equipment',
                                          'pattern': ['OMO', 'CPG', 'ORO'],
                                          'key': {'O': 'minecraft:crying_obsidian',
                                                  'M': 'trading_cells:memory_module',
                                                  'C': 'trading_cells:electromagnetic_coil',
                                                  'P': 'trading_cells:processing_unit',
                                                  'G': 'minecraft:diamond',
                                                  'R': 'trading_cells:io_interface'},
                                          'result': {'id': 'trading_cells:quantum_synthesizer',
                                                     'count': 1},
                                          'show_notification': False}})


APPROVED_ADDITIVE_RECIPES['oil_drill.json'] = {'type': 'minecraft:crafting_shaped', 'category': 'equipment', 'pattern': ['ICI', 'PMP', 'IDI'], 'key': {'I': 'trading_cells:iron_plate', 'C': 'trading_cells:control_unit', 'P': 'trading_cells:power_regulator', 'M': 'trading_cells:electric_motor', 'D': 'minecraft:diamond'}, 'result': {'id': 'trading_cells:oil_drill', 'count': 1}, 'show_notification': False}
APPROVED_ADDITIVE_RECIPES['oil_rig_frame.json'] = {'type': 'minecraft:crafting_shaped', 'category': 'equipment', 'pattern': ['I I', ' I ', 'I I'], 'key': {'I': 'trading_cells:iron_plate'}, 'result': {'id': 'trading_cells:oil_rig_frame', 'count': 8}, 'show_notification': False}
APPROVED_ADDITIVE_RECIPES['oil_rig_motor.json'] = {'type': 'minecraft:crafting_shaped', 'category': 'equipment', 'pattern': ['ICI', ' M ', 'ICI'], 'key': {'I': 'trading_cells:iron_plate', 'C': 'trading_cells:power_controller', 'M': 'trading_cells:electric_motor'}, 'result': {'id': 'trading_cells:oil_rig_motor', 'count': 1}, 'show_notification': False}
APPROVED_ADDITIVE_RECIPES['oil_rig_energy_port.json'] = {'type': 'minecraft:crafting_shaped', 'category': 'equipment', 'pattern': ['IRI', ' C ', 'IRI'], 'key': {'I': 'trading_cells:iron_plate', 'R': 'trading_cells:power_regulator', 'C': 'trading_cells:conductive_wire'}, 'result': {'id': 'trading_cells:oil_rig_energy_port', 'count': 1}, 'show_notification': False}
APPROVED_ADDITIVE_RECIPES['oil_rig_output_port.json'] = {'type': 'minecraft:crafting_shaped', 'category': 'equipment', 'pattern': ['ICI', ' B ', 'ICI'], 'key': {'I': 'trading_cells:iron_plate', 'C': 'trading_cells:copper_plate', 'B': 'minecraft:bucket'}, 'result': {'id': 'trading_cells:oil_rig_output_port', 'count': 1}, 'show_notification': False}


def read_properties(path: Path) -> dict[str, str]:
    properties: dict[str, str] = {}
    for raw_line in path.read_text(encoding="utf-8").splitlines():
        line = raw_line.strip()
        if not line or line.startswith("#") or "=" not in line:
            continue
        key, value = line.split("=", 1)
        properties[key.strip()] = value.strip()
    return properties


def integer_constant(source: str, name: str) -> int | None:
    match = re.search(rf"\b{name}\s*=\s*(\d+)\s*;", source)
    return int(match.group(1)) if match else None


def recipe_catalog_fingerprint() -> tuple[int, str]:
    digest = hashlib.sha256()
    recipes = sorted(RECIPE_ROOT.rglob("*.json"), key=lambda path: path.relative_to(RECIPE_ROOT).as_posix())
    frozen = [
        path for path in recipes
        if path.relative_to(RECIPE_ROOT).as_posix() not in APPROVED_ADDITIVE_RECIPES
    ]
    for path in frozen:
        relative_path = path.relative_to(RECIPE_ROOT).as_posix()
        canonical_json = json.dumps(
            json.loads(path.read_text(encoding="utf-8")),
            sort_keys=True,
            separators=(",", ":"),
            ensure_ascii=True,
        )
        digest.update(relative_path.encode("utf-8"))
        digest.update(b"\0")
        digest.update(canonical_json.encode("utf-8"))
        digest.update(b"\0")
    return len(frozen), digest.hexdigest().upper()


def main() -> int:
    contract = json.loads(CONTRACT_PATH.read_text(encoding="utf-8"))
    errors: list[str] = []

    properties = read_properties(PROJECT_ROOT / "gradle.properties")
    if properties.get("mod_version") != contract["mod_version"]:
        errors.append(
            "mod_version changed: "
            f"expected {contract['mod_version']}, got {properties.get('mod_version')}"
        )

    registration = (NETWORK_ROOT / "TradingCellPayloadRegistration.java").read_text(encoding="utf-8")
    registration_match = re.search(r'event\.registrar\("([^"]+)"\)', registration)
    actual_registration = registration_match.group(1) if registration_match else None
    if actual_registration != contract["network_registration_version"]:
        errors.append(
            "network registration version changed: "
            f"expected {contract['network_registration_version']}, got {actual_registration}"
        )

    schema_source = (
        JAVA_ROOT / "feature/mobfarm/adapters/minecraft/MobFarmTargetReloadListener.java"
    ).read_text(encoding="utf-8")
    actual_schema = integer_constant(schema_source, "SCHEMA_VERSION")
    if actual_schema != contract["mob_farm_target_schema_version"]:
        errors.append(
            "mob_farm_target schema changed: "
            f"expected {contract['mob_farm_target_schema_version']}, got {actual_schema}"
        )

    crop_schema_source = (
        JAVA_ROOT / "feature/farmer/adapters/input/FarmerCropReloadListener.java"
    ).read_text(encoding="utf-8")
    actual_crop_schema = integer_constant(crop_schema_source, "SCHEMA_VERSION")
    if actual_crop_schema != contract["farmer_crop_schema_version"]:
        errors.append(
            "farmer_crop schema changed: "
            f"expected {contract['farmer_crop_schema_version']}, got {actual_crop_schema}"
        )

    for class_name in contract["retired_payloads"]:
        if (NETWORK_ROOT / f"{class_name}.java").exists() or f"{class_name}.PAYLOAD_TYPE" in registration:
            errors.append(f"retired farm payload restored: {class_name}")
    for relative_path in contract["retired_machine_classes"]:
        if (JAVA_ROOT / relative_path).exists():
            errors.append(f"retired farm machine restored: {relative_path}")

    for recipe_id, expected in APPROVED_ADDITIVE_RECIPES.items():
        path = RECIPE_ROOT / recipe_id
        if not path.is_file():
            errors.append(f"missing explicitly approved additive recipe: {recipe_id}")
        elif json.loads(path.read_text(encoding="utf-8")) != expected:
            errors.append(f"additive recipe changed without review: {recipe_id}")

    recipe_count, recipe_fingerprint = recipe_catalog_fingerprint()
    if recipe_count != contract["recipe_catalog_count"]:
        errors.append(
            "recipe catalog count changed: "
            f"expected {contract['recipe_catalog_count']}, got {recipe_count}"
        )
    if recipe_fingerprint != contract["recipe_catalog_sha256"]:
        errors.append(
            "recipe catalog content changed: "
            f"expected {contract['recipe_catalog_sha256']}, got {recipe_fingerprint}"
        )

    for class_name, payload_id in contract["payload_ids"].items():
        source_path = NETWORK_ROOT / f"{class_name}.java"
        if not source_path.is_file():
            errors.append(f"missing payload class: {source_path.relative_to(PROJECT_ROOT)}")
            continue
        source = source_path.read_text(encoding="utf-8")
        if f'"{payload_id}"' not in source:
            errors.append(f"{class_name}: missing frozen payload id {payload_id}")
        if f"{class_name}.PAYLOAD_TYPE" not in registration:
            errors.append(f"{class_name}: payload is no longer registered")

    for relative_path, keys in contract["persistent_nbt_keys"].items():
        source_path = JAVA_ROOT / relative_path
        if not source_path.is_file():
            errors.append(f"missing persistent class: {source_path.relative_to(PROJECT_ROOT)}")
            continue
        source = source_path.read_text(encoding="utf-8")
        for key in keys:
            if f'"{key}"' not in source:
                errors.append(f"{relative_path}: missing frozen NBT key {key}")

    if errors:
        print("Release contract violations:", file=sys.stderr)
        for error in errors:
            print(f" - {error}", file=sys.stderr)
        return 1

    print(
        "Release contracts valid: "
        f"{len(contract['payload_ids'])} payload IDs, "
        f"{sum(map(len, contract['persistent_nbt_keys'].values()))} NBT keys, "
        f"{recipe_count} frozen recipes +{len(APPROVED_ADDITIVE_RECIPES)} audited additive, "
        f"schema {actual_schema}, network {actual_registration}."
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
