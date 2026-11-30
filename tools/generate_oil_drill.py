#!/usr/bin/env python3
"""Static drill artwork and selection geometry from one bounded model."""
import argparse
import json
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "src/main/resources/assets/trading_cells"
JAVA = ROOT / "src/main/java/com/cosmocraft/trading_cells/feature/energy/adapters/minecraft/OilDrillGeometry.java"

# North-facing, non-overlapping solid cuboids; all pipe ports touch block boundaries.
PARTS = [
    ("left base rail", (0,0,0), (3,2,16), "steel"),
    ("right base rail", (13,0,0), (16,2,16), "steel"),
    ("front base rail", (3,0,0), (13,2,3), "steel"),
    ("rear base rail", (3,0,13), (13,2,16), "steel"),
    ("left bearing", (3,2,4), (4,5,12), "motor"),
    ("right bearing", (12,2,4), (13,5,12), "motor"),
    ("front bearing", (4,2,3), (12,5,4), "cutting"),
    ("rear bearing", (4,2,12), (12,5,13), "cutting"),
    ("control pedestal", (4,2,1), (12,9,3), "steel"),
    ("control panel", (5,4,0), (11,8,1), "steel"),
    ("left oil conduit", (3,2,13), (6,4,16), "oil"),
    ("right oil conduit", (10,2,13), (13,4,16), "oil"),
]
FACES = {"west":(0,0), "east":(0,1), "down":(1,0), "up":(1,1),
         "north":(2,0), "south":(2,1)}
PORTS = {}
TEXTURES = {"steel":"drill_side", "motor":"drill_top", "cutting":"drill_bottom",
            "console":"drill_front", "oil":"drill_oil", "port":"drill_port"}

def covered(part, face):
    _, lo, hi, _ = part
    axis, positive = FACES[face]
    plane = (hi if positive else lo)[axis]
    for other in PARTS:
        if other == part:
            continue
        _, a,b,_ = other
        if (a if positive else b)[axis] == plane and all(
                a[i] <= lo[i] and b[i] >= hi[i] for i in range(3) if i != axis):
            return True
    return False

def model():
    elements = []
    for part in PARTS:
        name, lo, hi, material = part
        faces = {}
        for face, (axis, positive) in FACES.items():
            if covered(part, face):
                continue
            special = ("port" if PORTS.get(name) == face else
                       "console" if name == "control panel" and face == "north" else None)
            data = {"texture":"#" + (special or material)}
            if special:
                data["uv"] = [0,0,16,16]
            if (hi if positive else lo)[axis] == (16 if positive else 0):
                data["cullface"] = face
            faces[face] = data
        elements.append({"name":name,"from":lo,"to":hi,"faces":faces})
    textures = {key:"trading_cells:block/oil/"+value for key,value in TEXTURES.items()}
    return {"parent":"minecraft:block/block","textures":{"particle":textures["steel"],**textures},
            "elements":elements}

def sprite(material):
    palettes = {
        "steel":("#43515b","#26313a","#8b9ba5","#52616b"),
        "motor":("#303c46","#1c262f","#6f8593","#455b68"),
        "cutting":("#71838e","#34434e","#bdcbd3","#556773"),
        "console":("#28343d","#121d24","#8b9ba5","#435864"),
        "oil":("#4d3326","#251b17","#986c46","#6c4932"),
        "port":("#46535d","#202c35","#a0b0b9","#627580"),
    }
    base,dark,light,mid = palettes[material]
    im = Image.new("RGBA",(16,16),base)
    d = ImageDraw.Draw(im)
    # Subtle material grain without large flat logos on the structural parts.
    for y in range(16):
        for x in range(16):
            if (x*7+y*11)%19 == 0:
                d.point((x,y),fill=mid)
    if material == "motor":
        for y in (2,5,8,11,14):
            d.line((0,y,15,y),fill=dark)
            d.line((0,y+1,15,y+1),fill=mid)
    elif material == "cutting":
        for y in range(0,16,4):
            d.line((0,y,15,y),fill=light)
            d.line((0,y+1,15,y+1),fill=dark)
    elif material == "oil":
        d.rectangle((0,0,15,15),fill=dark)
        d.rectangle((2,0,13,15),fill=base)
        d.line((3,0,3,15),fill=light)
        for y in (1,13):
            d.rectangle((0,y,15,y+1),fill=mid)
    elif material == "port":
        d.rectangle((0,0,15,15),outline=dark,width=2)
        d.polygon([(5,2),(10,2),(13,5),(13,10),(10,13),(5,13),(2,10),(2,5)],
                  fill=mid,outline=light)
        d.rectangle((5,5,10,10),fill="#211813",outline=dark)
        d.line((6,6,9,6),fill="#a67c58")
    elif material == "console":
        d.rectangle((0,0,15,15),outline=light)
        d.rectangle((2,3,10,12),fill=dark,outline=mid)
        d.line([(3,9),(5,6),(7,9),(9,5)],fill="#75d7de",width=1)
        d.rectangle((12,3,13,5),fill="#7bdce4")
        d.rectangle((12,9,13,11),fill="#b17b4c")
    else:
        for y in (0,8):
            d.line((0,y,15,y),fill=light)
            d.line((0,y+1,15,y+1),fill=dark)
    return im

