"""Tests for a deterministic 256-generator active/blocked workload."""
import unittest

from generator_matrix import (
    BURN_TICKS, CAPACITY, COUNT, FE_PER_TICK, FUEL, FUEL_COUNT, GENERATOR,
    ORIGIN, commands, positions, summarize, verify_transition,
)


def fixture(state, elapsed=100):
    energy = CAPACITY if state == "blocked" else FE_PER_TICK * elapsed
    remaining = BURN_TICKS if state == "blocked" else BURN_TICKS - elapsed
    return {pos: {"id": GENERATOR, "StoredFE": energy, "BurnRemaining": remaining,
                  "BurnTotal": BURN_TICKS, "Fuel": {"id": FUEL, "count": FUEL_COUNT}}
            for pos in positions(ORIGIN)}


class GeneratorMatrixTests(unittest.TestCase):
    def test_clone_commands_cover_exact_matrix_without_overlap(self):
        for state in ("active", "blocked"):
            workload = commands(ORIGIN, state)
            filled = {ORIGIN}
            for command in workload:
                if not command.startswith("clone "):
                    continue
                x,y,z,xx,yy,zz,dx,dy,dz = map(int, command.split()[1:10])
                sources = {(a,b,c) for a in range(x,xx+1) for b in range(y,yy+1) for c in range(z,zz+1)}
                destinations = {(a+dx-x,b+dy-y,c+dz-z) for a,b,c in sources}
                self.assertTrue(sources <= filled)
                self.assertFalse(destinations & filled)
                filled |= destinations
            self.assertEqual(filled, positions(ORIGIN))
            self.assertEqual(len(filled), COUNT)
            self.assertLess(workload.index("tick freeze"), workload.index(next(c for c in workload if c.startswith("setblock "))))
            self.assertEqual(workload[-1], "tick unfreeze")

    def test_all_active_generators_advance(self):
        before = summarize(fixture("active", 100), ORIGIN, "active")
        after = summarize(fixture("active", 300), ORIGIN, "active")
        report = verify_transition(before, after, "active")
        self.assertEqual(report["total_fe_generated"], 256 * 800)
        self.assertEqual(report["min_fe_generated_per_machine"], 800)

    def test_blocked_generators_preserve_fuel(self):
        before = summarize(fixture("blocked"), ORIGIN, "blocked")
        self.assertEqual(verify_transition(before, before.copy(), "blocked")["total_fe_generated"], 0)

    def test_reject_active_not_producing(self):
        with self.assertRaisesRegex(ValueError, "not producing"):
            summarize(fixture("active", 0), ORIGIN, "active")

    def test_reject_nonadvancing_machine(self):
        before = summarize(fixture("active", 100), ORIGIN, "active")
        after = summarize(fixture("active", 300), ORIGIN, "active")
        after[ORIGIN] = before[ORIGIN]
        with self.assertRaisesRegex(ValueError, "Unexpected"):
            verify_transition(before, after, "active")

    def test_reject_missing_generator(self):
        data = fixture("active")
        del data[ORIGIN]
        with self.assertRaisesRegex(ValueError, "positions"):
            summarize(data, ORIGIN, "active")

    def test_reject_wrong_fuel(self):
        data = fixture("active")
        data[ORIGIN]["Fuel"]["id"] = "minecraft:stone"
        with self.assertRaisesRegex(ValueError, "fuel"):
            summarize(data, ORIGIN, "active")

    def test_reject_energy_loss_or_duplication(self):
        for delta in (-4, 4):
            data = fixture("active")
            data[ORIGIN]["StoredFE"] += delta
            with self.assertRaisesRegex(ValueError, "resource balance"):
                summarize(data, ORIGIN, "active")

    def test_reject_fuel_use_while_blocked(self):
        data = fixture("blocked")
        data[ORIGIN]["BurnRemaining"] -= 1
        with self.assertRaisesRegex(ValueError, "resource balance"):
            summarize(data, ORIGIN, "blocked")

    def test_reject_active_that_fills_buffer(self):
        data = fixture("active", CAPACITY // FE_PER_TICK)
        with self.assertRaisesRegex(ValueError, "already full"):
            summarize(data, ORIGIN, "active")


if __name__ == "__main__":
    unittest.main()
