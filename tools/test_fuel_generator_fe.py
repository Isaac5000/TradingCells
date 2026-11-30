#!/usr/bin/env python3
"""FE generator + portable battery + weapon migration: static regression suite."""
from __future__ import annotations

import json
import math
import re
import unittest
import zipfile
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "src/main/resources/assets/trading_cells"
MODEL = ASSETS / "models/block/fuel_generator.json"
TEX = ASSETS / "textures/block/energy"
SRC = ROOT / "src/main/java/com/cosmocraft/trading_cells"
COMBAT = SRC / "feature/combat"
ENERGY = SRC / "feature/energy"
MC = ENERGY / "adapters/minecraft"
WEAPONS = COMBAT / "adapters/minecraft"
REG = ENERGY / "adapters/output/EnergyRegistrationAdapter.java"
CLIENT = ENERGY / "adapters/output/client/EnergyClientRegistration.java"
CAPABILITIES = SRC / "feature/energy/adapters/bootstrap/EnergyPlugin.java"
GAME_TEST = ROOT / "src/gameTest/java/com/cosmocraft/trading_cells/gametest/feature/combat/StormGameTests.java"
GENERATORS = ROOT / "tools/generate_fuel_generator_resources.py"
MAIN_GENERATOR = ROOT / "tools/generate_storm_resources.py"

