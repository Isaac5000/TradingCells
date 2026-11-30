#!/usr/bin/env python3
"""Cyberpunk graphite/cyan one-slot FE charger for existing storm_station.

Only the model and textures are generated; the registry ID, world data, block
entity, menu and recipes are preserved.  North (z=0) is the player's front.
One charging well holds the existing capacitor (slot 1). FE arrives via a
NeoForge block Energy capability; retired shard slot 0 is recovery-only.

python tools/generate_storm_station_model.py
python tools/generate_storm_station_model.py --check
"""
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
MODEL = ASSETS / "models/block/storm_station.json"
TEXDIR = ASSETS / "textures/block/storm"
GUI_BG = ASSETS / "textures/gui/container/storm_station/background.png"
CHECK = "--check" in sys.argv
PREFIX = "station_"

C = {
    "black": (17, 21, 27, 255),
    "housing": (31, 36, 43, 255),
    "body": (41, 47, 55, 255),
    "panel": (12, 23, 30, 255),
    "edge": (80, 92, 102, 255),
    "shade": (23, 28, 36, 255),
    "cyan": (43, 217, 232, 255),
    "cyan_low": (20, 115, 137, 255),
    "cyan_dim": (21, 69, 88, 255),
    "copper": (180, 105, 65, 255),
    "copper_high": (216, 139, 91, 255),
    "copper_dark": (111, 62, 42, 255),
    "copper_shade": (139, 77, 48, 255),
}

# Block-only palette; GUI keeps its independent existing color scheme.
P = {
    "black": (12, 17, 25, 255), "panel": (16, 25, 36, 255),
    "graphite": (34, 42, 56, 255), "metal": (46, 55, 72, 255),
    "edge": (83, 97, 119, 255), "shade": (23, 30, 43, 255),
    "cyan": (43, 217, 232, 255), "cyan_low": (20, 115, 137, 255),
    "cyan_dim": (21, 69, 88, 255),
}
MATERIALS = ("chassis", "metal", "frame", "frame_trim", "battery_pad",
             "monitor", "side_glass", "roof", "socket", "sensor")


