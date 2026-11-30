#!/usr/bin/env python3
"""Regression checks for pedestal geometry, uniform trim and item transforms.

Run: python tools/test_creature_display_pedestal_geometry.py
"""
from __future__ import annotations

import json
import unittest
from pathlib import Path

from generate_creature_display_pedestal_textures import METAL, SIZE, metal

ROOT = Path(__file__).resolve().parents[1]
MODEL = ROOT / "src/main/resources/assets/trading_cells/models/block/creature_display_pedestal.json"
PEDESTAL_ITEM = ROOT / "src/main/resources/assets/trading_cells/items/creature_display_pedestal.json"
REFERENCE_ITEM = ROOT / "src/main/resources/assets/trading_cells/models/item/arcane_infuser.json"
BLOCKSTATES = ROOT / "src/main/resources/assets/trading_cells/blockstates/creature_display_pedestal.json"


class CreatureDisplayPedestalGeometryTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls) -> None:
        cls.model = json.loads(MODEL.read_text(encoding="utf-8"))

    def test_all_cuboids_fit_inside_one_block(self) -> None:
        for i, element in enumerate(self.model["elements"]):
            for axis in range(3):
                with self.subTest(cuboid=i, axis=axis):
                    self.assertGreaterEqual(element["from"][axis], 0)
                    self.assertLessEqual(element["to"][axis], 16)
                    self.assertLess(element["from"][axis], element["to"][axis])

    def test_no_cuboids_have_overlapping_volumes(self) -> None:
        elements = self.model["elements"]
        for i, a in enumerate(elements):
            for j in range(i + 1, len(elements)):
                b = elements[j]
                penetration = [
                    min(a["to"][axis], b["to"][axis])
                    - max(a["from"][axis], b["from"][axis])
                    for axis in range(3)
                ]
                with self.subTest(cuboids=(i, j)):
                    self.assertFalse(all(value > 0.000001 for value in penetration),
                                     f"Overlapping cuboids {i} and {j}: {penetration}")

    def test_metal_has_uniform_color_and_no_directional_shading(self) -> None:
        self.assertFalse(self.model["ambientocclusion"])
        self.assertEqual({metal(x, y) for x in range(SIZE) for y in range(SIZE)}, {METAL})
        for i, element in enumerate(self.model["elements"]):
            if any(face.get("texture") == "#trim" for face in element["faces"].values()):
                with self.subTest(cuboid=i):
                    self.assertFalse(element.get("shade", True))
                    self.assertEqual(
                        {face["texture"] for face in element["faces"].values()}, {"#trim"}
                    )

    def test_upper_space_has_no_chamber_model(self) -> None:
        # The upper block reserves a physical space but renders nothing. Its
        # model mapping is a harmless fallback, not a glass-frame composite.
        states = json.loads(BLOCKSTATES.read_text(encoding="utf-8"))["variants"]
        for facing, y in (("north", 0), ("east", 90),
                          ("south", 180), ("west", 270)):
            for half in ("lower", "upper"):
                for tall in ("false", "true"):
                    variant = states[f"facing={facing},half={half},tall={tall}"]
                    self.assertEqual(variant["model"],
                                     "trading_cells:block/creature_display_pedestal")
                    self.assertEqual(variant.get("y", 0), y)
                    self.assertNotIn("models", variant,
                                     "The pedestal must not reference a glass enclosure")

    def test_drop_footprint_matches_other_machine_blocks(self) -> None:
        # Compare against an existing machine-block item rather than baking
        # in an incorrect vanilla ground scale (previously 0.5).
        reference = json.loads(REFERENCE_ITEM.read_text(encoding="utf-8"))
        expected = reference["display"]["ground"]
        ground = self.model["display"]["ground"]
        self.assertEqual(ground["scale"], expected["scale"],
                         "Dropped pedestal should match the scale of other machine blocks")
        self.assertEqual(ground.get("translation", [0, 0, 0]), expected["translation"],
                         "Dropped pedestal should use the same ground offset")
        self.assertEqual(ground["scale"], [ground["scale"][0]] * 3,
                         "Ground scaling must be uniform")

        # The pedestal is inset by 1 voxel on most sides, so its footprint
        # is slightly narrower than a full 16-voxel block after scaling.
        normal_block_span = 16 * expected["scale"][0]
        for axis in range(3):
            minimum = min(element["from"][axis] for element in self.model["elements"])
            maximum = max(element["to"][axis] for element in self.model["elements"])
            rendered_span = (maximum - minimum) * ground["scale"][axis]
            with self.subTest(axis=axis):
                self.assertGreaterEqual(rendered_span, normal_block_span * 0.75)
                self.assertLessEqual(rendered_span, normal_block_span * 1.05)

        item = json.loads(PEDESTAL_ITEM.read_text(encoding="utf-8"))
        self.assertEqual(item["model"]["model"], "trading_cells:block/creature_display_pedestal")



if __name__ == "__main__":
    unittest.main()