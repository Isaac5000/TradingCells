"""Mixed-grid construction and fail-closed verification."""
import unittest
from collections import Counter
from mixed_machine_grid import COUNT, EDGE, LAYERS, ORIGIN, commands, layers, positions, summarize, verify_transition
from mobfarm_targets import mixed_targets, module_snbt
import generator_matrix as generators


class MixedGridTests(unittest.TestCase):
    def test_grid_geometry_and_commands(self):
        self.assertEqual(len(positions(ORIGIN)), COUNT)
        self.assertEqual(COUNT, 405)
        self.assertEqual(Counter(p[1] for p in positions(ORIGIN)), {y:81 for y in range(80,85)})
        cs = commands(ORIGIN)
        self.assertEqual(cs.count("tick freeze"), 1)
        self.assertEqual(cs[-1], "tick unfreeze")
        self.assertTrue(all(len(c.encode()) < 1024 for c in cs))
        placed = set()
        for cmd in cs:
            if cmd.startswith("setblock "):
                p = tuple(map(int,cmd.split()[1:4]))
                self.assertNotIn(p,placed)
                placed.add(p)
            elif cmd.startswith("clone "):
                x,y,z,xx,yy,zz,dx,dy,dz = map(int,cmd.split()[1:10])
                src = {(a,b,c) for a in range(x,xx+1) for b in range(y,yy+1) for c in range(z,zz+1)}
                dst = {(a+dx-x,b+dy-y,c+dz-z) for a,b,c in src}
                self.assertTrue(src <= placed)
                self.assertFalse(dst & placed)
                placed |= dst
        self.assertEqual(placed, positions(ORIGIN))

    def test_mixed_layer_covers_all_families(self):
        layer, pos = layers(ORIGIN)[3]
        targets = mixed_targets(pos, EDGE)
        self.assertTrue(layer.mixed)
        self.assertEqual(len(set(t.family for t in targets.values())),21)
        cs = commands(ORIGIN)
        for (x,y,z), profile in targets.items():
            self.assertEqual(cs.count(f"data merge block {x} {y} {z} {{Slot2:{module_snbt(profile)}}}"),1)

    def test_missing_position_rejected(self):
        with self.assertRaisesRegex(ValueError,"positions"):
            summarize({},ORIGIN)

    def test_wrong_layer_rejected(self):
        with self.assertRaisesRegex(ValueError,"layer"):
            verify_transition({}, {}, ORIGIN)

    def test_layer_substitution_rejected(self):
        before = {layer.name:{p:None for p in layer.module.positions(pos,edge=EDGE)}
                  for layer,pos in layers(ORIGIN)}
        after = {name:dict(data) for name,data in before.items()}
        after[LAYERS[0].name].pop(ORIGIN)
        with self.assertRaisesRegex(ValueError,"positions"):
            verify_transition(before,after,ORIGIN)

    def test_combined_oracles_and_resource_conservation(self):
        from test_generator_matrix import fixture as gen_fixture
        from test_quarry_matrix import fixture as quarry_fixture
        from test_mobfarm_matrix import fixture as farm_fixture

        def grid_fixture(cycles):
            result = {}
            for layer, pos in layers(ORIGIN):
                px, py, pz = pos
                if layer.module.__name__ == "generator_matrix":
                    source = gen_fixture(layer.state, cycles*20)
                elif layer.module.__name__ == "quarry_matrix":
                    source = quarry_fixture(layer.state, cycles)
                else:
                    source = farm_fixture(layer.state, cycles)
                targets = mixed_targets(pos, EDGE) if layer.mixed else {}
                for x in range(EDGE):
                    for z in range(EDGE):
                        dst = (px+x, py, pz+z)
                        entity = source[(ORIGIN[0]+x, ORIGIN[1], ORIGIN[2]+z)]
                        if layer.mixed:
                            profile = targets[dst]
                            essence = entity["Slot2"]["components"]["minecraft:custom_data"]["TradingCellsEssence"]
                            essence.update(Type=profile.entity_id, State=profile.state)
                            entity["StoredExperience"] = profile.min_xp*cycles
                        result[dst] = entity
            return result

        a = summarize(grid_fixture(4), ORIGIN)
        data = grid_fixture(10)
        b = summarize(data, ORIGIN)
        report = verify_transition(a, b, ORIGIN)
        self.assertEqual(sum(x["machines"] for x in report.values()), COUNT)
        self.assertEqual(report["generator_blocked"]["total_fe_generated"], 0)
        self.assertEqual(report["generator_active"]["total_fe_generated"], 81*6*20*4)
        self.assertEqual(report["quarry_active"]["completed_cycles"], 81*6)
        self.assertEqual(report["zombie_active"]["xp"], 81*6*5)
        self.assertEqual(len(report["mixed_xp_only"]["families"]), 21)
        self.assertEqual(report["mixed_xp_only"]["items"], 0)
        self.assertEqual(report["mixed_xp_only"]["families"]["creaking"]["xp"], 0)
        data[(64,81,64)]["Slot3"]["count"] = 1
        with self.assertRaisesRegex(ValueError,"production"):
            summarize(data, ORIGIN)

    def test_sized_generator_contract_and_default_unchanged(self):
        ps = generators.positions(ORIGIN,edge=EDGE)
        def fixture(elapsed):
            return {p:{"id":generators.GENERATOR, "StoredFE":4*elapsed,
                       "BurnRemaining":16000-elapsed,"BurnTotal":16000,
                       "Fuel":{"id":generators.FUEL,"count":63}} for p in ps}
        before = generators.summarize(fixture(100),ORIGIN,"active",edge=EDGE)
        after = generators.summarize(fixture(200),ORIGIN,"active",edge=EDGE)
        self.assertEqual(generators.verify_transition(before,after,"active",edge=EDGE)["total_fe_generated"],32400)
        with self.assertRaisesRegex(ValueError,"positions"):
            generators.summarize(fixture(100),ORIGIN,"active")
        with self.assertRaisesRegex(ValueError,"matrix"):
            generators.verify_transition(before,after,"active")
        with self.assertRaisesRegex(ValueError,"positive"):
            generators.positions(ORIGIN,edge=0)


if __name__ == "__main__":
    unittest.main()