def paint(name: str) -> bytes:
    c = P
    im = Image.new("RGBA", (16, 16),
                   (0, 0, 0, 0) if name == "side_glass" else c["graphite"])
    d = ImageDraw.Draw(im)
    if name == "chassis":
        # Low base: artwork stays inside the visible 3-texel UV band.
        d.rectangle((0, 0, 15, 15), fill=c["black"])
        d.line((0, 6, 15, 6), fill=c["edge"])
        d.line((0, 9, 15, 9), fill=c["shade"])
        for x0, x1 in ((2, 4), (11, 13)):
            d.line((x0, 7, x1, 7), fill=c["cyan"])
        for x in (6, 7, 8, 9):
            d.point((x, 7), fill=c["cyan"])
            d.point((x, 9), fill=c["cyan"])
        for x in (5, 6, 9, 10):
            d.point((x, 8), fill=c["cyan"])
    elif name == "metal":
        d.rectangle((0, 0, 15, 15), fill=c["graphite"])
        d.rectangle((1, 1, 14, 14), outline=c["shade"])
        d.line((2, 2, 13, 2), fill=c["edge"])
        d.line((2, 13, 13, 13), fill=c["shade"])
    elif name == "frame":
        # Tall narrow UV crops pick up the central cyan trace, not a
        # compressed full decal. Neutral graphite remains dominant.
        d.rectangle((0, 0, 15, 15), fill=c["metal"])
        d.rectangle((1, 1, 14, 14), outline=c["shade"])
        d.rectangle((6, 3, 9, 12), fill=c["shade"])
        d.rectangle((7, 3, 8, 12), fill=c["cyan_low"])
        d.rectangle((7, 4, 8, 11), fill=c["cyan"])
    elif name == "frame_trim":
        d.rectangle((0, 0, 15, 15), fill=c["graphite"])
        d.rectangle((1, 1, 14, 14), outline=c["edge"])
        # Restrained dark-cyan status trace on the horizontal crop.
        d.line((6, 7, 9, 7), fill=c["cyan_dim"])
        d.line((6, 8, 9, 8), fill=c["cyan_dim"])
    elif name == "battery_pad":
        d.rectangle((0, 0, 15, 15), fill=c["metal"])
        d.rectangle((1, 1, 14, 14), outline=c["edge"])
        d.rectangle((2, 2, 13, 13), fill=c["panel"])
        d.rectangle((3, 3, 12, 12), outline=c["cyan"])
        d.rectangle((6, 6, 9, 9), fill=c["shade"], outline=c["cyan_low"])
        d.rectangle((7, 7, 8, 8), fill=c["cyan"])
    elif name == "monitor":
        d.rectangle((0, 0, 15, 15), fill=c["graphite"])
        d.rectangle((1, 2, 14, 13), outline=c["edge"])
        d.rectangle((2, 3, 13, 12), fill=c["black"], outline=c["edge"])
        d.rectangle((3, 4, 12, 11), fill=c["panel"])
        # Horizontal battery: three cells and a one-pixel right terminal.
        d.rectangle((3, 5, 11, 10), fill=c["cyan"])
        d.rectangle((4, 6, 10, 9), fill=c["black"])
        d.rectangle((12, 7, 12, 8), fill=c["cyan"])
        for x in (5, 7, 9):
            d.rectangle((x, 7, x, 8), fill=c["cyan"])
        for x in (3, 12):
            d.point((x, 4), fill=c["cyan_low"])
            d.point((x, 11), fill=c["cyan_low"])
    elif name == "side_glass":
        # Binary-alpha cutout keeps the contents clear without sorting.
        for x in (0, 15):
            d.line((x, 1, x, 14), fill=c["cyan_dim"])
        for x, y, sign in ((2, 2, 1), (13, 2, -1),
                           (2, 13, 1), (13, 13, -1)):
            d.line((x, y, x + sign * 2, y), fill=c["cyan_low"])
        for x in (3, 12):
            d.point((x, 12), fill=c["cyan_dim"])
    elif name == "roof":
        d.rectangle((0, 0, 15, 15), fill=c["graphite"])
        d.rectangle((1, 2, 14, 13), outline=c["shade"])
        d.line((2, 3, 13, 3), fill=c["edge"])
        d.line((2, 12, 13, 12), fill=c["shade"])
        for x0, x1 in ((2, 4), (11, 13)):
            d.line((x0, 4, x1, 4), fill=c["cyan_low"])
    elif name == "socket":
        d.rectangle((0, 0, 15, 15), fill=c["shade"])
        d.rectangle((1, 1, 14, 14), outline=c["edge"])
        d.rectangle((7, 3, 8, 12), fill=c["cyan_low"])
        d.rectangle((7, 5, 8, 10), fill=c["cyan"])
    elif name == "sensor":
        d.rectangle((0, 0, 15, 15), fill=c["graphite"])
        d.rectangle((1, 5, 14, 10), outline=c["edge"])
        d.rectangle((5, 6, 10, 9), fill=c["black"], outline=c["cyan_low"])
        d.rectangle((7, 7, 8, 8), fill=c["cyan"])
        for x in (3, 12):
            for y in (7, 8):
                d.point((x, y), fill=c["cyan_dim"])
    else:
        raise ValueError(name)
    buf = io.BytesIO()
    im.save(buf, format="PNG")
    return buf.getvalue()


elements: list[dict] = []


