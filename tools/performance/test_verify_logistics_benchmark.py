"""Independent saved-world verification regressions."""
import unittest

from verify_logistics_benchmark import (
    PIPE_ID, TOTAL_XP, UPGRADE_ID, expected_positions, summarize, verify_transition,
)

ORIGIN = (-513, 80, 511)
COUNT = 1024


def fixture(active=True, sink_xp=100):
    pipes, source, sink = expected_positions(ORIGIN, COUNT)
    entities = {position: {"id": PIPE_ID} for position in pipes}
    entities[ORIGIN].update({
        "LogisticsFacenorth": {"Mode": "extract" if active else "none", "ExplicitMode": 1, "UpgradeTier": 4},
        "Upgradenorth0": {"id": UPGRADE_ID, "count": 1},
    })
    entities[(sink[0], sink[1], sink[2] - 1)]["LogisticsFacesouth"] = {"Mode": "insert", "ExplicitMode": 1}
    entities[source] = {"id": "trading_cells:experience_storage", "StoredExperience": TOTAL_XP - sink_xp}
    entities[sink] = {"id": "trading_cells:arcane_infuser", "FillExperienceStorage": 1, "StoredExperience": sink_xp}
    return entities, source, sink


class SavedLogisticsTests(unittest.TestCase):
    def test_active_balanced(self):
        initial, _, _ = fixture(sink_xp=100)
        final, _, _ = fixture(sink_xp=200)
        self.assertEqual(verify_transition(summarize(initial, ORIGIN, COUNT, True),
                                           summarize(final, ORIGIN, COUNT, True), True), 100)

    def test_idle_balanced(self):
        entities, _, _ = fixture(False, 0)
        state = summarize(entities, ORIGIN, COUNT, False)
        self.assertEqual(verify_transition(state, state, False), 0)

    def test_reject_inactive_active_case(self):
        entities, _, _ = fixture()
        state = summarize(entities, ORIGIN, COUNT, True)
        with self.assertRaisesRegex(ValueError, "Unexpected movement"):
            verify_transition(state, state, True)

    def test_reject_duplicated_or_lost_experience(self):
        for change in (-1, 1):
            entities, source, _ = fixture()
            entities[source]["StoredExperience"] += change
            with self.assertRaisesRegex(ValueError, "balance"):
                summarize(entities, ORIGIN, COUNT, True)

    def test_reject_missing_pipe(self):
        entities, _, _ = fixture()
        del entities[ORIGIN]
        with self.assertRaisesRegex(ValueError, "pipes missing"):
            summarize(entities, ORIGIN, COUNT, True)

    def test_reject_wrong_modes(self):
        entities, _, sink = fixture()
        entities[(sink[0], sink[1], sink[2] - 1)]["LogisticsFacesouth"]["Mode"] = "none"
        with self.assertRaisesRegex(ValueError, "Destination face"):
            summarize(entities, ORIGIN, COUNT, True)

    def test_reject_missing_upgrade(self):
        entities, _, _ = fixture()
        del entities[ORIGIN]["Upgradenorth0"]
        with self.assertRaisesRegex(ValueError, "upgrade"):
            summarize(entities, ORIGIN, COUNT, True)

    def test_reject_blocked_receiver(self):
        entities, _, sink = fixture()
        entities[sink]["FillExperienceStorage"] = 0
        with self.assertRaisesRegex(ValueError, "Receiver"):
            summarize(entities, ORIGIN, COUNT, True)

    def test_reject_idle_with_movement(self):
        entities, _, _ = fixture(False, 1)
        with self.assertRaisesRegex(ValueError, "Idle"):
            summarize(entities, ORIGIN, COUNT, False)

    def test_coordinates_cross_region_boundaries(self):
        pipes, source, sink = expected_positions(ORIGIN, COUNT)
        self.assertEqual(len(pipes), COUNT)
        self.assertEqual(source, (-513, 80, 510))
        self.assertEqual(sink, (-482, 80, 543))
        self.assertEqual({(x // 512, z // 512) for x, _, z in pipes},
                         {(-2, 0), (-2, 1), (-1, 0), (-1, 1)})


if __name__ == "__main__":
    unittest.main()
