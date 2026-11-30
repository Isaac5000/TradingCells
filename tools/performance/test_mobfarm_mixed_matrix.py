"""Mixed farm verification; no substitution of arbitrary targets for zombies."""
import unittest

from mobfarm_matrix import COUNT, ORIGIN, commands, summarize, verify_transition
from mobfarm_targets import mixed_targets, module_snbt
from test_mobfarm_matrix import fixture


def mixed_fixture(cycles):
    data = fixture("xp_only", cycles)
    targets = mixed_targets(ORIGIN)
    for pos, profile in targets.items():
        entity = data[pos]
        essence = entity["Slot2"]["components"]["minecraft:custom_data"]["TradingCellsEssence"]
        essence["Type"] = profile.entity_id
        essence["State"] = profile.state
        entity["StoredExperience"] = profile.min_xp * cycles
    return data, targets


class MixedMatrixTests(unittest.TestCase):
    def test_per_family_report(self):
        data, targets = mixed_fixture(4)
        more, _ = mixed_fixture(10)
        a = summarize(data, ORIGIN, "xp_only", targets)
        b = summarize(more, ORIGIN, "xp_only", targets)
        result = verify_transition(a, b, "xp_only", targets)
        self.assertEqual(result["cycles"], 6*COUNT)
        self.assertEqual(result["items"], 0)
        self.assertEqual(len(result["families"]), 21)
        self.assertEqual(result["families"]["creaking"], {"machines":12, "cycles":72, "items":0, "xp":0})
        self.assertEqual(result["families"]["guardian"]["xp"], 720)
        self.assertEqual(sum(x["xp"] for x in result["families"].values()), result["xp"])

    def test_reject_target_swap(self):
        data, targets = mixed_fixture(4)
        first, second = list(targets)[:2]
        data[first]["Slot2"], data[second]["Slot2"] = data[second]["Slot2"], data[first]["Slot2"]
        with self.assertRaisesRegex(ValueError, "target"):
            summarize(data, ORIGIN, "xp_only", targets)

    def test_reject_wrong_creaking_xp(self):
        data, targets = mixed_fixture(4)
        pos = next(p for p, t in targets.items() if t.family == "creaking")
        data[pos]["StoredExperience"] = 1
        with self.assertRaisesRegex(ValueError, "paid production"):
            summarize(data, ORIGIN, "xp_only", targets)

    def test_reject_slime_size(self):
        data, targets = mixed_fixture(4)
        pos = next(p for p, t in targets.items() if t.family == "slime")
        data[pos]["Slot2"]["components"]["minecraft:custom_data"]["TradingCellsEssence"]["State"]["Size"] = 3
        with self.assertRaisesRegex(ValueError, "target"):
            summarize(data, ORIGIN, "xp_only", targets)

    def test_reject_unexpected_captured_state(self):
        data, targets = mixed_fixture(4)
        data[ORIGIN]["Slot2"]["components"]["minecraft:custom_data"]["TradingCellsEssence"]["State"]["Health"] = 1
        with self.assertRaisesRegex(ValueError, "captured target state"):
            summarize(data, ORIGIN, "xp_only", targets)

    def test_reject_incomplete_assignment(self):
        data, targets = mixed_fixture(4)
        targets.pop(ORIGIN)
        with self.assertRaisesRegex(ValueError, "assignment"):
            summarize(data, ORIGIN, "xp_only", targets)

    def test_reject_unpaid_delta(self):
        data, targets = mixed_fixture(4)
        more, _ = mixed_fixture(10)
        pos = next(p for p, t in targets.items() if t.family == "zombie")
        data[pos]["StoredExperience"] = 40  # valid upper bound
        more[pos]["StoredExperience"] = 50  # valid total, invalid six-kill delta
        a = summarize(data, ORIGIN, "xp_only", targets)
        b = summarize(more, ORIGIN, "xp_only", targets)
        with self.assertRaisesRegex(ValueError, "advance"):
            verify_transition(a, b, "xp_only", targets)

    def test_command_coverage(self):
        targets = mixed_targets(ORIGIN)
        cs = commands(ORIGIN, "xp_only", "mixed")
        self.assertEqual(cs[-1], "tick unfreeze")
        for (x, y, z), target in targets.items():
            self.assertEqual(cs.count(f"data merge block {x} {y} {z} {{Slot2:{module_snbt(target)}}}"), 1)
        self.assertTrue(all(len(c.encode()) < 1024 for c in cs))
        self.assertLess(cs.index("tick freeze"), len(cs)-257)

    def test_reject_unverified_blocked_layout(self):
        with self.assertRaisesRegex(ValueError, "target-specific"):
            commands(ORIGIN, "full_output", "mixed")


if __name__ == "__main__":
    unittest.main()
