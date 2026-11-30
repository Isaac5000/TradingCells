#!/usr/bin/env python3
"""Deterministic low-cost Minecraft 26.3 fuel-to-FE generator resources."""
from __future__ import annotations

import io
import json
import sys
from pathlib import Path
from PIL import Image, ImageDraw

if __package__:
    from .resource_comparison import resource_matches
else:
    from resource_comparison import resource_matches

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "src/main/resources/assets/trading_cells"
DATA = ROOT / "src/main/resources/data/trading_cells"
TEXTURES = ASSETS / "textures/block/energy"
GUI = ASSETS / "textures/gui/container/fuel_generator/background.png"
MODEL = ASSETS / "models/block/fuel_generator.json"
CHECK = "--check" in sys.argv

COLORS = {
    "black": (14, 19, 25, 255),
    "graphite": (31, 38, 45, 255),
    "deep": (22, 28, 34, 255),
    "steel": (56, 66, 76, 255),
    "silver": (93, 111, 117, 255),
    "copper": (180, 105, 65, 255),
    "copper_high": (213, 140, 89, 255),
    "copper_dark": (111, 62, 42, 255),
    "cyan": (43, 217, 232, 255),
    "cyan_low": (20, 115, 137, 255),
    "fire": (239, 159, 77, 255),
    "ember": (205, 91, 47, 255),
    "fire_bright": (255, 213, 124, 255),
    "fire_deep": (161, 67, 43, 255),
}
MATERIALS = ("front", "port", "top", "bottom")


# Match the charging station block palette, independently of its GUI.
# Warm colors are reserved for the combustion chamber, not the housing.
BLOCK_COLORS = {
    "black": (12, 17, 25, 255), "panel": (16, 25, 36, 255),
    "graphite": (34, 42, 56, 255), "metal": (46, 55, 72, 255),
    "edge": (83, 97, 119, 255), "shade": (23, 30, 43, 255),
    "cyan": (43, 217, 232, 255), "cyan_low": (20, 115, 137, 255),
    "cyan_dim": (21, 69, 88, 255),
    "fire": (239, 159, 77, 255), "ember": (205, 91, 47, 255),
    "fire_bright": (255, 213, 124, 255), "fire_deep": (161, 67, 43, 255),
}


def paint(material: str) -> bytes:
    """Opaque 16x16 cyberpunk panels, painted on a single full cube."""
    C = BLOCK_COLORS
    img = Image.new("RGBA", (16, 16), C["graphite"])
    d = ImageDraw.Draw(img)
    d.rectangle((0, 0, 15, 15), outline=C["shade"])
    d.rectangle((1, 1, 14, 14), outline=C["metal"])

    if material == "front":
        # Two clearly distinct functional zones, no relief or overlays.
        # Upper display: centered FE symbol with two short status bars.
        d.rectangle((2, 2, 13, 6), fill=C["black"], outline=C["edge"])
        d.rectangle((3, 3, 12, 5), fill=C["panel"])
        for x in (4, 5, 10, 11):
            d.point((x, 4), fill=C["cyan_low"])
        for x, y in ((8,3), (7,4), (8,4), (7,5)):
            d.point((x, y), fill=C["cyan"])

        # Lower furnace window: compact, stepped flame above an ember bed.
        # The dark gap at y=7 separates combustion from the FE display.
        d.rectangle((2, 8, 13, 13), fill=C["black"], outline=C["edge"])
        for y, xs in ((9, (8,)), (10, (6,7,8,9)),
                      (11, (5,6,7,8,9,10))):
            for x in xs:
                d.point((x, y), fill=C["fire"])
        for x, y in ((8,9), (7,10), (7,11), (8,11)):
            d.point((x, y), fill=C["fire_bright"])
        d.line((5, 12, 10, 12), fill=C["ember"])
        d.point((8,12), fill=C["fire_deep"])
        # Matching cyan chassis strip, independent of the orange chamber.
        for x0,x1 in ((3,5),(10,12)):
            d.line((x0,14,x1,14), fill=C["cyan_low"])

    elif material == "port":
        # Flush, symmetric socket matching the charger pad visual language.
        d.rectangle((3, 3, 12, 12), fill=C["black"], outline=C["edge"])
        d.rectangle((4, 4, 11, 11), outline=C["cyan_dim"])
        d.rectangle((5, 5, 10, 10), fill=C["panel"], outline=C["cyan_low"])
        d.rectangle((7, 5, 8, 10), fill=C["cyan_low"])
        d.rectangle((5, 7, 10, 8), fill=C["cyan_low"])
        d.rectangle((7, 7, 8, 8), fill=C["cyan"])
        for x in (2,13):
            for y in (2,13):
                d.point((x,y), fill=C["edge"])

    elif material == "top":
        # Dark maintenance lid with recessed-looking, painted FE contact.
        d.rectangle((2, 2, 13, 13), fill=C["panel"], outline=C["edge"])
        d.rectangle((4, 4, 11, 11), fill=C["black"], outline=C["cyan_dim"])
        d.rectangle((5, 5, 10, 10), outline=C["cyan_low"])
        d.rectangle((7, 5, 8, 10), fill=C["cyan_low"])
        d.rectangle((5, 7, 10, 8), fill=C["cyan_low"])
        d.rectangle((7, 7, 8, 8), fill=C["cyan"])
        for x in (3,12):
            for y in (3,12):
                d.point((x,y), fill=C["metal"])

    elif material == "bottom":
        # Simple dark mounting plate. No copper, purple, or busy detailing.
        d.rectangle((2, 2, 13, 13), fill=C["black"], outline=C["metal"])
        d.rectangle((5, 5, 10, 10), fill=C["graphite"], outline=C["shade"])
        for x in (3,12):
            for y in (3,12):
                d.point((x,y), fill=C["edge"])
    else:
        raise ValueError(material)

    out = io.BytesIO()
    img.save(out, format="PNG")
    return out.getvalue()


