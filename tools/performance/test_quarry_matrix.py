"""Regression tests for the persisted quarry workload."""
import unittest

from quarry_matrix import (
    FAMILY, WORKER, TOOL, SPEED, ORIGIN, COUNT, OUTPUTS, DURATION,
    commands, positions, summarize, verify_transition,
)


def fixture(state, cycles=4):
    result = {}
    for position in positions(ORIGIN):
        entity = {
            "id": FAMILY, "Enabled": 1, "MaterialWhitelist": 0, "DeepMining": 0,
            "CycleDurationTicks": DURATION, "CycleTicks": 0,
            "Slot0": {"id": WORKER, "count": 1, "components": {"minecraft:custom_data":
                      {"Age": 0, "VillagerData": {"profession": "minecraft:none"}}}},
            "Slot1": {"id": TOOL, "count": 1}, "Slot30": {"id": SPEED, "count": 1},
            "PendingResultCount": 1, "PendingMaterial": "trading_cells:stone",
            "PendingResult0": {"id": "minecraft:cobblestone", "count": 1},
        }
        if state == "active":
            entity["Slot1"]["components"] = {"minecraft:damage": cycles}
            entity["Slot3"] = {"id": "minecraft:cobblestone", "count": cycles}
        else:
            for i in OUTPUTS:
                entity[f"Slot{i}"] = {"id": "minecraft:cobblestone", "count": 64}
        result[position] = entity
    return result


class QuarryMatrixTests(unittest.TestCase):
    def test_active_production(self):
        before = summarize(fixture("active", 4), ORIGIN, "active")
        after = summarize(fixture("active", 10), ORIGIN, "active")
        self.assertEqual(verify_transition(before, after, "active")["items_generated"], COUNT * 6)

    def test_blocked_invariant(self):
        before = summarize(fixture("blocked"), ORIGIN, "blocked")
        self.assertEqual(verify_transition(before, before, "blocked")["completed_cycles"], 0)

    def test_reject_changed_pending(self):
        data = fixture("blocked")
        before = summarize(data, ORIGIN, "blocked")
        data[ORIGIN]["PendingResult0"]["count"] = 2
        with self.assertRaisesRegex(ValueError, "changed"):
            verify_transition(before, summarize(data, ORIGIN, "blocked"), "blocked")

    def test_reject_partial_blocked_inventory(self):
        data = fixture("blocked")
        data[ORIGIN]["Slot3"]["count"] = 63
        with self.assertRaisesRegex(ValueError, "Blocked"):
            summarize(data, ORIGIN, "blocked")

    def test_reject_blocked_tool_wear(self):
        data = fixture("blocked")
        data[ORIGIN]["Slot1"]["components"] = {"minecraft:damage": 1}
        with self.assertRaisesRegex(ValueError, "Blocked"):
            summarize(data, ORIGIN, "blocked")

    def test_reject_missing_worker(self):
        data = fixture("active")
        del data[ORIGIN]["Slot0"]
        with self.assertRaisesRegex(ValueError, "worker"):
            summarize(data, ORIGIN, "active")

    def test_reject_missing_quarry(self):
        data = fixture("active")
        del data[ORIGIN]
        with self.assertRaisesRegex(ValueError, "positions"):
            summarize(data, ORIGIN, "active")

    def test_reject_no_advance(self):
        before = summarize(fixture("active"), ORIGIN, "active")
        with self.assertRaisesRegex(ValueError, "wear"):
            verify_transition(before, before, "active")

    def test_reject_replaced_output(self):
        before = summarize(fixture("active", 4), ORIGIN, "active")
        data = fixture("active", 10)
        data[ORIGIN]["Slot3"]["id"] = "minecraft:diamond"
        with self.assertRaisesRegex(ValueError, "replaced"):
            verify_transition(before, summarize(data, ORIGIN, "active"), "active")

    def test_commands_cover_all_positions(self):
        workload = commands(ORIGIN, "blocked")
        self.assertEqual(sum(c.startswith("clone ") for c in workload), 8)
        nbt = [c for c in workload if c.startswith("data merge ")]
        for command in nbt:
            self.assertEqual(command.count("{"), command.count("}"))
            self.assertLess(len(command.encode("utf-8")), 1024)
        self.assertTrue(all(sum(f"Slot{i}:" in command for command in nbt) == 1 for i in OUTPUTS))
        self.assertLess(max(workload.index(c) for c in nbt),
                        workload.index(next(c for c in workload if c.startswith("clone "))))
        self.assertEqual(workload[-1], "tick unfreeze")


if __name__ == "__main__":
    unittest.main()
