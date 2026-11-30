#!/usr/bin/env python3
"""Generate a compact eight-cuboid laboratory essence analyzer for Minecraft.

This replaces the old enclosed three-chamber stabilizer with a compact,
solid benchtop instrument. The three inputs and the real completed core
from output slot 3 are drawn by EssenceStabilizerBlockEntityRenderer.
No gameplay data is changed.

Run: python tools/generate_essence_stabilizer_model.py
Verify: python tools/generate_essence_stabilizer_model.py --check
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
MODEL = ASSETS / "models/block/essence_stabilizer.json"
TEXTURES = ASSETS / "textures/block"
PREFIX = "essence_stabilizer_"
CHECK = "--check" in sys.argv

# The palette mirrors the other laboratory machines in TradingCells:
# charcoal/near black and cyan, with NO amber, purple, green, white or noise.
# Flat deterministic pixel art avoids uneven details from random dithering.
PALETTE = {
    "shell": (22, 25, 29),         # near-black chassis
    "deck": (31, 36, 41),          # matte graphite work surface
    "front": (18, 22, 27),         # dark front instrumentation
    "case": (38, 43, 49),          # carbon housing
    "display": (24, 32, 39),       # cyan-on-black LCD
    "sample_essence": (27, 37, 42),
    "sample_core": (24, 36, 44),
    "sample_reagent": (27, 35, 43),
    "sample_output": (29, 39, 47),
    "lens": (28, 38, 44),
}

# Four shades of cyan differentiated by intensity; all points remain visually
# within the same black-and-cyan machine family. Each channel is opaque.
ACCENTS = {
    "sample_essence": (48, 167, 190, 255),
    "sample_core": (72, 209, 232, 255),
    "sample_reagent": (41, 148, 183, 255),
    "sample_output": (107, 225, 244, 255),
}


def tint(rgb: tuple[int, int, int], offset: int) -> tuple[int, int, int, int]:
    return tuple(max(0, min(255, channel + offset)) for channel in rgb) + (255,)


def texture(name: str, seed: int) -> None:
    # seed is reserved for backwards-compatible deterministic invocation.
    # Every pixel is now structured, mirrored, and exactly repeatable.
    rgb = PALETTE[name]
    image = Image.new("RGBA", (16, 16), (*rgb, 255))
    pixels = image.load()
    for y in range(16):
        for x in range(16):
            border = min(x, 15-x, y, 15-y)
            offset = -8 if border == 0 else 5 if border == 1 else 0
            pixels[x, y] = tint(rgb, offset)
    d = ImageDraw.Draw(image)

    if name == "shell":
        d.rectangle((1, 1, 14, 14), outline=(47, 56, 64, 255))
        for x in (3, 12):
            for y in (3, 12):
                d.point((x, y), fill=(64, 76, 85, 255))

    elif name == "deck":
        # Recessed plate, four symmetric corner screws, no bright fake seams.
        d.rectangle((1, 1, 14, 14), outline=(57, 66, 75, 255))
        for x in (2, 13):
            for y in (2, 13):
                d.point((x, y), fill=(94, 112, 122, 255))

    elif name == "front":
        # A single 2D inset display and four uniformly cyan status squares.
        # Identical pairs are balanced around the X=7.5 pixel center.
        d.rectangle((1, 3, 14, 12), fill=(13, 20, 25, 255),
                    outline=(48, 80, 93, 255))
        d.line((3, 5, 12, 5), fill=(61, 161, 181, 255))
        for x in (2, 5, 9, 12):
            d.rectangle((x, 9, x+1, 10), fill=(68, 183, 206, 255))

    elif name == "case":
        d.rectangle((1, 1, 14, 14), outline=(63, 73, 83, 255))
        d.rectangle((3, 3, 12, 12), outline=(46, 54, 62, 255))

    elif name == "display":
        # Horizontal mirror symmetry for the instrument waveform and LEDs.
        d.rectangle((0, 0, 15, 15), fill=(29, 36, 43, 255))
        d.rectangle((1, 1, 14, 14), outline=(62, 87, 100, 255))
        d.rectangle((2, 3, 13, 10), fill=(10, 20, 25, 255),
                    outline=(45, 85, 100, 255))
        heights = (7, 7, 6, 5, 6, 6, 5, 6, 7, 7)
        for x, y in zip(range(3, 13), heights):
            d.point((x, y), fill=(77, 209, 230, 255))
        for x in (2, 5, 9, 12):
            d.rectangle((x, 12, x+1, 13), fill=(66, 179, 206, 255))

    elif name in ACCENTS:
        # Two exact concentric circles about (7.5,7.5), symmetrical in both
        # axes. Four paired cardinal marks replace the old asymmetric pixels.
        cyan = ACCENTS[name]
        darker = tint(cyan[:3], -63)
        d.rectangle((0, 0, 15, 15), fill=(28, 36, 42, 255))
        d.rectangle((1, 1, 14, 14), outline=(72, 93, 104, 255))
        d.ellipse((2, 2, 13, 13), fill=(13, 23, 30, 255), outline=cyan)
        d.ellipse((4, 4, 11, 11), outline=darker)
        if name == "sample_output":
            d.rectangle((6, 6, 9, 9), outline=cyan)
            d.rectangle((7, 7, 8, 8), fill=cyan)
        else:
            d.rectangle((7, 7, 8, 8), fill=darker)
        for x in (7, 8):
            for y in (2, 13):
                d.point((x, y), fill=cyan)
        for y in (7, 8):
            for x in (2, 13):
                d.point((x, y), fill=cyan)

    elif name == "lens":
        d.rectangle((0, 0, 15, 15), fill=(30, 39, 45, 255))
        d.ellipse((2, 2, 13, 13), fill=(13, 24, 29, 255),
                  outline=(80, 168, 187, 255))
        d.ellipse((5, 5, 10, 10), fill=(34, 79, 89, 255),
                  outline=(65, 183, 208, 255))
        d.rectangle((7, 7, 8, 8), fill=(121, 232, 244, 255))

    else:
        raise ValueError(f"Unknown stabilizer material: {name}")

    destination = TEXTURES / (PREFIX + name + ".png")
    buffer = io.BytesIO()
    image.save(buffer, format="PNG")
    raw = buffer.getvalue()
    if CHECK:
        assert destination.is_file() and resource_matches(destination.name, destination.read_bytes(), raw), (
            f"Generated texture is missing or stale: {destination}")
    else:
        destination.parent.mkdir(parents=True, exist_ok=True)
        if not destination.exists() or not resource_matches(destination.name, destination.read_bytes(), raw):
            destination.write_bytes(raw)


elements: list[dict] = []


def cube(name: str, xyz0: tuple[float, float, float],
         xyz1: tuple[float, float, float], material: str,
         *, omit: tuple[str, ...] = (),
         surfaces: dict[str, str] | None = None) -> None:
    """One solid, axis-aligned, non-intersecting piece.

    'omit' skips fully enclosed contact faces. Small sample circles and
    instrument graphics use full UV on ONE face of an existing piece.
    """
    faces = ("north", "south", "east", "west", "up", "down")
    assert name not in {e["name"] for e in elements}
    assert material in PALETTE
    assert all(0 <= a < b <= 16 for a, b in zip(xyz0, xyz1)), name
    surfaces = surfaces or {}
    assert set(omit).issubset(faces)
    assert set(surfaces).issubset(faces)
    assert set(surfaces.values()).issubset(PALETTE)
    element_faces = {
        side: {
            "texture": "#" + surfaces.get(side, material),
            **({"uv": [0, 0, 16, 16]} if side in surfaces else {}),
        }
        for side in faces if side not in omit
    }
    elements.append({
        "name": name,
        "from": list(xyz0),
        "to": list(xyz1),
        "faces": element_faces,
    })


# North is the open workbench front (z=0). Three input ItemStacks use
# x=4/8/12, z=6.25/8.65/6.25; output slot 3 uses x=8, z=3.85.
# Each preview stays fixed and only shows the actual synchronized item.
# The single chassis includes both the inside surface and the block underside.
cube("laboratory chassis", (0, 0, 0), (16, 3.5, 16), "shell",
     surfaces={"up": "deck", "north": "front"})

for label, xa, xb, za, zb, marking in (
    ("essence sample socket", 2.4, 5.6, 4.65, 7.85, "sample_essence"),
    ("amethyst sample socket", 6.4, 9.6, 7.05, 10.25, "sample_core"),
    ("reagent sample socket", 10.4, 13.6, 4.65, 7.85, "sample_reagent"),
    # The output is a separate forward tray, centered nearer the player.
    ("finished core output tray", 6.4, 9.6, 2.25, 5.45, "sample_output"),
):
    cube(label, (xa, 3.5, za), (xb, 3.9, zb), "case",
         omit=("down",), surfaces={"up": marking})

# A single rear scientific instrument housing replaces all bars and glass.
cube("rear analyzer module", (1.1, 3.5, 10.5), (14.9, 11.8, 16),
     "case", omit=("down",), surfaces={"north": "display"})

# One compact optical sensor, tethered to the rear analyzer, not an arcane
# emitter and not a full-width top frame. The lens is printed below the head.
cube("sensor support", (7.55, 11.8, 10.5), (8.45, 13.6, 11.4),
     "case", omit=("down",))
cube("sample sensor head", (6.9, 13.05, 7.7), (9.1, 13.6, 10.5),
     "case", surfaces={"down": "lens"})

assert len(elements) == 8
assert sum(len(e["faces"]) for e in elements) <= 45

model = {
    "parent": "minecraft:block/block",
    "ambientocclusion": False,
    # All ten textures are opaque; omitting render_type uses solid rendering.
    "textures": {
        **{name: f"trading_cells:block/{PREFIX}{name}" for name in PALETTE},
        "particle": f"trading_cells:block/{PREFIX}shell",
    },
    "elements": elements,
    "display": {
        "gui": {"rotation": [30, 225, 0], "scale": [0.625, 0.625, 0.625]},
        "ground": {"scale": [0.25, 0.25, 0.25], "translation": [0, 3, 0]},
        "fixed": {"rotation": [0, 180, 0], "scale": [0.5, 0.5, 0.5]},
        "thirdperson_righthand": {"rotation": [75, 45, 0],
                                   "scale": [0.35, 0.35, 0.35]},
        "firstperson_righthand": {"rotation": [0, 45, 0],
                                   "scale": [0.4, 0.4, 0.4]},
    },
}

json_bytes = (json.dumps(model, indent=2) + "\n").encode("utf-8")
if CHECK:
    assert MODEL.is_file() and MODEL.read_bytes() == json_bytes, f"Stale model: {MODEL}"
else:
    MODEL.parent.mkdir(parents=True, exist_ok=True)
    if not MODEL.exists() or MODEL.read_bytes() != json_bytes:
        MODEL.write_bytes(json_bytes)
for index, name in enumerate(PALETTE):
    texture(name, seed=1000 + index * 97)
print(f"Laboratory stabilizer verified: {len(elements)} cuboids; "
      f"{sum(len(e['faces']) for e in elements)} faces; "
      f"{len(PALETTE)} opaque 16x16 textures; check={CHECK}")
