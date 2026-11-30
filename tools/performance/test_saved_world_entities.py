"""Tests for the shared read-only block entity lookup."""
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

from inspect_world_block_entities import read_overworld_entities


class SavedWorldLookupTests(unittest.TestCase):
    def setUp(self):
        directory = tempfile.TemporaryDirectory()
        self.addCleanup(directory.cleanup)
        self.world = Path(directory.name)
        self.overworld = self.world / "dimensions/minecraft/overworld/region"
        self.overworld.mkdir(parents=True)
        (self.world / "dimensions/minecraft/the_nether/region").mkdir(parents=True)

    def test_coordinates_use_floor_division_and_only_overworld(self):
        positions = {(-1, 80, -1), (512, 80, 512)}
        requested = []
        def chunks(path):
            requested.append(path)
            position = (-1, 80, -1) if path.name == "r.-1.-1.mca" else (512, 80, 512)
            x, y, z = position
            yield {"block_entities": [{"id": "test:block", "x": x, "y": y, "z": z},
                                      {"id": "other", "x": 20, "y": 80, "z": 20}]}
        with patch("inspect_world_block_entities.region_chunks", side_effect=chunks):
            self.assertEqual(read_overworld_entities(self.world, positions).keys(), positions)
        self.assertEqual(requested, [self.overworld / "r.-1.-1.mca", self.overworld / "r.1.1.mca"])

    def test_duplicate_entity_rejected(self):
        entity = {"id": "test:block", "x": 0, "y": 80, "z": 0}
        with patch("inspect_world_block_entities.region_chunks",
                   return_value=[{"block_entities": [entity, entity]}]):
            with self.assertRaisesRegex(ValueError, "Duplicate"):
                read_overworld_entities(self.world, {(0, 80, 0)})

    def test_missing_entity_rejected(self):
        with patch("inspect_world_block_entities.region_chunks", return_value=[{"block_entities": []}]):
            with self.assertRaisesRegex(ValueError, "missing"):
                read_overworld_entities(self.world, {(0, 80, 0)})


if __name__ == "__main__":
    unittest.main()
