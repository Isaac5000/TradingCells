"""Contracts of the mixed-target fixture, independent of the live loot runner."""
import collections
import json
from pathlib import Path
import unittest

from mobfarm_targets import BY_FAMILY, PROFILES, mixed_targets, module_snbt


class MobFarmTargetTests(unittest.TestCase):
    def test_catalog_matches_matrix(self):
        definitions = json.loads(Path(__file__).with_name("scenario-matrix.json").read_text(encoding="utf-8"))
        families = next(d["families"] for d in definitions["server"] if d["id"] == "mob-farms")
        self.assertEqual(list(BY_FAMILY), families)
        self.assertEqual(len({p.entity_id for p in PROFILES}), len(families))

    def test_balanced_mixed_placement(self):
        targets = mixed_targets((64, 80, 64))
        self.assertEqual(len(targets), 256)
        counts = collections.Counter(t.family for t in targets.values())
        self.assertEqual(set(counts), set(BY_FAMILY))
        self.assertEqual(sorted(counts.values()), [12]*17 + [13]*4)
        self.assertEqual(targets, mixed_targets((64, 80, 64)))

    def test_xp_boundaries(self):
        for p in PROFILES:
            self.assertTrue(p.accepts_xp(10, p.min_xp*10))
            self.assertTrue(p.accepts_xp(10, p.max_xp*10))
            self.assertFalse(p.accepts_xp(10, p.min_xp*10-1))
            self.assertFalse(p.accepts_xp(10, p.max_xp*10+1))
        self.assertTrue(BY_FAMILY["creaking"].accepts_xp(40, 0))
        self.assertFalse(BY_FAMILY["creaking"].accepts_xp(40, 1))

    def test_module_snbt(self):
        for p in PROFILES:
            s = module_snbt(p)
            self.assertEqual(s.count("{"), s.count("}"))
            self.assertIn('Type:"' + p.entity_id + '"', s)
            self.assertIn("Age:0", s)
        self.assertIn("Size:0", module_snbt(BY_FAMILY["slime"]))

    def test_reject_incomplete_grid(self):
        with self.assertRaisesRegex(ValueError, "small"):
            mixed_targets((0, 0, 0), 4)


if __name__ == "__main__":
    unittest.main()
