"""Regression checks for the persisted zombie-farm benchmark."""
import unittest

from mobfarm_matrix import (
    COUNT, DURATION, FAMILY, FILL, MODULE, ORIGIN, OUTPUTS, PENDING, SPEED, STATES,
    TARGET, TOOL, WORKER, commands, positions, summarize, verify_transition,
)


def fixture(state, cycles=4):
    result = {}
    for pos in positions(ORIGIN):
        e = {
            "id": FAMILY, "Enabled": int(state != "paused"),
            "LootWhitelist": int(state == "xp_only"), "DisabledLootCount": 0,
            "CycleDurationTicks": DURATION, "CycleTicks": 0, "PendingLootCount": 0,
            "StoredExperience": cycles * 5,
            "Slot0": {"id": WORKER, "count": 1, "components": {"minecraft:custom_data":
                      {"Age": 0, "VillagerData": {"profession": "minecraft:none"}}}},
            "Slot1": {"id": TOOL, "count": 1, "components": {"minecraft:damage": cycles}},
            "Slot2": {"id": MODULE, "count": 1, "components": {"minecraft:custom_data":
                      {"TradingCellsEssence": {"Type": TARGET, "State": {"IsBaby": 0}}}}},
            "Slot3": {"id": SPEED, "count": 1},
        }
        if state == "paused":
            e["StoredExperience"] = 0
            e["Slot1"].pop("components")
        elif state == "full_output":
            e["StoredExperience"] = 5
            e["Slot1"]["components"]["minecraft:damage"] = 1
            e["PendingLootCount"] = 1
            e["PendingLoot0"] = dict(PENDING)
            for i in OUTPUTS:
                e[f"Slot{i}"] = dict(FILL)
        elif state == "partial_output":
            for i in list(OUTPUTS)[:13]:
                e[f"Slot{i}"] = dict(FILL)
            e["Slot18"] = {"id": "minecraft:rotten_flesh", "count": cycles}
        elif state == "active":
            e["Slot5"] = {"id": "minecraft:rotten_flesh", "count": cycles}
        result[pos] = e
    return result


class MobFarmMatrixTests(unittest.TestCase):
    def test_active_and_partial_output(self):
        for state in ("active", "partial_output"):
            with self.subTest(state=state):
                a, b = (summarize(fixture(state, n), ORIGIN, state) for n in (4, 10))
                self.assertEqual(verify_transition(a, b, state),
                                 {"machines": COUNT, "cycles": COUNT*6, "items": COUNT*6,
                                  "xp": COUNT*30, "min_cycles": 6, "max_cycles": 6})

    def test_xp_only(self):
        a, b = (summarize(fixture("xp_only", n), ORIGIN, "xp_only") for n in (4, 10))
        self.assertEqual(verify_transition(a, b, "xp_only")["items"], 0)

    def test_inactive_states(self):
        for state in ("paused", "full_output"):
            a = summarize(fixture(state), ORIGIN, state)
            self.assertEqual(verify_transition(a, a, state)["cycles"], 0)

    def test_reject_missing_machine(self):
        data = fixture("active")
        del data[ORIGIN]
        with self.assertRaisesRegex(ValueError, "positions"):
            summarize(data, ORIGIN, "active")

    def test_reject_wrong_target(self):
        data = fixture("active")
        data[ORIGIN]["Slot2"]["components"]["minecraft:custom_data"]["TradingCellsEssence"]["Type"] = "minecraft:pig"
        with self.assertRaisesRegex(ValueError, "target"):
            summarize(data, ORIGIN, "active")

    def test_reject_wrong_xp(self):
        data = fixture("active")
        data[ORIGIN]["StoredExperience"] = 1
        with self.assertRaisesRegex(ValueError, "paid production"):
            summarize(data, ORIGIN, "active")

    def test_reject_xp_only_items(self):
        data = fixture("xp_only")
        data[ORIGIN]["Slot5"] = dict(PENDING)
        with self.assertRaisesRegex(ValueError, "XP-only"):
            summarize(data, ORIGIN, "xp_only")

    def test_reject_blocked_changed_queue(self):
        data = fixture("full_output")
        data[ORIGIN]["PendingLoot0"]["count"] = 2
        with self.assertRaisesRegex(ValueError, "Blocked"):
            summarize(data, ORIGIN, "full_output")

    def test_reject_paused_progress(self):
        data = fixture("paused")
        data[ORIGIN]["CycleTicks"] = 1
        with self.assertRaisesRegex(ValueError, "Paused"):
            summarize(data, ORIGIN, "paused")

    def test_reject_replaced_output(self):
        a = summarize(fixture("active", 4), ORIGIN, "active")
        data = fixture("active", 10)
        data[ORIGIN]["Slot5"]["id"] = "minecraft:diamond"
        with self.assertRaisesRegex(ValueError, "replaced"):
            verify_transition(a, summarize(data, ORIGIN, "active"), "active")

    def test_reject_no_advance(self):
        a = summarize(fixture("active"), ORIGIN, "active")
        with self.assertRaisesRegex(ValueError, "advance"):
            verify_transition(a, a, "active")

    def test_commands(self):
        for state in STATES:
            cs = commands(ORIGIN, state)
            nbt = [c for c in cs if c.startswith("data merge ")]
            self.assertEqual(sum(c.startswith("clone ") for c in cs), 8)
            self.assertTrue(all(len(c.encode()) < 1024 and c.count("{") == c.count("}") for c in nbt))
            self.assertTrue(all(nbt[0].count(f"Slot{i}:") == 1 for i in range(4)))
            self.assertEqual(sum(c.count("minecraft:cobblestone") for c in nbt),
                             27 if state == "full_output" else 13 if state == "partial_output" else 0)
            self.assertEqual(cs[-1], "tick unfreeze")


if __name__ == "__main__":
    unittest.main()