class FuelGeneratorAndFERegression(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.model = json.loads(MODEL.read_text(encoding="utf-8"))
        cls.elements = cls.model["elements"]

    def test_one_full_cube_six_faces_no_internal_geometry(self):
        self.assertEqual(self.model["parent"], "minecraft:block/block")
        self.assertTrue(self.model["ambientocclusion"])
        self.assertEqual(len(self.elements), 1)
        cube = self.elements[0]
        self.assertEqual(cube["name"], "single full cube FE generator")
        self.assertEqual(cube["from"], [0, 0, 0])
        self.assertEqual(cube["to"], [16, 16, 16])
        self.assertEqual(set(cube["faces"]),
                         {"north", "south", "east", "west", "up", "down"})
        self.assertEqual(len(cube["faces"]), 6)
        expected = {
            "north": "#front", "south": "#port",
            "west": "#port", "east": "#port",
            "up": "#top", "down": "#bottom",
        }
        for face, texture in expected.items():
            self.assertEqual(cube["faces"][face]["texture"], texture)
            self.assertEqual(cube["faces"][face]["uv"], [0, 0, 16, 16])
        self.assertEqual(self.model["textures"]["particle"],
                         self.model["textures"]["port"])
        # No extra cube can hide faces, create overlap or reintroduce Z-fighting.

    def test_full_block_shape_is_shared_by_selection_collision_and_shadows(self):
        block=(MC/"FuelGeneratorBlock.java").read_text(encoding="utf-8")
        reg=REG.read_text(encoding="utf-8")
        self.assertIn("private static final VoxelShape FULL_CUBE = Shapes.block()",block)
        self.assertIn("getShape(",block)
        self.assertIn("getCollisionShape(",block)
        self.assertIn("getOcclusionShape(",block)
        self.assertEqual(block.count("return FULL_CUBE;"),3)
        self.assertIn("getLightDampening(BlockState state)",block)
        self.assertIn("return 15;",block)
        self.assertIn("propagatesSkylightDown(BlockState state)",block)
        self.assertIn("return false;",block)
        self.assertIn("return 0.2F;",block)
        self.assertIn('MachineBlockProperties.villagerShadowed("fuel_generator")',reg)
        self.assertNotIn('MachineBlockProperties.villager("fuel_generator")',reg)
        self.assertIn("fuel_generator_full_cube_collision_and_shading",
                      GAME_TEST.read_text(encoding="utf-8"))

    def test_fe_port_pixels_symmetrical_and_not_stretched(self):
        from PIL import ImageOps
        with Image.open(TEX/"fuel_generator_port.png") as image:
            self.assertEqual(image.size,(16,16))
            self.assertEqual(image.getchannel("A").getextrema(),(255,255))
            self.assertEqual(image.tobytes(),ImageOps.mirror(image).tobytes())
            self.assertEqual(image.tobytes(),ImageOps.flip(image).tobytes())
            self.assertEqual(image.getpixel((7,7)),(43,217,232,255))
            self.assertEqual(image.getpixel((7,5)),(20,115,137,255))
            self.assertEqual(image.getpixel((5,7)),(20,115,137,255))
        generator=GENERATORS.read_text(encoding="utf-8")
        self.assertIn('("south", "port")',generator)
        self.assertIn('("east", "port")',generator)
        self.assertIn('("west", "port")',generator)
        self.assertIn("Exactly one full cube",generator)
        self.assertNotIn('box("compact heat exhaust"',generator)
        # The existing output energy capability works on every side.
        registry=CAPABILITIES.read_text(encoding="utf-8")
        self.assertIn("(generator, side) -> generator.energyHandler()",registry)
        entity=(MC/"FuelGeneratorBlockEntity.java").read_text(encoding="utf-8")
        self.assertIn("for (Direction direction : Direction.values())",entity)

    def test_four_opaque_pixel_art_textures_no_stretched_faces(self):
        self.assertEqual(set(self.model["textures"])-{"particle"},
                         {"front","port","top","bottom"})
        for name,texture in self.model["textures"].items():
            if name == "particle":continue
            filename=TEX/(texture.rsplit("/",1)[-1]+".png")
            self.assertTrue(filename.is_file(),filename)
            with Image.open(filename) as image:
                self.assertEqual(image.size,(16,16))
                self.assertEqual(image.mode,"RGBA")
                self.assertEqual(image.getchannel("A").getextrema(),(255,255))
        # Black/graphite/cyan body, with warm pixels exclusively inside
        # the lower combustion chamber. No copper borders or magenta.
        import sys
        sys.path.insert(0, str(ROOT/"tools"))
        from generate_storm_station_model import P as station_palette
        from generate_fuel_generator_resources import BLOCK_COLORS
        for key,value in station_palette.items():
            self.assertEqual(BLOCK_COLORS[key],value,key)
        for material in ("front","port","top","bottom"):
            with Image.open(TEX/f"fuel_generator_{material}.png") as image:
                for y in range(16):
                    for x in range(16):
                        r,g,b,a=image.getpixel((x,y))
                        if not r <= g <= b:
                            self.assertEqual(material,"front")
                            self.assertTrue(3 <= x <= 12 and 9 <= y <= 12)
                            self.assertIn((r,g,b,a),[BLOCK_COLORS[k] for k in
                                ("fire","ember","fire_bright","fire_deep")])
        with Image.open(TEX/"fuel_generator_front.png") as image:
            self.assertEqual(image.getpixel((0,0)),(23,30,43,255))
            self.assertEqual(image.getpixel((8,3)),(43,217,232,255))
            self.assertEqual(image.getpixel((7,11)),(255,213,124,255))
            self.assertEqual(image.getpixel((8,12)),(161,67,43,255))
            self.assertEqual(image.getpixel((8,7)),(34,42,56,255))
            self.assertEqual(image.getpixel((4,14)),image.getpixel((11,14)))
            self.assertEqual(image.getpixel((3,10)),(12,17,25,255))
            self.assertEqual(image.getpixel((12,10)),(12,17,25,255))
        with Image.open(TEX/"fuel_generator_top.png") as image:
            self.assertEqual(image.getpixel((7,7)),(43,217,232,255))
        with Image.open(TEX/"fuel_generator_bottom.png") as image:
            self.assertEqual(image.getpixel((7,7)),(34,42,56,255))
        gui=ASSETS/"textures/gui/container/fuel_generator/background.png"
        with Image.open(gui) as image:
            self.assertEqual(image.size,(216,180))
        self.assertIn("gui.trading_cells.fuel_generator.burn",
                      json.loads((ASSETS/"lang/es_es.json").read_text(encoding="utf-8")))

    def test_both_energy_console_guis_have_36_inventory_slot_backings(self):
        # The root cause in screenshots: item icons were rendered on a bare
        # background because the generator did not draw the 36 slot wells.
        for block in ("storm_station", "fuel_generator"):
            path = ASSETS / f"textures/gui/container/{block}/background.png"
            with self.subTest(block=block), Image.open(path) as texture:
                self.assertEqual(texture.size, (216, 180))
                anchors = [(28 + 18 * col, y)
                           for y in (96, 114, 132, 154)
                           for col in range(9)]
                self.assertEqual(len(anchors), 36)
                for x,y in anchors:
                    frame=texture.getpixel((x-1,y-1))
                    center=texture.getpixel((x+8,y+8))
                    self.assertNotEqual(frame,center,
                        msg=f"{block} slot ({x},{y}) has no distinct frame")
                    self.assertTrue(center[3] == 255,
                        msg=f"{block} slot ({x},{y}) has transparent backing")
                # Real active machine input is at 100,45 in BOTH menus.
                self.assertNotEqual(texture.getpixel((99,44)),
                                    texture.getpixel((108,53)),
                                    msg=f"{block} active input needs visible frame")
                # No copper trace may cut behind the energy bar at y=36..40.
                self.assertNotEqual(texture.getpixel((90,40)),
                                    (180,105,65,255),
                                    msg=f"{block} copper art intrudes into FE bar")

    def test_shared_cyberpunk_console_palette_and_combustion_accent(self):
        import sys
        sys.path.insert(0,str(ROOT/"tools"))
        from energy_console_gui import PALETTE, paint_energy_console
        from resource_comparison import resource_matches
        from generate_storm_station_model import P as block_palette
        from generate_fuel_generator_resources import BLOCK_COLORS
        self.assertEqual(PALETTE,block_palette)
        self.assertEqual(PALETTE,{k:BLOCK_COLORS[k] for k in PALETTE})
        for name in ("storm_station","fuel_generator"):
            path=ASSETS/f"textures/gui/container/{name}/background.png"
            self.assertTrue(resource_matches(path.name, path.read_bytes(), paint_energy_console()))
            with Image.open(path) as img:
                self.assertTrue(set(img.get_flattened_data()) <= set(PALETTE.values()))
                self.assertEqual(img.getpixel((12,9)),PALETTE["black"])
                self.assertEqual(img.getpixel((108,7)),PALETTE["black"])
                self.assertEqual(img.getpixel((108,21)),PALETTE["cyan_dim"])
                self.assertEqual(img.getpixel((99,44)),PALETTE["cyan_low"])
                self.assertEqual(img.getpixel((108,53)),PALETTE["panel"])
                self.assertEqual(img.getpixel((108,175)),PALETTE["black"])
        console=(ENERGY/"adapters/output/client/EnergyConsole.java").read_text(encoding="utf-8")
        for color in ("0xFF2BD9E8","0xFF536177","0xFF101924","0xFFEF9F4D"):
            self.assertIn(color,console)
        self.assertIn("EnergyConsole.COMBUSTION",
            (ENERGY/"adapters/output/client/FuelGeneratorScreen.java").read_text(encoding="utf-8"))
        for name in ("StormStationScreen","FuelGeneratorScreen"):
            screen=(ENERGY/f"adapters/output/client/{name}.java").read_text(encoding="utf-8")
            self.assertIn("0xFF2BD9E8",screen)
            self.assertIn("EnergyConsole.drawEnergy(",screen)
            self.assertIn("EnergyConsole.drawSecondary(",screen)
            colors=re.findall(r"0xFF([0-9A-F]{6})",screen)
            for color in colors:
                r,g,b=bytes.fromhex(color)
                if not r <= g <= b:
                    self.assertEqual(name,"FuelGeneratorScreen")
                    self.assertIn(color,("EF9F4D","FFD57C"))

    def test_gui_text_bars_slots_and_inventory_have_separate_y_bands(self):
        # Half-open pixel bands; labels, bars, inputs and inventory cannot
        # overlap at any supported Minecraft GUI scale.
        title=(7,18)
        header_separator=(21,23)
        fe_label=(26,35)
        fe_bar=(35,42)
        input_slot=(44,62)  # including painted 1px border
        bottom_label=(64,73)
        bottom_bar=(74,80)
        inventory_label=(84,93)
        inventory_grid=(95,171)
        bands=[title,header_separator,fe_label,fe_bar,input_slot,
               bottom_label,bottom_bar,inventory_label,inventory_grid]
        for left,right in zip(bands,bands[1:]):
            self.assertLessEqual(left[1],right[0],
                                 msg=f"Energy console bands overlap: {left}, {right}")
        station=(ENERGY/"adapters/output/client/StormStationScreen.java").read_text(encoding="utf-8")
        generator=(ENERGY/"adapters/output/client/FuelGeneratorScreen.java").read_text(encoding="utf-8")
        for screen in (station,generator):
            self.assertIn("46, 170, 26, 9",screen)
            self.assertIn("46, 170, 64, 9",screen)
            self.assertIn("EnergyConsole.drawEnergy(graphics, leftPos, topPos",screen)
            self.assertIn("EnergyConsole.drawSecondary(graphics, leftPos, topPos",screen)
            self.assertIn("inventoryLabelY = 84",screen)
            self.assertIn("0.9F",screen)
            self.assertIn("0.85F",screen)
        self.assertIn("new Slot(container, 0, 100, 45)",
            (MC/"FuelGeneratorMenu.java").read_text(encoding="utf-8"))
        self.assertIn("new Slot(container, i, xs[i], 45)",
            (MC/"StormStationMenu.java").read_text(encoding="utf-8"))
        for lang in ("es_es","en_us"):
            texts=json.loads((ASSETS/f"lang/{lang}.json").read_text(encoding="utf-8"))
            self.assertIn("gui.trading_cells.storm_station.empty",texts)
            self.assertIn("gui.trading_cells.storm_station.battery",texts)
            self.assertIn("%s%%",texts["gui.trading_cells.fuel_generator.burn"])
        console=(ENERGY/"adapters/output/client/EnergyConsole.java").read_text(encoding="utf-8")
        self.assertIn("BAR_X = 62",console)
        self.assertIn("BAR_WIDTH = 92",console)
        self.assertIn("top + 36, 5, stored, capacity, ENERGY",console)
        self.assertIn("top + 75, 4, value, capacity, color",console)
        self.assertIn("graphics.fill(x - 1, y - 1, x + BAR_WIDTH + 1, y + height + 1, FRAME)",console)
        self.assertIn("graphics.fill(x, y, x + BAR_WIDTH, y + height, RECESS)",console)
        self.assertIn("graphics.fill(x, y, x + filled, y + height, color)",console)
        self.assertIn("MachineScreenUtil.scaledProgress(value, capacity, BAR_WIDTH)",console)
        self.assertIn("menu.burnRemaining(), menu.burnTotal(), EnergyConsole.COMBUSTION",generator)
        self.assertIn("MachineScreenUtil.scaledProgress(menu.burnRemaining(), menu.burnTotal(), 100)",generator)
        self.assertIn("burnPercentage",generator)

    def test_model_registration_recipe_loot_and_pickaxe(self):
        state=json.loads((ASSETS/"blockstates/fuel_generator.json").read_text(encoding="utf-8"))
        self.assertEqual(set(state["variants"]),{
            "facing=north","facing=east","facing=south","facing=west"})
        for direction, angle in (("north",0),("east",90),("south",180),("west",270)):
            self.assertEqual(state["variants"]["facing="+direction]["y"],angle)
        item=json.loads((ASSETS/"items/fuel_generator.json").read_text(encoding="utf-8"))
        self.assertEqual(item["model"]["model"],"trading_cells:block/fuel_generator")
        recipe=json.loads((ROOT/"src/main/resources/data/trading_cells/recipe/fuel_generator.json").read_text(encoding="utf-8"))
        self.assertEqual(recipe["result"]["id"],"trading_cells:fuel_generator")
        self.assertEqual(recipe["pattern"],["CRC","IFI","CIC"])
        loot=json.loads((ROOT/"src/main/resources/data/trading_cells/loot_table/blocks/fuel_generator.json").read_text(encoding="utf-8"))
        self.assertIn("trading_cells:fuel_generator",str(loot))
        tag=json.loads((ROOT/"src/main/resources/data/minecraft/tags/block/mineable/pickaxe.json").read_text(encoding="utf-8"))
        self.assertIn("trading_cells:fuel_generator",tag["values"])

    def test_burn_limits_and_server_authoritative_generation(self):
        fuels=(MC/"FuelGeneratorFuels.java").read_text(encoding="utf-8")
        entity=(MC/"FuelGeneratorBlockEntity.java").read_text(encoding="utf-8")
        for token in ("Items.COAL","Items.CHARCOAL","Items.COAL_BLOCK",
                      "Items.BLAZE_ROD","Items.DRIED_KELP_BLOCK",
                      "ItemTags.LOGS","ItemTags.PLANKS"):
            self.assertIn(token,fuels)
        self.assertIn("BUFFER_CAPACITY = 32_000",entity)
        self.assertIn("FE_PER_BURN_TICK = 4",entity)
        self.assertIn("MAX_EXTRACT_PER_TRANSFER = 128",entity)
        self.assertIn("new SimpleEnergyHandler(",entity)
        self.assertIn("BUFFER_CAPACITY, 0, MAX_EXTRACT_PER_TRANSFER",entity)
        self.assertIn("world.getCapability(Capabilities.Energy.BLOCK",entity)
        self.assertIn("Transaction.openRoot()",entity)
        self.assertIn("transaction.commit()",entity)
        self.assertIn("BUFFER_CAPACITY - storedFE() < FE_PER_BURN_TICK",entity)
        self.assertIn("burnRemaining--",entity)
        self.assertIn('out.putInt("BurnRemaining", burnRemaining)',entity)
        self.assertIn('out.putInt("StoredFE", storedFE())',entity)
        self.assertIn("canPlaceItemThroughFace",entity)
        self.assertIn("FuelGeneratorMenu(",entity)

    def test_normal_furnace_fuels_match_minecraft_263_and_fe_arithmetic(self):
        # Minecraft 26.3 ships these burn-time providers as built-in data.
        # The mod uses the normal-furnace context (reduction divisor 1).
        source=(MC/"FuelGeneratorFuels.java").read_text(encoding="utf-8")
        entity=(MC/"FuelGeneratorBlockEntity.java").read_text(encoding="utf-8")
        self.assertIn("FE_PER_BURN_TICK = 4",entity)
        expected={
            "time_coal":1600, "time_coal_block":16000,
            "time_blaze_rod":2400, "time_dried_kelp_block":4001,
            "time_wood_blocks":300, "time_dry_plants":100,
            "time_bamboo":50,
        }
        for line in (
            "fuel.is(Items.COAL_BLOCK)) { return 16_000; }",
            "fuel.is(Items.COAL) || fuel.is(Items.CHARCOAL)) { return 1_600; }",
            "fuel.is(Items.BLAZE_ROD)) { return 2_400; }",
            "fuel.is(Items.DRIED_KELP_BLOCK)) { return 4_001; }",
            "fuel.is(ItemTags.LOGS) || fuel.is(ItemTags.PLANKS)) { return 300; }",
            "fuel.is(Items.BAMBOO)) { return 50; }",
            "fuel.is(Items.STICK)) { return 100; }",
        ):
            self.assertIn(line,source)
        # Match the actual game distribution when the patched game jar is
        # present. No internet dependency; skip only the external comparison
        # on a source-only checkout (local checks above still run).
        jar=ROOT/"build/moddev/artifacts/minecraft-patched-26.3.0.103.jar"
        if jar.is_file():
            with zipfile.ZipFile(jar) as game:
                prefix="data/minecraft/context_int_provider/cooking/"
                for key,ticks in expected.items():
                    doc=json.loads(game.read(prefix+key+".json"))
                    self.assertEqual(doc["left"],ticks,key)
                    self.assertEqual(doc["type"],"minecraft:div",key)
                self.assertEqual(json.loads(game.read(prefix+
                    "normal_burn_time_reduction_factor.json")),1)
        self.assertEqual(expected["time_coal"]*4,6400)
        battery_capacity=1024
        self.assertEqual(expected["time_coal"]*4/battery_capacity,6.25)
        self.assertEqual(battery_capacity/4,256)
        self.assertEqual(expected["time_coal"]*4/4,1600)
        self.assertEqual(expected["time_bamboo"]*4,200)
        self.assertEqual(expected["time_dried_kelp_block"]*4,16004)
        self.assertEqual(expected["time_coal_block"]*4,64000)
        # The output can exceed buffer capacity because burn pauses at a
        # full buffer; total theoretical yield is not a single stored burst.
        self.assertIn("BUFFER_CAPACITY - storedFE() < FE_PER_BURN_TICK",entity)

    def test_capabilities_item_and_block_and_fe_transactional(self):
        registrations=CAPABILITIES.read_text(encoding="utf-8")
        self.assertIn("Capabilities.Energy.ITEM",registrations)
        self.assertIn("import com.cosmocraft.trading_cells.feature.energy.adapters.minecraft.VoltaicEnergyHandler;",registrations)
        self.assertIn("new VoltaicEnergyHandler(access)",registrations)
        self.assertIn("EnergyRegistrationAdapter.CAPACITOR.get()",registrations)
        self.assertIn("EnergyRegistrationAdapter.GENERATOR_ENTITY.get()",registrations)
        self.assertIn("(generator, side) -> generator.energyHandler()",registrations)
        item=(MC/"VoltaicEnergyHandler.java").read_text(encoding="utf-8")
        self.assertIn("implements EnergyHandler",item)
        self.assertIn("ItemAccess access",item)
        self.assertIn("access.exchange(ItemResource.of(replacement), 1, transaction)",item)
        self.assertIn("access.getResource().toStack()",item)
        self.assertIn("StormChargeData.setCharge(",item)

    def test_legacy_energy_migrates_in_place_with_other_components(self):
        code=(ENERGY/"adapters/api/StormChargeData.java").read_text(encoding="utf-8")
        self.assertIn('FE = "TradingCellsFE"',code)
        self.assertIn('LEGACY = "TradingCellsStormCharge"',code)
        self.assertIn("tag.contains(FE) ? tag.getIntOr(FE, 0) : tag.getIntOr(LEGACY, 0)",code)
        self.assertIn("tag.remove(LEGACY)",code)
        self.assertIn("CustomData.of(tag)",code)
        self.assertIn("var access = ItemAccess.forStack(battery)",code)
        self.assertIn("access.getCapability(Capabilities.Energy.ITEM)",code)
        self.assertIn("setCharge(battery, charge(access.getResource().toStack()))",code)

    def test_scaled_capacity_weapon_cost_and_legacy_migration(self):
        rules=(ENERGY/"domain/model/StormChargeRules.java").read_text(encoding="utf-8")
        data=(ENERGY/"adapters/api/StormChargeData.java").read_text(encoding="utf-8")
        weapon=(WEAPONS/"StormWeaponItem.java").read_text(encoding="utf-8")
        baton=(WEAPONS/"ElectricBatonItem.java").read_text(encoding="utf-8")
        welder=(WEAPONS/"ElectricArcWelderItem.java").read_text(encoding="utf-8")
        station=(MC/"StormStationBlockEntity.java").read_text(encoding="utf-8")
        self.assertIn("FE_PER_USE = 4",rules)
        self.assertIn("LEGACY_CAPACITY = 256",rules)
        self.assertIn("CAPACITY = LEGACY_CAPACITY * FE_PER_USE",rules)
        for token in ('ENERGY_VERSION = "TradingCellsFEVersion"',
                      "CURRENT_ENERGY_VERSION = 2",
                      "tag.getIntOr(ENERGY_VERSION, 0) < CURRENT_ENERGY_VERSION",
                      "StormChargeRules.LEGACY_CAPACITY",
                      "* StormChargeRules.FE_PER_USE",
                      "tag.putInt(ENERGY_VERSION, CURRENT_ENERGY_VERSION)",
                      "tag.remove(LEGACY)"):
            self.assertIn(token,data)
        self.assertIn("EnchantmentHelper.processDurabilityChange(level, weapon, 1)",weapon)
        self.assertIn("* StormChargeRules.FE_PER_USE;",weapon)
        self.assertIn("Math.ceilDiv(missingFE, StormChargeRules.FE_PER_USE)",weapon)
        self.assertIn("properties.durability(StormChargeRules.LEGACY_CAPACITY)",weapon)
        self.assertIn(">= StormChargeRules.FE_PER_USE",baton)
        self.assertIn("< StormChargeRules.FE_PER_USE",welder)
        self.assertIn("BUFFER_CAPACITY = 4096",station)
        self.assertIn("MAX_FE_INPUT_PER_TRANSFER = 1024",station)
        self.assertIn("FE_PER_OPERATION = 64",station)
        self.assertIn("CHARGE_INTERVAL_TICKS = 5",station)
        self.assertIn("StormChargeData.consumeFE(battery, spent)",weapon)
        test=GAME_TEST.read_text(encoding="utf-8")
        self.assertIn("storm_energy_balance_complete_capacitor",test)
        self.assertIn("TradingCellsFEVersion",test)
        self.assertIn("Old battery fractional charge",test) if "Old battery fractional charge" in test else self.assertIn("Legacy charge preserves fullness",test)

    def test_station_charges_through_real_item_fe_and_weapons_consume_fe(self):
        station=(MC/"StormStationBlockEntity.java").read_text(encoding="utf-8")
        weapon=(WEAPONS/"StormWeaponItem.java").read_text(encoding="utf-8")
        self.assertIn("var access = ItemAccess.forStack(battery)",station)
        self.assertIn("access.getCapability(Capabilities.Energy.ITEM)",station)
        self.assertIn("StormChargeData.setCharge(battery, StormChargeData.charge(access.getResource().toStack()))",station)
        self.assertIn("receiver.insert(usable, transaction)",station)
        self.assertIn("energy.set(storedFE() - usable)",station)
        self.assertIn("StormChargeData.consumeFE(battery, spent)",weapon)
        self.assertIn("setBattery(weapon, battery)",weapon)
        for weaponname in ("ElectricBatonItem","ElectricArcWelderItem"):
            self.assertIn("consumeCharge(",(WEAPONS/(weaponname+".java")).read_text(encoding="utf-8"))

    def test_generator_registered_menu_and_creative(self):
        reg=REG.read_text(encoding="utf-8")
        self.assertIn('Registration.BLOCKS.register("fuel_generator"',reg)
        self.assertIn('Registration.ITEMS.register("fuel_generator"',reg)
        self.assertIn('Registration.BLOCK_ENTITY_TYPES.register("fuel_generator"',reg)
        self.assertIn('Registration.MENU_TYPES.register("fuel_generator"',reg)
        self.assertIn("GENERATOR_ITEM.get()", (SRC/"platform/neoforge/registration/CreativeTabRegistration.java").read_text(encoding="utf-8"))
        self.assertIn("FuelGeneratorScreen::new",CLIENT.read_text(encoding="utf-8"))
        menu=(MC/"FuelGeneratorMenu.java").read_text(encoding="utf-8")
        self.assertIn("new SimpleContainer(1)",menu)
        self.assertIn("new SimpleContainerData(4)",menu)
        self.assertIn("FuelGeneratorFuels.burnTicks(stack) > 0",menu)
        self.assertIn("addStandardInventorySlots(inventory, 28, 96)",menu)

    def test_multiblock_flow_and_transactions_tested_in_gametest(self):
        code=GAME_TEST.read_text(encoding="utf-8")
        for text in ("storm_capacitor_neoforge_fe_capability",
                     "fuel_generator_transaction_and_persistence",
                     "fuel_generator_powers_battery_station",
                     "handler.insert(20, tx)","handler.extract(9, tx)",
                     "generator.processTick();","charger.processTick();"):
            self.assertIn(text,code)

    def test_regeneration_is_wired_into_main_pipeline_and_gradle(self):
        self.assertIn("generate_fuel_generator_resources()",
                      MAIN_GENERATOR.read_text(encoding="utf-8"))
        gradle=(ROOT/"build.gradle").read_text(encoding="utf-8")
        self.assertIn("checkFuelGeneratorFEAssets",gradle)
        self.assertIn("testFuelGeneratorFE",gradle)
        self.assertIn("dependsOn tasks.named('checkFuelGeneratorFEAssets')",gradle)


if __name__=="__main__":
    unittest.main()