def face_uv(side: str, a: tuple[float, float, float],
            b: tuple[float, float, float]) -> list[float]:
    """Keep one screen texel square in world space on *every* model face.

    Previously each face used [0,0,16,16], squeezing the entire image
    horizontally on narrow copper poles and vertically on low bezels.
    Use an aspect-correct centered crop of the original 16px texture;
    never magnify a full icon non-uniformly to fit an arbitrary rectangle.
    """
    dx, dy, dz = (b[i] - a[i] for i in range(3))
    if side in ("north", "south"):
        width, height = dx, dy
    elif side in ("east", "west"):
        width, height = dz, dy
    else:
        width, height = dx, dz
    factor = min(16.0 / width, 16.0 / height)
    crop_w = width * factor
    crop_h = height * factor
    u = (16.0 - crop_w) * .5
    v = (16.0 - crop_h) * .5
    return [round(u, 4), round(v, 4),
            round(u + crop_w, 4), round(v + crop_h, 4)]


def cube(name: str, a: tuple[float, float, float], b: tuple[float, float, float],
         material: str, *, top: str | None = None,
         north: str | None = None, down: str | None = None,
         visible: tuple[str, ...] | None = None) -> None:
    assert name not in {e["name"] for e in elements}, name
    assert (0 <= a[0] < b[0] <= 16
            and 0 <= a[1] < b[1] <= 16
            and 0 <= a[2] < b[2] <= 16), name
    faces = visible or ("north", "south", "west", "east", "up", "down")
    face_material = {"north": north or material, "up": top or material,
                     "down": down or material}
    mapped = {side: {"texture": "#" + face_material.get(side, material),
                     "uv": face_uv(side, a, b)}
              for side in faces}
    elements.append({"name": name, "from": [round(v, 6) for v in a],
                     "to": [round(v, 6) for v in b], "faces": mapped})


# RESTORED ELABORATE CHARGING STATION (previous industrial design), BUT
# ONE battery slot: one pad and two electrodes, never two separate bays.
cube("one piece graphite chassis", (0, 0, 0), (16, 3, 16),
     "metal", north="chassis", top="metal")
cube("central battery charging pad", (4.4, 3, 2.5), (11.6, 3.35, 9.5),
     "metal", top="battery_pad")

# Only two internal raised guides, one on EACH side of the single battery.
# The outer alloy frame already provides all other structural detail.
for label, x0, x1 in (
    ("left dock", 3.6, 4.4), ("right dock", 11.6, 12.4),
):
    cube(label + " graphite guide", (x0, 3, 1.8),
         (x1, 4.2, 9.6), "metal", top="socket")
for label, x in (("left", 5.1), ("right", 10.45)):
    cube(label + " battery electrode", (x, 3.35, 8.5),
         (x + .45, 4.8, 8.95), "frame", top="frame")

# The battery is composited INTO the rear housing front texture.
# The top sensor icon is composited INTO the alloy roof texture.
cube("rear analyzer housing", (1, 3, 11.8), (15, 13.2, 16),
     "metal", north="monitor")
cube("upper rear alloy crown", (1, 13.2, 11.8), (15, 14.25, 16),
     "frame_trim", top="sensor")

for label, x0, x1 in (("left", 1.0, 1.8), ("right", 14.2, 15.0)):
    cube(label + " rear conductor", (x0, 3, 11.25),
         (x1, 13.2, 11.8), "frame")
for label, x0, x1 in (("left", .1, 1.5), ("right", 14.5, 15.9)):
    cube(label + " forward alloy column", (x0, 4, 1.1),
         (x1, 13, 1.9), "frame")
    cube(label + " lower alloy foot", (x0, 3, .9),
         (x1, 4, 2.1), "frame")
    cube(label + " upper alloy cap", (x0, 13, .9),
         (x1, 14.1, 2.1), "frame", top="frame_trim")

cube("upper front gantry beam", (1.5, 13.5, 1.0),
     (14.5, 14.1, 1.5), "frame_trim")
# Top rails touch the alloy rear crown at Z=11.8 (previous gap: 0.3).
for label, x0, x1 in (("left", .5, 1.5), ("right", 14.5, 15.5)):
    cube(label + " upper gantry rail", (x0, 13.5, 2.1),
         (x1, 14.1, 11.8), "frame_trim")

