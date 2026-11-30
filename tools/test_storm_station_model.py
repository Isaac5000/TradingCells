#!/usr/bin/env python3
"""Contracts for the one-battery NeoForge-FE storm_station conversion."""
from __future__ import annotations

import json
import math
import re
import unittest
from pathlib import Path
from PIL import Image, ImageOps

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "src/main/resources/assets/trading_cells"
MODEL = ASSETS / "models/block/storm_station.json"
BLOCKSTATE = ASSETS / "blockstates/storm_station.json"
ITEM = ASSETS / "items/storm_station.json"
TEXTURES = ASSETS / "textures/block/storm"
GUI = ASSETS / "textures/gui/container/storm_station/background.png"
SRC = ROOT / "src/main/java/com/cosmocraft/trading_cells"
BLOCK = SRC / "feature/energy/adapters/minecraft/StormStationBlock.java"
BE = SRC / "feature/energy/adapters/minecraft/StormStationBlockEntity.java"
RENDERER = SRC / "feature/energy/adapters/output/client/StormStationBlockEntityRenderer.java"
SCREEN = SRC / "feature/energy/adapters/output/client/StormStationScreen.java"
MENU = SRC / "feature/energy/adapters/minecraft/StormStationMenu.java"
REG = SRC / "feature/energy/adapters/bootstrap/EnergyPlugin.java"
RES_GENERATOR = ROOT / "tools/generate_storm_resources.py"
GAME_TEST = ROOT / "src/gameTest/java/com/cosmocraft/trading_cells/gametest/feature/combat/StormGameTests.java"


class StormStationVisualTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.model = json.loads(MODEL.read_text(encoding="utf-8"))
        cls.parts = {e["name"]: e for e in cls.model["elements"]}

    def test_existing_id_and_cardinal_orientations_remain_compatible(self):
        self.assertEqual(self.model["parent"], "minecraft:block/block")
        self.assertEqual(json.loads(ITEM.read_text(encoding="utf-8"))["model"]["model"],
                         "trading_cells:block/storm_station")
        states = json.loads(BLOCKSTATE.read_text(encoding="utf-8"))["variants"]
        self.assertEqual(set(states), {"facing="+d for d in
                         ("north", "east", "south", "west")})
        for name, rot in (("north", 0), ("east", 90),
                          ("south", 180), ("west", 270)):
            self.assertEqual(states["facing="+name]["y"], rot)
        self.assertEqual(self.model["display"]["gui"]["rotation"], [30, 225, 0])

    def test_restored_complex_station_face_budget(self):
        self.assertEqual(len(self.parts), len(self.model["elements"]))
        self.assertEqual(len(self.parts), 22)
        self.assertLessEqual(sum(len(p["faces"]) for p in self.parts.values()), 96)
        self.assertEqual(self.model["render_type"], "minecraft:cutout")
        self.assertTrue(self.model["ambientocclusion"])
        for part in self.parts.values():
            with self.subTest(part=part["name"]):
                self.assertTrue(part["faces"])
                for lo, hi in zip(part["from"], part["to"]):
                    self.assertGreaterEqual(lo, 0)
                    self.assertLessEqual(hi, 16)
                    self.assertLess(lo, hi)
                for face, data in part["faces"].items():
                    self.assertIn(face, ("north", "south", "east", "west", "up", "down"))
                    uv=data["uv"]
                    self.assertEqual(len(uv),4)
                    u0,v0,u1,v1=uv
                    self.assertTrue(0 <= u0 < u1 <= 16,(part["name"],face,uv))
                    self.assertTrue(0 <= v0 < v1 <= 16,(part["name"],face,uv))
                    sizes=[b-a for a,b in zip(part["from"],part["to"])]
                    if face in ("north","south"):
                        width,height=sizes[0],sizes[1]
                    elif face in ("east","west"):
                        width,height=sizes[2],sizes[1]
                    else:
                        width,height=sizes[0],sizes[2]
                    self.assertAlmostEqual((u1-u0)/width,(v1-v0)/height,
                                           delta=0.003,
                                           msg=f"UV stretching: {part['name']}/{face} {uv}")
                    self.assertAlmostEqual(u0+u1,16,delta=.0002)
                    self.assertAlmostEqual(v0+v1,16,delta=.0002)
                    self.assertIn(data["texture"][1:], self.model["textures"])

    def test_restored_rich_frame_but_one_centered_battery_dock(self):
        self.assertEqual(self.parts["one piece graphite chassis"]["from"],
                         [0, 0, 0])
        self.assertEqual(self.parts["one piece graphite chassis"]["to"],
                         [16, 3, 16])
        pad = self.parts["central battery charging pad"]
        self.assertEqual(pad["from"], [4.4, 3, 2.5])
        self.assertEqual(pad["to"], [11.6, 3.35, 9.5])
        self.assertEqual(pad["faces"]["up"]["texture"], "#battery_pad")
        self.assertEqual((pad["from"][0]+pad["to"][0])/2, 8)
        self.assertEqual((pad["from"][2]+pad["to"][2])/2, 6)
        self.assertEqual(
            len([k for k in self.parts if "charging pad" in k]), 1)
        self.assertFalse(any("storm shard" in k for k in self.parts))
        self.assertFalse(any("second battery" in k for k in self.parts))

        # Recovered industrial rig: outer frame, both rails and raised sensor.
        for part in (
            "rear analyzer housing",
            "upper rear alloy crown",
            "left rear conductor", "right rear conductor",
            "left forward alloy column", "right forward alloy column",
            "left lower alloy foot", "right lower alloy foot",
            "left upper alloy cap", "right upper alloy cap",
            "upper front gantry beam",
            "left upper gantry rail", "right upper gantry rail",
            "left transparent side", "right transparent side",
            "solid graphite roof",
            "left battery electrode", "right battery electrode",
        ):
            with self.subTest(part=part):
                self.assertIn(part, self.parts)

        self.assertEqual(self.parts["rear analyzer housing"]["faces"]["north"]["texture"],
                         "#monitor")
        self.assertEqual(self.parts["upper rear alloy crown"]["faces"]["up"]["texture"],
                         "#sensor")
        self.assertEqual(self.parts["one piece graphite chassis"]["faces"]["north"]["texture"],
                         "#chassis")
        # No separate decal boxes covering the underlying machine textures.
        self.assertNotIn("front facing LCD display", self.parts)
        self.assertNotIn("front copper power plaque", self.parts)
        self.assertNotIn("upper optic mount", self.parts)
        self.assertEqual(self.parts["upper front gantry beam"]["faces"]["north"]["texture"],
                         "#frame_trim")
        self.assertNotIn("front glass", self.parts)

        guides = [k for k in self.parts if k.endswith("graphite guide")]
        self.assertEqual(set(guides), {
            "left dock graphite guide", "right dock graphite guide"
        })
        self.assertEqual(len(guides), 2)
        self.assertNotIn("left outer graphite guide", self.parts)
        self.assertNotIn("right outer graphite guide", self.parts)
        for name in ("left battery electrode", "right battery electrode"):
            electrode = self.parts[name]
            self.assertEqual(electrode["from"][1], pad["to"][1])
            self.assertGreater(electrode["to"][1], pad["to"][1])

    def test_both_upper_rails_connect_front_caps_to_rear_crown(self):
        crown=self.parts["upper rear alloy crown"]
        self.assertEqual(crown["from"][2],11.8)
        for side in ("left","right"):
            with self.subTest(side=side):
                rail=self.parts[side+" upper gantry rail"]
                cap=self.parts[side+" upper alloy cap"]
                self.assertEqual(rail["to"][2],crown["from"][2])
                self.assertEqual(rail["from"][2],cap["to"][2])
                self.assertGreater(min(rail["to"][0],crown["to"][0])
                                   - max(rail["from"][0],crown["from"][0]),0)
                self.assertGreater(min(rail["to"][1],crown["to"][1])
                                   - max(rail["from"][1],crown["from"][1]),0)
                self.assertIn(rail["faces"]["up"]["texture"],
                              ("#frame","#frame_trim"))

    def test_cyberpunk_frames_use_graphite_with_restrained_neon(self):
        for name in ("upper front gantry beam", "left upper gantry rail",
                     "right upper gantry rail", "left forward alloy column",
                     "right forward alloy column", "left lower alloy foot",
                     "right lower alloy foot", "left upper alloy cap",
                     "right upper alloy cap", "left rear conductor",
                     "right rear conductor"):
            for face in self.parts[name]["faces"].values():
                self.assertIn(face["texture"], {"#frame", "#frame_trim"})
        for name in ("frame", "frame_trim"):
            with Image.open(TEXTURES/f"station_{name}.png") as img:
                pixels=list(img.get_flattened_data())
                self.assertTrue(all(a == 255 and r <= g <= b for r,g,b,a in pixels))
                self.assertGreater(sum(r < g < b and b < 130
                                       for r,g,b,a in pixels), 128)
        with Image.open(TEXTURES/"station_frame.png") as img:
            self.assertEqual(img.getpixel((7,7)), (43,217,232,255))
        with Image.open(TEXTURES/"station_frame_trim.png") as img:
            self.assertEqual(img.getpixel((7,7)), (21,69,88,255))
        roof=self.parts["solid graphite roof"]
        self.assertEqual(roof["faces"]["up"]["texture"], "#roof")
        self.assertEqual(roof["from"][2], self.parts["upper front gantry beam"]["to"][2])
        self.assertEqual(roof["to"][2], self.parts["upper rear alloy crown"]["from"][2])
        for side in ("left","right"):
            self.assertAlmostEqual(self.parts[side+" forward alloy column"]["to"][0] -
                                   self.parts[side+" forward alloy column"]["from"][0],1.4)

    def test_decal_symmetry_about_exact_texture_center(self):
        # Explicit pixel-by-pixel bilateral symmetry, not approximate
        # visual centering of irregular glyphs.
        # A standard right-terminal battery is intentionally asymmetric.
        for name in ("chassis","battery_pad","sensor"):
            with self.subTest(name=name):
                with Image.open(TEXTURES/f"station_{name}.png") as img:
                    self.assertEqual(img.tobytes(), ImageOps.mirror(img).tobytes(),
                                     name+" is not left/right symmetrical")
                    if name in ("battery_pad","sensor"):
                        self.assertEqual(img.tobytes(), ImageOps.flip(img).tobytes(),
                                         name+" is not top/bottom symmetrical")
        # The front emblem is entirely contained within the actually
        # visible UV row band (6.5 ... 9.5), and centered across X.
        with Image.open(TEXTURES/"station_chassis.png") as img:
            for y in (7,8,9):
                self.assertEqual(img.getpixel((7,y)),img.getpixel((8,y)))
                self.assertEqual(img.getpixel((6,y)),img.getpixel((9,y)))
            self.assertEqual(img.getpixel((6,7)),(43,217,232,255))
            self.assertEqual(img.getpixel((5,8)),(43,217,232,255))
        with Image.open(TEXTURES/"station_monitor.png") as img:
            self.assertEqual(img.getpixel((3,5)),img.getpixel((11,5)))
            self.assertEqual(img.getpixel((5,7)),img.getpixel((9,7)))
            self.assertNotEqual(img.getpixel((12,7)),img.getpixel((2,7)))
        with Image.open(TEXTURES/"station_sensor.png") as img:
            self.assertEqual(img.getpixel((7,7)),img.getpixel((8,8)))

    def test_monitor_shows_recognizable_horizontal_battery_with_right_terminal(self):
        with Image.open(TEXTURES/"station_monitor.png") as img:
            metal=(43,217,232,255)
            cyan=(43,217,232,255)
            black=(12,17,25,255)
            # Closed casing, taller than the small protruding + terminal.
            for x in range(3,12):
                for y in (5,10):
                    self.assertEqual(img.getpixel((x,y)),metal,(x,y))
            for y in range(5,11):
                for x in (3,11):
                    self.assertEqual(img.getpixel((x,y)),metal,(x,y))
            for x in range(4,11):
                for y in (6,9):
                    expected=cyan if x in (5,7,9) and y==7 else black
                    self.assertEqual(img.getpixel((x,y)),expected,(x,y))
            for x in (5,7,9):
                for y in (7,8):
                    self.assertEqual(img.getpixel((x,y)),cyan,(x,y))
            gray=(83,97,119,255)
            for y in (7,8):
                self.assertEqual(img.getpixel((12,y)),metal,(12,y))
                self.assertEqual(img.getpixel((13,y)),gray,(13,y))
                # Gray bezel remains continuous above and below the terminal.
                self.assertEqual(img.getpixel((13,y-1)),gray,(13,y-1))
                self.assertEqual(img.getpixel((13,y+1)),gray,(13,y+1))
            # This asymmetry is semantic: the battery terminal is on the right.
            self.assertNotEqual(img.getpixel((12,7)),img.getpixel((2,7)))
            # No separate overlay panel or second layer.
        self.assertEqual(
            self.parts["rear analyzer housing"]["faces"]["north"]["texture"],
            "#monitor")
        self.assertNotIn("front facing LCD display",self.parts)

    def test_one_actual_battery_rendered_in_the_well_not_hovering(self):
        source=RENDERER.read_text(encoding="utf-8")
        pad=self.parts["central battery charging pad"]
        self.assertIn("INPUT_COUNT = 1",source)
        self.assertIn("station.getItem(1)",source)
        self.assertNotIn("station.getItem(0)",source)
        self.assertIn("ITEM_X = 0.5F",source)
        self.assertIn("ITEM_Z = 0.375F",source)
        m=re.search(r"ITEM_Y\s*=\s*([\d.]+)F",source)
        self.assertIsNotNone(m)
        y=float(m.group(1))
        # Check the real item's model bounds and FIXED display transform,
        # rather than assuming the item fills an entire unit cube.
        model=json.loads((ASSETS/"models/item/storm/voltaic_capacitor.json").read_text(encoding="utf-8"))
        fixed=model["display"]["fixed"]
        self.assertEqual(fixed["rotation"], [0,90,0])
        self.assertEqual(fixed.get("translation",[0,0,0]),[0,0,0])
        scale=float(re.search(r"ITEM_SCALE\s*=\s*([\d.]+)F",source).group(1))
        factor=scale*fixed["scale"][1]
        lo=min(e["from"][1] for e in model["elements"])
        hi=max(e["to"][1] for e in model["elements"])
        foot=y*16+(lo-8)*factor
        top=y*16+(hi-8)*factor
        self.assertAlmostEqual(foot,pad["to"][1],delta=.001)
        self.assertGreater(top-foot,4)
        self.assertLess(top,self.parts["solid graphite roof"]["from"][1])
        for axis,center in ((0,8),(2,6)):
            half=max(abs(e[k][axis]-8) for e in model["elements"] for k in ("from","to"))*factor
            self.assertGreater(center-half,pad["from"][axis])
            self.assertLess(center+half,pad["to"][axis])
        self.assertNotIn("Axis.XP.rotationDegrees",source)
        self.assertNotIn("Axis.ZP.rotationDegrees",source)
        self.assertIn("ItemDisplayContext.FIXED",source)
        self.assertIn("state.items[slot].clear()",source)

    def test_no_solid_overlaps_or_coplanar_exterior_z_fighting(self):
        parts = list(self.parts.values())
        conflicts = []
        for i, a in enumerate(parts):
            for b in parts[i+1:]:
                overlap = [min(a["to"][k],b["to"][k])-
                           max(a["from"][k],b["from"][k]) for k in range(3)]
                if min(overlap) > 1e-6:
                    conflicts.append((a["name"],b["name"],overlap))
        self.assertEqual(conflicts, [])
        axes = {"west": (0,0), "east": (0,1), "down": (1,0),
                "up": (1,1), "north": (2,0), "south": (2,1)}
        planes = {}
        for part in parts:
            for side in part["faces"]:
                axis, high = axes[side]
                loc = part["to" if high else "from"][axis]
                q = [j for j in range(3) if j != axis]
                rect = (part["from"][q[0]],part["to"][q[0]],
                        part["from"][q[1]],part["to"][q[1]])
                planes.setdefault((axis,high,loc), []).append((part["name"],rect))
        conflicts = []
        for plane, entries in planes.items():
            for idx, (n1,a) in enumerate(entries):
                for n2,b in entries[idx+1:]:
                    if min(a[1],b[1])>max(a[0],b[0])+1e-6 and \
                       min(a[3],b[3])>max(a[2],b[2])+1e-6:
                        conflicts.append((plane,n1,n2))
        self.assertEqual(conflicts, [])

    def test_ten_16x16_textures_and_cutout_glass(self):
        expected={"chassis", "metal", "frame", "frame_trim",
                  "battery_pad", "monitor",
                  "side_glass", "roof", "socket", "sensor"}
        self.assertEqual(set(self.model["textures"])-{"particle"}, expected)
        used={face["texture"][1:] for e in self.parts.values()
              for face in e["faces"].values()}
        self.assertEqual(used, expected)
        for name, resource in self.model["textures"].items():
            if name=="particle":
                continue
            file=TEXTURES/(resource.rsplit("/",1)[-1]+".png")
            self.assertTrue(file.is_file(), file)
            with Image.open(file) as img:
                self.assertEqual(img.size,(16,16))
                self.assertEqual(img.mode,"RGBA")
                self.assertTrue(all(a == 0 or r <= g <= b
                                    for r,g,b,a in img.get_flattened_data()),
                                name+" contains a non-graphite/cyan accent")
                alpha=img.getchannel("A")
                self.assertTrue(set(alpha.get_flattened_data()).issubset({0,255}))
                if name == "side_glass":
                    self.assertEqual(img.getpixel((8,8))[3], 0)
                else:
                    self.assertEqual(alpha.getextrema(),(255,255))
        with Image.open(GUI) as img:
            self.assertEqual(img.size,(216,180))

    def test_twenty_exact_frame_selection_boxes_full_collision_eight_shadows(self):
        source=BLOCK.read_text(encoding="utf-8")
        def boxes(name):
            match=re.search(r"\b" + name + r"\s*=\s*\{(.*?)\};",
                            source,re.DOTALL)
            self.assertIsNotNone(match,name)
            rows=re.findall(r"\{([^{}]+)\}",match.group(1))
            return [tuple(float(x.strip().removesuffix("D")) for x in row.split(","))
                    for row in rows]
        outline=boxes("HITBOX_PART_BOXES")
        shadows=boxes("LIGHT_PART_BOXES")
        # Selection geometry must be the actual 3D SOLID frame, not
        # approximated 0.9px posts. Glass stays non-solid.
        solid_parts=[p for p in self.model["elements"]
                     if "glass" not in p["name"]
                     and "transparent" not in p["name"]]
        expected=[tuple(p["from"]+p["to"]) for p in solid_parts]
        self.assertEqual(len(expected),20)
        self.assertEqual(len(outline),20)
        self.assertEqual(sorted(outline),sorted(expected))
        roof=self.parts["solid graphite roof"]
        self.assertIn(tuple(roof["from"]+roof["to"]),shadows)
        self.assertEqual(roof["from"][1],13.5)
        self.assertEqual(roof["to"][1],14.1)

        self.assertEqual(len(shadows),8)
        self.assertLessEqual(max(b[4] for b in outline),16)
        self.assertAlmostEqual(max(b[4] for b in outline),14.25)
        self.assertEqual(min(b[1] for b in outline),0)
        self.assertIn("private static final VoxelShape FULL_COLLISION = Shapes.block()",source)
        self.assertIn("return FULL_COLLISION;",source)
        self.assertIn("return shapeFor(state);",source)
        self.assertIn("getOcclusionShape(",source)
        self.assertIn("getCollisionShape(",source)
        factory=(ROOT/"src/main/java/com/cosmocraft/trading_cells/platform/neoforge/"
                 "machine/MachineBlockProperties.java").read_text(encoding="utf-8")
        registry=(SRC/"feature/energy/adapters/output/"
                  "EnergyRegistrationAdapter.java").read_text(encoding="utf-8")
        self.assertIn("public static BlockBehaviour.Properties villagerShadowed(",factory)
        self.assertIn('MachineBlockProperties.villagerShadowed("storm_station")',registry)
        self.assertNotIn('MachineBlockProperties.villager("storm_station")',registry)
        self.assertIn("Arrays.copyOfRange(parts, 1, parts.length)).optimize()",source)
        for direction in ("NORTH","EAST","SOUTH","WEST"):
            self.assertIn("SHAPE_"+direction,source)
            self.assertIn("LIGHT_"+direction,source)
        # Detailed selection is open above the charger seat, but
        # full-cube collision is unconditional: no possible walk-through.
        for x in (5,8,11):
            for z in (4,7):
                self.assertFalse(any(
                    b[0]<x<b[3] and b[1]<11<b[4] and b[2]<z<b[5]
                    for b in outline),(x,z))
                self.assertFalse(any(
                    b[0]<x<b[3] and b[1]<11<b[4] and b[2]<z<b[5]
                    for b in shadows),(x,z))

    def test_all_emblems_are_painted_into_underlying_solid_faces(self):
        # Each emblem belongs to the physical material face beneath it:
        # housing battery, front-foot lightning, and crown sensor.
        rear=self.parts["rear analyzer housing"]
        chassis=self.parts["one piece graphite chassis"]
        crown=self.parts["upper rear alloy crown"]
        self.assertEqual(rear["faces"]["north"]["texture"],"#monitor")
        self.assertEqual(chassis["faces"]["north"]["texture"],"#chassis")
        self.assertEqual(crown["faces"]["up"]["texture"],"#sensor")
        self.assertNotIn("front facing LCD display",self.parts)
        self.assertNotIn("front copper power plaque",self.parts)
        self.assertNotIn("upper optic mount",self.parts)
        self.assertAlmostEqual(rear["faces"]["north"]["uv"][2]-
                               rear["faces"]["north"]["uv"][0],16,delta=.0002)
        self.assertAlmostEqual(rear["faces"]["north"]["uv"][3]-
                               rear["faces"]["north"]["uv"][1],16*10.2/14,
                               delta=.001)
        self.assertEqual(chassis["faces"]["north"]["uv"],[0.0,6.5,16.0,9.5])
        top=crown["faces"]["up"]["uv"]
        self.assertAlmostEqual(top[3]-top[1],16*4.2/14,delta=.001)
        self.assertLessEqual(max(p["to"][1] for p in self.parts.values()),14.25)

        # Confirm expected symbols exist INSIDE their visible UV crops.
        with Image.open(TEXTURES/"station_chassis.png") as img:
            self.assertEqual(img.getpixel((9,7)),(43,217,232,255))
            self.assertEqual(img.getpixel((9,8)),(43,217,232,255))
        with Image.open(TEXTURES/"station_monitor.png") as img:
            self.assertEqual(img.getpixel((5,7)),(43,217,232,255))
            self.assertEqual(img.getpixel((12,7)),(43,217,232,255))
            self.assertNotEqual(img.getpixel((2,4)),img.getpixel((7,7)))
        with Image.open(TEXTURES/"station_sensor.png") as img:
            self.assertEqual(img.getpixel((7,8)),(43,217,232,255))
        generator=(ROOT/"tools/generate_storm_station_model.py").read_text(
            encoding="utf-8")
        self.assertIn("def face_uv(",generator)
        self.assertNotIn('"uv": [0, 0, 16, 16]',generator)

    def test_gui_labels_do_not_overlap_title_slot_or_inventory(self):
        screen=SCREEN.read_text(encoding="utf-8")
        generator=(ROOT/"tools/generate_storm_station_model.py").read_text(encoding="utf-8")
        self.assertIn("title, 12, 204, 7, 11",screen)
        self.assertIn('46, 170, 26, 9, 0xFF2BD9E8, false, 0.9F',screen)
        self.assertIn('46, 170, 64, 9, 0xFF84DCE4, false, 0.85F',screen)
        self.assertIn('gui.trading_cells.storm_station.battery',screen)
        self.assertIn('gui.trading_cells.storm_station.empty',screen)
        self.assertIn('EnergyConsole.drawEnergy(graphics, leftPos, topPos, menu.energyStored(), menu.energyCapacity())',screen)
        self.assertIn('menu.charge(), menu.capacity(), EnergyConsole.ENERGY',screen)
        console=SCREEN.with_name("EnergyConsole.java").read_text(encoding="utf-8")
        self.assertIn("BAR_X = 62",console)
        self.assertIn("BAR_WIDTH = 92",console)
        self.assertIn("top + 36, 5, stored, capacity, ENERGY",console)
        self.assertIn("top + 75, 4, value, capacity, color",console)
        self.assertIn("graphics.fill(x, y, x + filled, y + height, color)",console)
        self.assertIn("inventoryLabelY = 84",screen)
        self.assertIn("return paint_energy_console()",generator)
        generator=(ROOT/"tools/energy_console_gui.py").read_text(encoding="utf-8")
        self.assertIn("d.rectangle((23, 94, 192, 174)",generator)
        self.assertIn("d.line((8, 21, 207, 21)",generator)
        self.assertIn("for y in (96, 114, 132, 154):",generator)
        menu=MENU.read_text(encoding="utf-8")
        self.assertIn("xs = {64, 100, 145, 45}",menu)
        self.assertIn("new Slot(container, i, xs[i], 45)",menu)
        self.assertIn("addStandardInventorySlots(inventory, 28, 96)",menu)
    def test_energy_block_capability_and_buffer_limits(self):
        registration=REG.read_text(encoding="utf-8")
        self.assertIn("Capabilities.Energy.BLOCK",registration)
        self.assertIn("station.energyHandler()",registration)
        source=BE.read_text(encoding="utf-8")
        self.assertIn("new SimpleEnergyHandler(",source)
        self.assertIn("BUFFER_CAPACITY = 4096",source)
        self.assertIn("MAX_FE_INPUT_PER_TRANSFER = 1024",source)
        self.assertIn("FE_PER_OPERATION = 64",source)
        self.assertIn("CHARGE_INTERVAL_TICKS = 5",source)
        self.assertIn("BUFFER_CAPACITY, MAX_FE_INPUT_PER_TRANSFER, 0",source)
        self.assertIn('output.putInt("StoredFE", storedFE())',source)
        self.assertIn('input.getIntOr("StoredFE", 0)',source)
        self.assertIn("energy.set(storedFE() - usable)",source)

    def test_only_battery_is_accepted_and_legacy_fuel_recoverable(self):
        source=BE.read_text(encoding="utf-8")
        self.assertIn("slot == BATTERY_SLOT && StormChargeData.capacity(stack) > 0",
                      source)
        self.assertIn("private static final int[] INPUTS = {BATTERY_SLOT}",source)
        self.assertIn("private static final int[] OUTPUTS = {0, 1, 2, 3}",source)
        self.assertNotIn("items.get(0).shrink",source)
        self.assertNotIn("STORM_SHARD_ITEM",source)
        self.assertIn('output.store("Slot" + slot, ItemStack.CODEC, items.get(slot))',
                      source)
        self.assertIn("progress = 0",source)

    def test_renderer_uses_one_real_item_only(self):
        source=RENDERER.read_text(encoding="utf-8")
        self.assertIn("INPUT_COUNT = 1",source)
        self.assertIn("station.getItem(1)",source)
        self.assertIn("ITEM_X = 0.5F",source)
        self.assertIn("ITEM_Z = 0.375F",source)
        self.assertIn("ItemDisplayContext.FIXED",source)
        self.assertIn("state.items[slot].clear()",source)
        self.assertNotIn("new ItemStack(Items.",source)
        self.assertNotIn("state.time",source)

    def test_gui_only_one_active_battery_and_fe_status(self):
        menu=MENU.read_text(encoding="utf-8")
        screen=SCREEN.read_text(encoding="utf-8")
        self.assertIn("slot == 1 || hasItem()",menu)
        self.assertIn("moveItemStackTo(stack, 1, 2, false)",menu)
        self.assertIn("energyStored()",menu)
        self.assertIn("energyCapacity()",menu)
        self.assertNotIn("drawEssenceArrow",screen)
        self.assertIn("menu.energyStored()",screen)
        self.assertIn("menu.charge()",screen)

    def test_existing_generator_does_not_replace_the_model(self):
        s=RES_GENERATOR.read_text(encoding="utf-8")
        self.assertIn("generate_storm_station_model",s)
        self.assertTrue((ROOT/"tools/generate_storm_station_model.py").is_file())

    def test_gametest_fe_rollback_persistence_and_hitbox(self):
        source=GAME_TEST.read_text(encoding="utf-8")
        self.assertIn("storm_station_fe_persistence",source)
        self.assertIn("storm_station_copper_model_hitbox",source)
        self.assertIn("Capabilities.Energy.BLOCK",source)
        self.assertIn("energy.insert(2000, tx)",source)
        self.assertIn("energy.extract(50, tx)",source)
        self.assertIn("StormChargeData.charge",source)
        self.assertIn("Direction.Plane.HORIZONTAL",source)


if __name__=="__main__":
    unittest.main()
