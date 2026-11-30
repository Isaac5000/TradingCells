"""Independent idle fixture and conservation checks."""
from collections import Counter
import unittest

from verify_idle_machine_benchmark import COUNT, expected_state, verify_state


class IdleMachineTests(unittest.TestCase):
    def test_layout_and_counts(self):
        data = expected_state()
        self.assertEqual(len(data), COUNT)
        self.assertEqual(len(Counter(e["id"] for e in data.values())), 8)
        self.assertEqual(set(Counter(e["id"] for e in data.values()).values()), {128})
        self.assertEqual(data[(48, 80, 0)]["id"], "trading_cells:autotrader")
        self.assertEqual(data[(32, 80, 8)]["id"], "trading_cells:villager_breeder")
        self.assertEqual(verify_state(data), verify_state(dict(reversed(list(data.items())))))

    def test_reject_missing_machine(self):
        data = expected_state()
        data.pop((0, 80, 0))
        with self.assertRaisesRegex(ValueError, "positions"):
            verify_state(data)

    def test_reject_swapped_family(self):
        data = expected_state()
        data[(0, 80, 0)]["id"] = "trading_cells:quarry"
        with self.assertRaisesRegex(ValueError, "mismatch"):
            verify_state(data)

    def test_reject_unexpected_inventory(self):
        data = expected_state()
        data[(48, 80, 0)]["Slot0"] = {"id": "minecraft:emerald", "count": 1}
        with self.assertRaisesRegex(ValueError, "mismatch"):
            verify_state(data)

    def test_reject_idle_progress(self):
        data = expected_state()
        data[(32, 80, 0)]["CycleTicks"] = 1
        with self.assertRaisesRegex(ValueError, "mismatch"):
            verify_state(data)

    def test_reject_unexpected_xp(self):
        data = expected_state()
        data[(48, 80, 0)]["StoredExperience"] = 1
        with self.assertRaisesRegex(ValueError, "mismatch"):
            verify_state(data)


if __name__ == "__main__":
    unittest.main()
