#!/usr/bin/env python3
"""Regression checks for the low-geometry laboratory essence analyzer."""
from __future__ import annotations

import json
import re
import unittest
from pathlib import Path

from PIL import Image, ImageOps

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "src/main/resources/assets/trading_cells"
MODEL = ASSETS / "models/block/essence_stabilizer.json"
BLOCKSTATE = ASSETS / "blockstates/essence_stabilizer.json"
ITEM = ASSETS / "items/essence_stabilizer.json"
TEXTURES = ASSETS / "textures/block"
SOURCE = ROOT / "src/main/java/com/cosmocraft/trading_cells/feature/mobfarm/adapters/output/client"
RENDERER = SOURCE / "EssenceStabilizerBlockEntityRenderer.java"
REGISTRATION = SOURCE / "MobFarmClientRegistrationAdapter.java"
ENTITY = ROOT / "src/main/java/com/cosmocraft/trading_cells/feature/mobfarm/adapters/input/EssenceStabilizerBlockEntity.java"

PARTS = (
    "laboratory chassis",
    "essence sample socket",
    "amethyst sample socket",
    "reagent sample socket",
    "finished core output tray",
    "rear analyzer module",
    "sensor support",
    "sample sensor head",
)
SOCKETS = (
    ("essence sample socket", 4.0, 6.25, "#sample_essence"),
    ("amethyst sample socket", 8.0, 8.65, "#sample_core"),
    ("reagent sample socket", 12.0, 6.25, "#sample_reagent"),
    ("finished core output tray", 8.0, 3.85, "#sample_output"),
)


class EssenceStabilizerModelTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.model = json.loads(MODEL.read_text(encoding="utf-8"))
        cls.parts = {element["name"]: element for element in cls.model["elements"]}

    def test_eight_unique_parts_not_old_three_chamber_machine(self):
        self.assertEqual(len(self.parts), 8)
        self.assertEqual(set(self.parts), set(PARTS))
        self.assertNotIn("glass", self.model["textures"])
        self.assertNotIn("render_type", self.model)
        self.assertNotIn("industrial plinth", self.parts)
        self.assertNotIn("central glass face", self.parts)
        self.assertNotIn("ring north segment", self.parts)

    def test_one_solid_chassis_no_hidden_floor(self):
        chassis = self.parts["laboratory chassis"]
        self.assertEqual(chassis["from"], [0, 0, 0])
        self.assertEqual(chassis["to"], [16, 3.5, 16])
        self.assertIn("up", chassis["faces"])
        self.assertIn("down", chassis["faces"])
        self.assertEqual(chassis["faces"]["north"]["texture"], "#front")
        self.assertEqual(chassis["faces"]["north"]["uv"], [0, 0, 16, 16])

    def test_four_raised_samples_on_single_chassis(self):
        for name, cx, cz, material in SOCKETS:
            with self.subTest(socket=name):
                item = self.parts[name]
                self.assertEqual(item["from"][1], 3.5)
                self.assertEqual(item["to"][1], 3.9)
                self.assertEqual(item["faces"]["up"]["texture"], material)
                self.assertEqual(item["faces"]["up"]["uv"], [0, 0, 16, 16])
                self.assertNotIn("down", item["faces"])
                self.assertAlmostEqual((item["from"][0]+item["to"][0])/2, cx)
                self.assertAlmostEqual((item["from"][2]+item["to"][2])/2, cz)
                self.assertAlmostEqual(item["to"][0]-item["from"][0], 3.2)
                self.assertAlmostEqual(item["to"][2]-item["from"][2], 3.2)

    def test_rear_analyzer_is_behind_all_samples(self):
        module = self.parts["rear analyzer module"]
        self.assertEqual(module["from"], [1.1, 3.5, 10.5])
        self.assertEqual(module["to"], [14.9, 11.8, 16])
        self.assertEqual(module["faces"]["north"]["texture"], "#display")
        self.assertEqual(module["faces"]["north"]["uv"], [0, 0, 16, 16])
        self.assertNotIn("down", module["faces"])
        self.assertGreater(module["from"][2], max(socket["to"][2]
                         for socket in (self.parts[name] for name, _, _, _ in SOCKETS)))

    def test_connected_sensor_and_microscope_head(self):
        module = self.parts["rear analyzer module"]
        stem = self.parts["sensor support"]
        head = self.parts["sample sensor head"]
        self.assertEqual(stem["from"][1], module["to"][1])
        self.assertEqual(head["to"][2], stem["from"][2])
        self.assertLess(head["from"][2], head["to"][2])
        self.assertGreater(head["from"][1], 12)
        self.assertEqual(head["faces"]["down"]["texture"], "#lens")
        self.assertEqual(head["faces"]["down"]["uv"], [0, 0, 16, 16])
        self.assertEqual((stem["from"][0] + stem["to"][0]) / 2, 8.0)
        self.assertEqual((head["from"][0] + head["to"][0]) / 2, 8.0)

    def test_only_useful_materials_are_referenced(self):
        material_ids = set(self.model["textures"]) - {"particle"}
        self.assertEqual(material_ids, {
            "shell", "deck", "front", "case", "display", "sample_essence",
            "sample_core", "sample_reagent", "sample_output", "lens"
        })
        self.assertEqual(self.model["textures"]["particle"], self.model["textures"]["shell"])
        used = {face["texture"][1:] for block in self.model["elements"]
                for face in block["faces"].values()}
        self.assertEqual(used, material_ids)
        self.assertLessEqual(len(material_ids), 10)

    def test_textures_are_opaque_16_by_16_pixel_art(self):
        for material, identifier in self.model["textures"].items():
            if material == "particle":
                continue
            image_path = TEXTURES / (identifier.partition(":block/")[2] + ".png")
            with self.subTest(material=material):
                self.assertTrue(image_path.is_file())
                with Image.open(image_path) as img:
                    self.assertEqual(img.size, (16, 16))
                    self.assertEqual(img.mode, "RGBA")
                    self.assertEqual(img.getchannel("A").getextrema(), (255, 255))

    def test_sample_circles_are_distinct_images(self):
        images = []
        for _, _, _, material in SOCKETS:
            path = TEXTURES / ("essence_stabilizer_" + material[1:] + ".png")
            with Image.open(path) as image:
                images.append(image.tobytes())
        self.assertEqual(len(set(images)), 4)

    def test_geometry_budget_and_block_bounds(self):
        self.assertLessEqual(len(self.parts), 9)
        self.assertLessEqual(sum(len(p["faces"]) for p in self.parts.values()), 45)
        for name, p in self.parts.items():
            for lo, hi in zip(p["from"], p["to"]):
                self.assertGreaterEqual(lo, 0, name)
                self.assertLessEqual(hi, 16, name)
                self.assertLess(lo, hi, name)
            self.assertTrue(p["faces"], name)
            self.assertTrue(all(
                "texture" in face and face["texture"][1:] in self.model["textures"]
                for face in p["faces"].values()
            ), name)

    def test_no_positive_solid_intersections(self):
        parts = list(self.parts.values())
        conflicts = []
        for i, left in enumerate(parts):
            for right in parts[i+1:]:
                overlap = [min(left["to"][d], right["to"][d]) -
                           max(left["from"][d], right["from"][d]) for d in range(3)]
                if min(overlap) > 1e-6:
                    conflicts.append((left["name"], right["name"], overlap))
        self.assertEqual(conflicts, [])

    def test_no_coplanar_outward_face_overlap(self):
        axes = {"west": (0, 0), "east": (0, 1),
                "down": (1, 0), "up": (1, 1),
                "north": (2, 0), "south": (2, 1)}
        faces = {}
        for part in self.parts.values():
            for direction in part["faces"]:
                axis, upper = axes[direction]
                plane = part["to"][axis] if upper else part["from"][axis]
                rem = [d for d in range(3) if d != axis]
                rect = (part["from"][rem[0]], part["to"][rem[0]],
                        part["from"][rem[1]], part["to"][rem[1]])
                faces.setdefault((axis, upper, plane), []).append((part["name"], rect))
        conflicts = []
        for plane, items in faces.items():
            for i, (name_a, a) in enumerate(items):
                for name_b, b in items[i+1:]:
                    if min(a[1], b[1]) > max(a[0], b[0]) + 1e-6 and \
                       min(a[3], b[3]) > max(a[2], b[2]) + 1e-6:
                        conflicts.append((plane, name_a, name_b))
        self.assertEqual(conflicts, [])

    def test_four_item_preview_centers_are_clear(self):
        for x, y, z in ((4.0, 4.544, 6.25), (8.0, 4.592, 8.65),
                        (12.0, 4.544, 6.25), (8.0, 4.48, 3.85)):
            for part in self.parts.values():
                occupied = all(lo < p < hi for p, lo, hi
                               in zip((x, y, z), part["from"], part["to"]))
                self.assertFalse(occupied, f"Item center buried by {part['name']}")

    def test_finished_core_tray_is_front_facing_and_separate(self):
        output = self.parts["finished core output tray"]
        self.assertEqual(output["from"], [6.4, 3.5, 2.25])
        self.assertEqual(output["to"], [9.6, 3.9, 5.45])
        self.assertEqual(output["faces"]["up"]["texture"], "#sample_output")
        self.assertEqual(output["faces"]["up"]["uv"], [0, 0, 16, 16])
        self.assertLess(output["to"][2], self.parts["amethyst sample socket"]["from"][2])
        self.assertEqual(len(SOCKETS), 4)

    def test_black_and_cyan_machine_palette(self):
        # Same charcoal/cyan family as the other TradingCells lab machines.
        for part in ("case", "deck", "shell", "front", "display"):
            with Image.open(TEXTURES / ("essence_stabilizer_" + part + ".png")) as img:
                r, g, b, alpha = img.getpixel((8, 8))
                self.assertLess(r, 55, part)
                self.assertLess(g, 70, part)
                self.assertLess(b, 80, part)
                self.assertEqual(alpha, 255)
        # Every sample indicator, including OUTPUT, is cyan (never amber).
        for suffix in ("sample_essence", "sample_core", "sample_reagent",
                       "sample_output"):
            with Image.open(TEXTURES / ("essence_stabilizer_" + suffix + ".png")) as img:
                r, g, b, a = img.getpixel((7, 2))
                self.assertLess(r, g, suffix)
                self.assertLess(g, b, suffix)
                self.assertGreater(b, 150, suffix)
                self.assertEqual(a, 255)

    def test_symmetric_drawing_no_random_dither_or_uneven_rings(self):
        source = (ROOT / "tools/generate_essence_stabilizer_model.py"
                  ).read_text(encoding="utf-8")
        self.assertNotIn("import random", source)
        for part in ("shell", "deck", "case", "lens", "sample_essence",
                     "sample_core", "sample_reagent", "sample_output",
                     "display", "front"):
            with self.subTest(part=part):
                with Image.open(TEXTURES / ("essence_stabilizer_" + part + ".png")) as img:
                    self.assertEqual(img.tobytes(), ImageOps.mirror(img).tobytes(),
                                     "Pixel art must reflect horizontally")
                    if part not in ("front", "display"):
                        self.assertEqual(img.tobytes(), ImageOps.flip(img).tobytes(),
                                         "Receptacle rings and casings must reflect vertically")

    def test_output_uses_only_actual_slot_three_and_syncs(self):
        renderer = RENDERER.read_text(encoding="utf-8")
        entity = ENTITY.read_text(encoding="utf-8")
        parent = (ROOT / "src/main/java/com/cosmocraft/trading_cells/"
                  "platform/neoforge/machine/PortableMachineBlockEntity.java").read_text(encoding="utf-8")
        self.assertIn("OUTPUT_SLOT = 3", renderer)
        self.assertIn("slot == OUTPUT_SLOT", renderer)
        self.assertIn("VISIBLE_SLOT_COUNT = INPUT_COUNT + 1", renderer)
        self.assertIn("stabilizer.getItem(slot)", renderer)
        self.assertIn("state.items[slot].clear();", renderer)
        self.assertIn("merge(3, core)", entity)
        self.assertIn("markChangedAndSync();", entity)
        self.assertIn("getUpdateTag(", parent)
        self.assertNotRegex(renderer, r"new\s+ItemStack\s*\(\s*Items\.")
        self.assertNotIn("state.time", renderer)

    def test_four_socket_positions_are_symmetrical_and_items_match(self):
        """4 real preview anchors follow their socket centers, with no hovering."""
        renderer = RENDERER.read_text(encoding="utf-8")
        def values(name):
            marker = "private static final float[] " + name + " = {"
            self.assertIn(marker, renderer)
            row = renderer.split(marker, 1)[1].split("};", 1)[0]
            return [float(part.strip().rstrip("F")) for part in row.split(",")]
        x, y, z, scale = (values(name) for name in
                          ("ITEM_X", "ITEM_Y", "ITEM_Z", "ITEM_SCALE"))
        self.assertEqual([len(q) for q in (x, y, z, scale)], [4, 4, 4, 4])
        center_positions = []
        for index, (name, _, _, _) in enumerate(SOCKETS):
            pad = self.parts[name]
            cx = (pad["from"][0] + pad["to"][0]) / 2
            cz = (pad["from"][2] + pad["to"][2]) / 2
            center_positions.append((cx, cz))
            self.assertAlmostEqual(x[index] * 16, cx, places=4, msg=name)
            self.assertAlmostEqual(z[index] * 16, cz, places=4, msg=name)
            # A 65-degree X tilt leaves cos(65) of half the sprite height.
            self.assertAlmostEqual((y[index] - scale[index] * 0.211309) * 16,
                                   pad["to"][1], delta=0.11, msg=name)
        self.assertIn("pose.rotate(Axis.XP.rotationDegrees(65.0F))", renderer)
        left, back, right, front = center_positions
        self.assertEqual(left, (4.0, 6.25))
        self.assertEqual(back, (8.0, 8.65))
        self.assertEqual(right, (12.0, 6.25))
        self.assertEqual(front, (8.0, 3.85))
        self.assertAlmostEqual(left[0] + right[0], 16)
        self.assertAlmostEqual(left[1], right[1])
        self.assertAlmostEqual(back[0], 8)
        self.assertAlmostEqual(front[0], 8)
        self.assertAlmostEqual((back[1] + front[1]) / 2, left[1])
        for name, _, _, _ in SOCKETS:
            pad = self.parts[name]
            self.assertGreaterEqual(pad["from"][0], 1.2)
            self.assertLessEqual(pad["to"][0], 14.8)
            self.assertGreaterEqual(pad["from"][2], 2.25)
            self.assertLessEqual(pad["to"][2], 10.25)

    def test_all_four_supports_are_recessed_with_rear_clearance(self):
        """Keep samples off the front edge without clipping the instrument."""
        original_z_centers = (5.0, 7.4, 5.0, 2.6)
        module = self.parts["rear analyzer module"]
        for (name, _, center_z, _), original_z in zip(SOCKETS, original_z_centers):
            with self.subTest(name=name):
                pad = self.parts[name]
                self.assertAlmostEqual(center_z - original_z, 1.25)
                self.assertGreaterEqual(pad["from"][2], 2.25)
                self.assertLess(pad["to"][2], module["from"][2])

    def test_java_hitbox_matches_every_opaque_model_part(self):
        """Prevent stale cage collision after future model redesigns."""
        block = (ROOT / "src/main/java/com/cosmocraft/trading_cells/feature/"
                       "mobfarm/adapters/input/EssenceStabilizerBlock.java")
        source = block.read_text(encoding="utf-8")
        match = re.search(r"LAB_PART_BOXES\s*=\s*\{(.*?)\};",
                          source, re.DOTALL)
        self.assertIsNotNone(match, "Hitbox must declare static laboratory shape boxes")
        rows = re.findall(r"\{([^{}]+)\}", match.group(1))
        parsed = []
        for row in rows:
            parsed.append(tuple(float(x.strip().removesuffix("D"))
                                for x in row.split(",")))
        self.assertEqual(len(parsed), len(self.parts))
        actual = sorted(tuple(p["from"] + p["to"]) for p in self.parts.values())
        self.assertEqual(sorted(parsed), actual,
                         "Java collision/selection coordinates must equal baked model")
        self.assertIn("getShape(", source)
        self.assertIn("getCollisionShape(", source)
        self.assertIn("Shapes.or(parts[0], java.util.Arrays.copyOfRange(parts, 1, parts.length)).optimize()", source)
        self.assertIn("case EAST", source)
        self.assertIn("case SOUTH", source)
        self.assertIn("case WEST", source)

    def test_inventory_transform_unchanged(self):
        display = self.model["display"]
        self.assertEqual(display["gui"]["rotation"], [30, 225, 0])
        self.assertEqual(display["gui"]["scale"], [0.625]*3)
        self.assertNotIn("translation", display["gui"])
        reference = json.loads((ASSETS / "models/block/creature_display_pedestal.json")
                               .read_text(encoding="utf-8"))["display"]["gui"]
        self.assertEqual(display["gui"], reference)
        self.assertEqual(display["ground"]["scale"], [0.25]*3)

    def test_original_ids_and_cardinal_blockstates(self):
        self.assertEqual(json.loads(ITEM.read_text(encoding="utf-8"))["model"]["model"],
                         "trading_cells:block/essence_stabilizer")
        states = json.loads(BLOCKSTATE.read_text(encoding="utf-8"))["variants"]
        for direction, rotation in (("north", 0), ("east", 90),
                                    ("south", 180), ("west", 270)):
            data = states["facing="+direction]
            self.assertEqual(data["model"], "trading_cells:block/essence_stabilizer")
            self.assertEqual(data["y"], rotation)

    def test_real_input_and_finished_core_renderer_is_static_and_preserved(self):
        source = RENDERER.read_text(encoding="utf-8")
        registration = REGISTRATION.read_text(encoding="utf-8")
        entity = ENTITY.read_text(encoding="utf-8")
        for clause in (
            "INPUT_COUNT = 3", "OUTPUT_SLOT = 3", "VISIBLE_SLOT_COUNT = INPUT_COUNT + 1",
            "stabilizer.getItem(slot)",
            "state.cached[slot] = current.copy();",
            "state.items[slot].submit(", "state.items[slot].clear();",
            "pose.translate(ITEM_X[slot], ITEM_Y[slot], ITEM_Z[slot]);",
            "pose.rotate(Axis.YP.rotationDegrees(180.0F - state.facing.toYRot()))",
            "ITEM_X = {0.25F, 0.5F, 0.75F, 0.5F}",
            "ITEM_Y = {0.284F, 0.287F, 0.284F, 0.28F}",
            "ITEM_Z = {0.390625F, 0.540625F, 0.390625F, 0.240625F}",
            "ITEM_SCALE = {0.19F, 0.205F, 0.19F, 0.17F}",
        ):
            self.assertIn(clause, source)
        for unwanted in ("state.time", "state.ready", "Math.sin(", "state.time * 1.15F"):
            self.assertNotIn(unwanted, source)
        self.assertNotRegex(source, r"new\s+ItemStack\s*\(\s*Items\.")
        self.assertIn("STABILIZER_BLOCK_ENTITY.get()", registration)
        self.assertIn("EssenceStabilizerBlockEntityRenderer::new", registration)
        self.assertIn(
            "super(MobFarmRegistrationAdapter.STABILIZER_BLOCK_ENTITY.get(), pos, state, 6, 3)",
            entity
        )


if __name__ == "__main__":
    unittest.main()
