"""Independent conservation and isolation checks for automation cells."""
import unittest

from automation_matrix import (
    ORIGIN, COUNT, PARTS, BOTTLES, XP_TOTAL, CAPACITOR, RECIPE, BURN_TICKS,
    FUEL, cells, part_positions, positions, commands, summarize, verify_transition,
)


def fixture(produced=10, elapsed=100):
    result = {}
    for cell in cells(ORIGIN):
        pos = part_positions(cell)
        parts = {name: {"id": spec[1]} for name,spec in PARTS.items()}
        remaining = BOTTLES-produced
        parts["input"]["Items"] = [
            {"Slot":i,"id":"minecraft:glass_bottle","count":min(64,remaining-i*64)}
            for i in range((remaining+63)//64)]
        parts["chest"]["Items"] = [{"Slot":0,"id":"minecraft:experience_bottle","count":produced}]
        parts["infuser"].update(InventoryVersion=2,LockedRecipe=RECIPE,
                               FillExperienceStorage=0,StoredExperience=0)
        parts["xp"]["StoredExperience"] = XP_TOTAL-11*produced
        parts["pipe"].update(LogisticsFaceeast={"Mode":"extract","ExplicitMode":1},
                             LogisticsFacewest={"Mode":"insert","ExplicitMode":1},
                             UpgradeSlotsVersion=2)
        parts["generator"].update(Fuel={"id":"minecraft:coal_block","count":FUEL},
                                  StoredFE=4,BurnTotal=BURN_TICKS,BurnRemaining=BURN_TICKS-elapsed)
        charge = min(1024,4*elapsed-4)
        parts["station"].update(StoredFE=4*elapsed-4-charge,Slot1={
            "id":CAPACITOR,"count":1,"components":{"minecraft:custom_data":{
                "TradingCellsFE":charge,"TradingCellsFEVersion":2}}})
        result.update({pos[name]:data for name,data in parts.items()})
    return result


class AutomationMatrixTests(unittest.TestCase):
    def test_cells_and_commands(self):
        self.assertEqual(len(cells(ORIGIN)),64)
        self.assertEqual(len(positions(ORIGIN)),512)
        cs = commands(ORIGIN)
        self.assertEqual(cs.count("tick freeze"),1)
        self.assertEqual(cs[-1],"tick unfreeze")
        self.assertTrue(all(len(c.encode())<1024 and c.count("{")==c.count("}") for c in cs))
        self.assertEqual(sum(c.startswith("clone ") for c in cs),6)

    def test_conservation(self):
        a,b = (summarize(fixture(n,t),ORIGIN) for n,t in ((10,100),(50,500)))
        r=verify_transition(a,b)
        self.assertEqual(r["bottles"],COUNT*40)
        self.assertEqual(r["xp_consumed"],COUNT*40*11)
        self.assertEqual(r["fe_generated"],COUNT*400*4)
        self.assertEqual(r["chest_bottles"],COUNT*40)

    def test_missing_part(self):
        d=fixture()
        del d[ORIGIN]
        with self.assertRaisesRegex(ValueError,"positions"):
            summarize(d,ORIGIN)

    def test_wrong_pipe(self):
        d=fixture()
        d[part_positions(ORIGIN)["pipe"]]["LogisticsFaceeast"]["Mode"]="none"
        with self.assertRaisesRegex(ValueError,"face"):
            summarize(d,ORIGIN)

    def test_empty_upgrade_slots_and_real_upgrade(self):
        d=fixture()
        pipe=d[part_positions(ORIGIN)["pipe"]]
        pipe["Upgradeeast0"]={}
        summarize(d,ORIGIN)
        pipe["Upgradeeast0"]={"id":"trading_cells:diamond_pipe_upgrade","count":1}
        with self.assertRaisesRegex(ValueError,"upgrade"):
            summarize(d,ORIGIN)

    def test_bottle_duplication(self):
        d=fixture()
        d[part_positions(ORIGIN)["chest"]]["Items"][0]["count"]+=1
        with self.assertRaisesRegex(ValueError,"conservation"):
            summarize(d,ORIGIN)

    def test_xp_loss(self):
        d=fixture()
        d[part_positions(ORIGIN)["xp"]]["StoredExperience"]-=1
        with self.assertRaisesRegex(ValueError,"conservation"):
            summarize(d,ORIGIN)

    def test_energy_duplication(self):
        d=fixture()
        d[part_positions(ORIGIN)["station"]]["StoredFE"]+=1
        with self.assertRaisesRegex(ValueError,"FE conservation"):
            summarize(d,ORIGIN)

    def test_wrong_item(self):
        d=fixture()
        d[part_positions(ORIGIN)["input"]]["Items"][0]["id"]="minecraft:diamond"
        with self.assertRaisesRegex(ValueError,"Unexpected item"):
            summarize(d,ORIGIN)

    def test_no_progress(self):
        a=summarize(fixture(),ORIGIN)
        with self.assertRaisesRegex(ValueError,"progress"):
            verify_transition(a,a)


if __name__=="__main__":
    unittest.main()