def elements() -> list[dict]:
    # Exactly one full cube: six exterior faces, no internal, hidden,
    # coplanar or doubled faces. Zero geometry for connectors/decals.
    faces = {
        side: {"texture": "#" + material, "uv": [0, 0, 16, 16]}
        for side, material in (
            ("north", "front"),
            ("south", "port"), ("east", "port"), ("west", "port"),
            ("up", "top"), ("down", "bottom")
        )
    }
    return [{"name": "single full cube FE generator",
             "from": [0, 0, 0], "to": [16, 16, 16], "faces": faces}]


def write(path: Path, content: bytes | dict) -> None:
    payload = (json.dumps(content, ensure_ascii=False, indent=2) + "\n").encode("utf-8") if isinstance(content, dict) else content
    if CHECK:
        if not path.is_file() or not resource_matches(path.name, path.read_bytes(), payload):
            raise RuntimeError(f"Outdated energy generator asset: {path}")
    else:
        path.parent.mkdir(parents=True, exist_ok=True)
        if not path.is_file() or not resource_matches(path.name, path.read_bytes(), payload):
            path.write_bytes(payload)


def gui() -> bytes:
    # Both machines use one shared layout and palette.
    if __package__:
        from .energy_console_gui import paint_energy_console
    else:
        from energy_console_gui import paint_energy_console
    return paint_energy_console()


def generate() -> None:
    for material in MATERIALS:
        write(TEXTURES / f"fuel_generator_{material}.png", paint(material))
    e = elements()
    textures = {m: f"trading_cells:block/energy/fuel_generator_{m}" for m in MATERIALS}
    textures["particle"] = textures["port"]
    write(MODEL, {
        "parent": "minecraft:block/block", "ambientocclusion": True,
        "textures": textures, "elements": e,
        "display": {"gui": {"rotation": [30, 225, 0], "translation": [0, 0, 0],
                            "scale": [.625, .625, .625]}}
    })
    write(ASSETS / "blockstates/fuel_generator.json", {"variants": {
        f"facing={direction}": {"model": "trading_cells:block/fuel_generator", "y": angle}
        for direction, angle in (("north", 0), ("east", 90),
                                 ("south", 180), ("west", 270))
    }})
    write(ASSETS / "items/fuel_generator.json", {
        "model": {"type": "minecraft:model", "model": "trading_cells:block/fuel_generator"}
    })
    write(GUI, gui())
    write(DATA / "recipe/fuel_generator.json", {
        "type": "minecraft:crafting_shaped", "category": "equipment",
        "pattern": ["CRC", "IFI", "CIC"],
        "key": {"C": "minecraft:copper_ingot", "R": "minecraft:redstone",
                "I": "minecraft:iron_ingot", "F": "minecraft:furnace"},
        "result": {"id": "trading_cells:fuel_generator", "count": 1},
        "show_notification": False,
    })
    write(DATA / "loot_table/blocks/fuel_generator.json", {
        "type": "minecraft:block",
        "pools": [{"rolls": 1, "entries": [{
            "type": "minecraft:item", "name": "trading_cells:fuel_generator"
        }], "condition": {"type": "minecraft:survives_explosion"}}]
    })
    # Keep English/Spanish names in the existing localization dictionaries.
    for lang, values in {
        "es_es": ("Generador de combustible", "Combusti\u00f3n: %s%%"),
        "en_us": ("Fuel Generator", "Burn: %s%%"),
    }.items():
        path = ASSETS / f"lang/{lang}.json"
        data = json.loads(path.read_text(encoding="utf-8"))
        data["block.trading_cells.fuel_generator"] = values[0]
        data["gui.trading_cells.fuel_generator.burn"] = values[1]
        write(path, data)
    # Existing data tag is shared by machines; append instead of replacing.
    tag = ROOT / "src/main/resources/data/minecraft/tags/block/mineable/pickaxe.json"
    data = json.loads(tag.read_text(encoding="utf-8"))
    if "trading_cells:fuel_generator" not in data["values"]:
        data["values"].append("trading_cells:fuel_generator")
    write(tag, data)
    print("Fuel generator generated:", len(e), "cuboids;",
          sum(len(x["faces"]) for x in e), "faces;", len(MATERIALS), "textures;",
          "check =", CHECK)


if __name__ == "__main__":
    generate()