def geometry():
    lines = ["package com.cosmocraft.trading_cells.feature.energy.adapters.minecraft;",
             "", "import java.util.EnumMap;", "import java.util.Map;",
             "import net.minecraft.core.Direction;", "import net.minecraft.world.level.block.Block;",
             "import net.minecraft.world.phys.shapes.Shapes;", "import net.minecraft.world.phys.shapes.VoxelShape;",
             "", "/** Generated by tools/generate_oil_drill.py; static directional selection and occlusion. */",
             "final class OilDrillGeometry {", "    private static final Map<Direction, VoxelShape> SHAPES = build();",
             "    private OilDrillGeometry() {}", "    static VoxelShape shape(Direction direction) { return SHAPES.get(direction); }",
             "", "    private static Map<Direction, VoxelShape> build() {", "        int[][] boxes = {"]
    for name,lo,hi,_ in PARTS:
        lines.append("                {"+", ".join(map(str,lo+hi))+"}, // "+name)
    lines += ["        };", "        var shapes = new EnumMap<Direction, VoxelShape>(Direction.class);",
              "        for (Direction facing : Direction.Plane.HORIZONTAL) {",
              "            VoxelShape shape = Shapes.empty();", "            for (int[] b : boxes) {",
              "                int x0=b[0], y0=b[1], z0=b[2], x1=b[3], y1=b[4], z1=b[5];",
              "                VoxelShape part = switch (facing) {",
              "                    case EAST -> Block.box(16-z1,y0,x0,16-z0,y1,x1);",
              "                    case SOUTH -> Block.box(16-x1,y0,16-z1,16-x0,y1,16-z0);",
              "                    case WEST -> Block.box(z0,y0,16-x1,z1,y1,16-x0);",
              "                    default -> Block.box(x0,y0,z0,x1,y1,z1);",
              "                };", "                shape = Shapes.or(shape, part);", "            }",
              "            shapes.put(facing, shape.optimize());", "        }", "        return Map.copyOf(shapes);",
              "    }", "}", ""]
    return "\n".join(lines)

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--check", action="store_true")
    check = parser.parse_args().check
    for path,content in [(ASSETS/"models/block/oil_drill.json",json.dumps(model(),indent=2)+"\n"),
                         (JAVA,geometry())]:
        if check:
            assert path.read_bytes()==content.encode("utf8"), path
        else:
            path.write_bytes(content.encode("utf8"))
    for material,name in TEXTURES.items():
        path=ASSETS/"textures/block/oil"/(name+".png")
        im=sprite(material)
        if check:
            with Image.open(path) as actual:
                assert actual.size==im.size and actual.convert("RGBA").tobytes()==im.tobytes(),path
        else:
            im.save(path)
    print(f"Oil drill: {len(PARTS)} boxes, {sum(len(e['faces']) for e in model()['elements'])} faces, {len(TEXTURES)} textures")

if __name__ == "__main__":
    main()