# Cutout sides, solid low roof, open front for the battery.
cube("left transparent side", (.90, 4.2, 2.1), (.99, 13.5, 11.1),
     "side_glass", visible=("east", "west"))
cube("right transparent side", (15.01, 4.2, 2.1),
     (15.10, 13.5, 11.1), "side_glass", visible=("east", "west"))
cube("solid graphite roof", (1.5, 13.5, 1.5),
     (14.5, 14.1, 11.8), "metal", top="roof")

# The front lightning emblem is already painted onto the base north face.
# Do not reintroduce a separate power-plaque/bolt cube.

# Remove fully hidden face when one adjacent solid completely covers it.
# Opposite side on shared plane must be solid, not a two-faced translucent pane.
AXES = {"west": (0, "from"), "east": (0, "to"),
        "down": (1, "from"), "up": (1, "to"),
        "north": (2, "from"), "south": (2, "to")}
OPPOSITE = {"west": "east", "east": "west", "down": "up",
            "up": "down", "north": "south", "south": "north"}
solid_parts = [e for e in elements if "glass" not in e["name"]]
snapshot = {e["name"]: tuple(e["faces"]) for e in elements}
for item in solid_parts:
    for direction in snapshot[item["name"]]:
        axis, edge = AXES[direction]
        plane = item[edge][axis]
        for other in solid_parts:
            if item is other or OPPOSITE[direction] not in snapshot[other["name"]]:
                continue
            other_plane = other["to" if edge == "from" else "from"][axis]
            if plane != other_plane:
                continue
            if all(other["from"][j] <= item["from"][j]
                   and other["to"][j] >= item["to"][j]
                   for j in range(3) if j != axis):
                item["faces"].pop(direction, None)
                break

DISPLAY = {
    "gui": {"rotation": [30, 225, 0],
            "translation": [0, -.5, 0], "scale": [.65, .65, .65]},
    "ground": {"scale": [.28, .28, .28], "translation": [0, 3, 0]},
    "fixed": {"rotation": [0, 180, 0], "scale": [.5, .5, .5]},
    "thirdperson_righthand": {"rotation": [75, 45, 0], "scale": [.35, .35, .35]},
    "firstperson_righthand": {"rotation": [0, 45, 0], "scale": [.4, .4, .4]},
}
MODEL_DATA = {
    "parent": "minecraft:block/block",
    "ambientocclusion": True,
    "render_type": "minecraft:cutout",
    "textures": {
        **{key: f"trading_cells:block/storm/{PREFIX}{key}" for key in MATERIALS},
        "particle": "trading_cells:block/storm/station_metal",
    },
    "elements": elements,
    "display": DISPLAY,
}


def paint_gui() -> bytes:
    # Both machines use one shared layout and palette.
    if __package__:
        from .energy_console_gui import paint_energy_console
    else:
        from energy_console_gui import paint_energy_console
    return paint_energy_console()


def write(path: Path, content: bytes):
    if CHECK:
        assert path.is_file() and resource_matches(path.name, path.read_bytes(), content), f"Missing or stale {path}"
    else:
        path.parent.mkdir(parents=True, exist_ok=True)
        if not path.exists() or not resource_matches(path.name, path.read_bytes(), content):
            path.write_bytes(content)


def generate():
    output = (json.dumps(MODEL_DATA, indent=2) + "\n").encode("utf-8")
    write(MODEL, output)
    for material in MATERIALS:
        write(TEXDIR / (PREFIX + material + ".png"), paint(material))
    write(GUI_BG, paint_gui())
    print("Storm charging station generated:", len(elements), "cuboids;",
          sum(len(e["faces"]) for e in elements), "faces;",
          len(MATERIALS), "16x16 textures; check=", CHECK)


if __name__ == "__main__":
    generate()
