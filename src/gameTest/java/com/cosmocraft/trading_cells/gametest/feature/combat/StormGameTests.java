package com.cosmocraft.trading_cells.gametest.feature.combat;

import com.cosmocraft.trading_cells.feature.energy.adapters.output.EnergyRegistrationAdapter;

import com.cosmocraft.trading_cells.feature.combat.adapters.input.StormLightningEvents;
import com.cosmocraft.trading_cells.feature.combat.adapters.minecraft.*;
import com.cosmocraft.trading_cells.feature.energy.adapters.minecraft.*;
import com.cosmocraft.trading_cells.feature.energy.adapters.api.StormChargeData;
import com.cosmocraft.trading_cells.feature.combat.adapters.output.CombatRegistrationAdapter;
import com.cosmocraft.trading_cells.feature.energy.domain.model.StormChargeRules;
import com.cosmocraft.trading_cells.gametest.shared.GameTestCase;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

public final class StormGameTests {
    private static final BlockPos POS = new BlockPos(2, 1, 2);
    // Centered inside a 33 x 8 x 33 fixture, beyond neighboring explosion reach.
    private static final BlockPos ARENA_POS = new BlockPos(16, 1, 16);
    private static final Identifier COMBAT_ARENA =
            Identifier.fromNamespaceAndPath("trading_cells_gametest", "storm_explosion_arena");
    private StormGameTests() { }
    public static List<GameTestCase> tests() {
        return List.of(new GameTestCase("storm_battery_capacities", 40, StormGameTests::capacities),
                new GameTestCase("storm_energy_balance_complete_capacitor", 40, StormGameTests::energyBalance),
                new GameTestCase("storm_station_fe_persistence", 40, StormGameTests::station),
                new GameTestCase("storm_capacitor_neoforge_fe_capability", 40, StormGameTests::capacitorFE),
                new GameTestCase("fuel_generator_transaction_and_persistence", 40, StormGameTests::generatorFE),
                new GameTestCase("fuel_generator_full_cube_collision_and_shading", 40, StormGameTests::generatorFullCube),
                new GameTestCase("fuel_generator_powers_battery_station", 40, StormGameTests::generatorPowersStation),
                new GameTestCase("storm_station_copper_model_hitbox", 40, StormGameTests::stationHitbox),
                new GameTestCase("storm_inventory_baton_no_sky_lightning", 40, StormGameTests::baton),
                new GameTestCase("storm_welder_charge_per_second", 40, StormGameTests::welder),
                new GameTestCase("storm_reload_eject_and_recipe", 120, StormGameTests::reloadAndUpgrade),
                new GameTestCase("storm_reload_tap_swap_hold_eject", 40, StormGameTests::reloadTapAndHold),
                new GameTestCase("storm_reverse_unload_and_recipes", 40, StormGameTests::reverseUnload),
                new GameTestCase("storm_weapon_charge_durability_enchantments", 40, StormGameTests::chargeDurability),
                new GameTestCase("storm_welder_blocks_melee_and_mining", 40, StormGameTests::noMeleeOrMining),
                new GameTestCase("storm_welder_damage_conversion", 40, StormGameTests::damage),
                new GameTestCase("storm_lethal_hits_raw_loot", 40, StormGameTests::lethalHits, COMBAT_ARENA),
                new GameTestCase("storm_surviving_transformations", 40, StormGameTests::survivingTransformations),
                new GameTestCase("storm_charged_explosion_drop", 100, StormGameTests::explosion, COMBAT_ARENA));
    }
    private static ItemStack battery(int charge) {
        var stack = new ItemStack(EnergyRegistrationAdapter.CAPACITOR.get());
        StormChargeData.setCharge(stack, charge);
        return stack;
    }

    private static void capacitorFE(GameTestHelper h) {
        var cell = EnergyRegistrationAdapter.CAPACITOR.get().getDefaultInstance();
        var legacy = new net.minecraft.nbt.CompoundTag();
        legacy.putInt("TradingCellsStormCharge", 40);
        legacy.putString("UnrelatedUserData", "preserve");
        cell.set(DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(legacy));
        var cellAccess = net.neoforged.neoforge.transfer.access.ItemAccess.forStack(cell);
        var handler = cellAccess.getCapability(Capabilities.Energy.ITEM);
        h.assertTrue(handler != null, "Existing Voltaic Capacitor exposes Energy.ITEM");
        h.assertValueEqual(handler.getAmountAsInt(), 160, "Old 40 units migrate to 160 FE");
        h.assertValueEqual(handler.getCapacityAsInt(), 1024, "Existing battery capacity becomes 1024 FE");
        try (var tx = Transaction.openRoot()) {
            h.assertValueEqual(handler.insert(20, tx), 20, "FE transaction inserts exactly 20");
            h.assertValueEqual(handler.getAmountAsInt(), 180,
                    "Tentative FE remains inside transaction-owned ItemAccess");
            h.assertValueEqual(StormChargeData.charge(cell), 160,
                    "Detached forStack wrapper does not edit original ItemStack");
        }
        h.assertValueEqual(handler.getAmountAsInt(), 160, "Aborted FE transaction rolls back");
        try (var tx = Transaction.openRoot()) {
            h.assertValueEqual(handler.extract(9, tx), 9, "Extract real battery FE");
            tx.commit();
        }
        h.assertValueEqual(handler.getAmountAsInt(), 151, "Committed FE extraction persists");
        // Access.forStack is an isolated one-slot wrapper. The actual station
        // and weapon explicitly commit the replacement resource back to the
        // real stack; external item-handlers do this in their live slot.
        StormChargeData.setCharge(cell,
                StormChargeData.charge(cellAccess.getResource().toStack()));
        h.assertValueEqual(StormChargeData.charge(cell), 151,
                "Canonical FE transferred back to original cell after commit");
        var tag = cell.get(DataComponents.CUSTOM_DATA).copyTag();
        h.assertTrue(!tag.contains("TradingCellsStormCharge"),
                "Legacy charge removed on first FE write");
        h.assertValueEqual(tag.getIntOr("TradingCellsFE", -1), 151,
                "Canonical stored energy equals NeoForge capability amount");
        h.assertValueEqual(tag.getIntOr("TradingCellsFEVersion", 0), 2,
                "Migration tag is written exactly once on the first FE transaction");
        h.assertValueEqual(tag.getStringOr("UnrelatedUserData", ""), "preserve",
                "FE migration preserves unrelated custom data");
        // Independent live inventory integration: transaction-backed FE
        // capability must really replace the item in the player's slot.
        var player = h.makeMockServerPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        player.getInventory().setItem(10, cell.copy());
        var inventoryAccess = net.neoforged.neoforge.transfer.access.ItemAccess
                .forPlayerSlot(player, 10);
        var slotEnergy = inventoryAccess.getCapability(Capabilities.Energy.ITEM);
        h.assertTrue(slotEnergy != null, "Portable FE available to real inventory transports");
        try (var tx = Transaction.openRoot()) {
            h.assertValueEqual(slotEnergy.insert(6, tx), 6, "Live inventory insertion accepts FE");
            tx.commit();
        }
        h.assertValueEqual(StormChargeData.charge(player.getInventory().getItem(10)),
                157, "Committed FE reaches player's real battery slot");
        var encoded = ItemStack.CODEC.encodeStart(h.getLevel().registryAccess()
                .createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE), cell).getOrThrow();
        var restored = ItemStack.CODEC.parse(h.getLevel().registryAccess()
                .createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE), encoded).getOrThrow();
        h.assertValueEqual(StormChargeData.charge(restored), 151,
                "FE survives ItemStack serialization");
        var weapon = CombatRegistrationAdapter.BATON.get().getDefaultInstance();
        StormWeaponItem.setBattery(weapon, restored);
        h.assertTrue(StormWeaponItem.consumeCharge(weapon, h.getLevel()),
                "Weapons consume installed battery's transactional FE");
        h.assertValueEqual(StormChargeData.charge(StormWeaponItem.battery(weapon)), 147,
                "One electric hit deducts exactly four FE before enchantments");
        h.succeed();
    }

    private static void generatorFullCube(GameTestHelper helper) {
        helper.setBlock(POS, EnergyRegistrationAdapter.GENERATOR.get());
        var block = EnergyRegistrationAdapter.GENERATOR.get();
        var level = helper.getLevel();
        var pos = helper.absolutePos(POS);
        var full = net.minecraft.world.phys.shapes.Shapes.block();
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            var state = block.defaultBlockState().setValue(
                    com.cosmocraft.trading_cells.platform.neoforge.machine.AbstractPortableMachineBlock.FACING,
                    facing);
            helper.assertTrue(state.canOcclude(),
                    "Opaque FE generator must have real shadow occlusion for " + facing);
            var selection = state.getShape(level, pos);
            var collision = state.getCollisionShape(level, pos);
            var light = state.getOcclusionShape();
            helper.assertTrue(selection == full,
                    "Generator selection is the cached full cube for " + facing);
            helper.assertTrue(collision == full,
                    "Generator collision is the same cached full cube for " + facing);
            helper.assertTrue(light == full,
                    "Generator light occlusion is the same full cube for " + facing);
            helper.assertFalse(net.minecraft.world.phys.shapes.Shapes.joinIsNotEmpty(
                    selection, full, net.minecraft.world.phys.shapes.BooleanOp.NOT_SAME),
                    "No selection protrusion or gap for " + facing);
            helper.assertTrue(state.getShadeBrightness(level, pos) < 1.0F,
                    "Generator shades as an opaque block for " + facing);
        }
        helper.succeed();
    }

    private static void generatorFE(GameTestHelper h) {
        h.setBlock(POS, EnergyRegistrationAdapter.GENERATOR.get());
        var generator = h.getBlockEntity(POS, FuelGeneratorBlockEntity.class);
        var level = h.getLevel();
        var capability = level.getCapability(Capabilities.Energy.BLOCK,
                generator.getBlockPos(), Direction.UP);
        var items = level.getCapability(Capabilities.Item.BLOCK,
                generator.getBlockPos(), Direction.UP);
        h.assertTrue(capability != null && items != null,
                "Generator exposes FE output and solid-fuel insertion");
        // The six flat outward faces all expose the same real FE capability.
        for (Direction side : Direction.values()) {
            var faceEnergy = level.getCapability(Capabilities.Energy.BLOCK,
                    generator.getBlockPos(), side);
            h.assertTrue(faceEnergy != null, "FE connector exposed on " + side);
            h.assertValueEqual(faceEnergy.getCapacityAsInt(),
                    FuelGeneratorBlockEntity.BUFFER_CAPACITY,
                    "FE port capacity on " + side);
        }
        h.assertValueEqual(FuelGeneratorFuels.burnTicks(new ItemStack(Items.COAL)), 1600,
                "Coal is a valid solid fuel");
        // Minecraft 26.3's normal-cooking fuel-time data is authoritative.
        h.assertValueEqual(FuelGeneratorFuels.burnTicks(new ItemStack(Items.CHARCOAL)), 1600,
                "Charcoal has the same FE yield as coal");
        h.assertValueEqual(FuelGeneratorFuels.burnTicks(new ItemStack(Items.COAL_BLOCK)), 16000,
                "Coal block burns 10 coal-equivalent periods");
        h.assertValueEqual(FuelGeneratorFuels.burnTicks(new ItemStack(Items.BLAZE_ROD)), 2400,
                "Blaze rod burn time agrees with Minecraft 26.3");
        h.assertValueEqual(FuelGeneratorFuels.burnTicks(new ItemStack(Items.DRIED_KELP_BLOCK)), 4001,
                "Dried kelp block uses vanilla's 4001 ticks, not 4000");
        h.assertValueEqual(FuelGeneratorFuels.burnTicks(new ItemStack(Items.OAK_LOG)), 300,
                "Log burn time agrees with Minecraft 26.3");
        h.assertValueEqual(FuelGeneratorFuels.burnTicks(new ItemStack(Items.OAK_PLANKS)), 300,
                "Plank burn time agrees with Minecraft 26.3");
        h.assertValueEqual(FuelGeneratorFuels.burnTicks(new ItemStack(Items.STICK)), 100,
                "Stick burn time agrees with Minecraft 26.3");
        h.assertValueEqual(FuelGeneratorFuels.burnTicks(new ItemStack(Items.BAMBOO)), 50,
                "Bamboo should generate half as much FE as a stick");
        h.assertValueEqual(FuelGeneratorFuels.burnTicks(new ItemStack(Items.BAMBOO))
                        * FuelGeneratorBlockEntity.FE_PER_BURN_TICK, 200,
                "A bamboo stalk can generate 200 FE, preserving the FE/tick invariant");
        h.assertValueEqual(FuelGeneratorFuels.burnTicks(new ItemStack(Items.DRIED_KELP_BLOCK))
                        * FuelGeneratorBlockEntity.FE_PER_BURN_TICK, 16004,
                "One dried kelp block produces 16004 FE if the buffer can drain");

        h.assertValueEqual(FuelGeneratorFuels.burnTicks(new ItemStack(Items.IRON_INGOT)), 0,
                "Nonfuel materials are rejected");
        h.assertFalse(generator.canPlaceItem(0, new ItemStack(Items.STONE)),
                "Invalid input cannot fill the fuel slot");
        // Automation must work through the actual NeoForge Item.BLOCK
        // transaction, not only by mutating the BlockEntity manually.
        try (var tx = Transaction.openRoot()) {
            h.assertValueEqual(items.insert(0, ItemResource.of(new ItemStack(Items.COAL)),
                    1, tx), 1, "External pipe offers a solid fuel");
            // Uncommitted insert must be reverted.
        }
        h.assertTrue(generator.getItem(0).isEmpty(),
                "Cancelled fuel insertion returns coal to the pipe");
        try (var tx = Transaction.openRoot()) {
            h.assertValueEqual(items.insert(0, ItemResource.of(new ItemStack(Items.COAL)),
                    1, tx), 1, "External pipe inserts accepted coal");
            tx.commit();
        }
        h.assertValueEqual(generator.getItem(0).getCount(), 1,
                "Committed pipe insertion really fills the generator fuel slot");
        generator.processTick();
        h.assertValueEqual(generator.storedFE(), 4, "One burn tick generates four FE");
        h.assertValueEqual(generator.burnRemaining(), 1599, "Burn time is retained");
        h.assertTrue(generator.getItem(0).isEmpty(), "One fuel is consumed exactly once");
        try (var tx = Transaction.openRoot()) {
            h.assertValueEqual(capability.insert(100, tx), 0,
                    "Generator cannot accept external energy");
            h.assertValueEqual(capability.extract(4, tx), 4,
                    "Generator permits FE extraction");
        }
        h.assertValueEqual(generator.storedFE(), 4,
                "Aborted cable extraction returns energy to the generator");
        try (var tx = Transaction.openRoot()) {
            h.assertValueEqual(capability.extract(2, tx), 2,
                    "A cable may extract partial energy");
            tx.commit();
        }
        h.assertValueEqual(generator.storedFE(), 2, "Only committed FE leaves the buffer");
        var saved = generator.saveWithFullMetadata(level.registryAccess());
        var restored = new FuelGeneratorBlockEntity(generator.getBlockPos(), generator.getBlockState());
        restored.setLevel(level);
        restored.loadWithComponents(TagValueInput.create(
                ProblemReporter.DISCARDING, level.registryAccess(), saved));
        h.assertValueEqual(restored.storedFE(), 2, "Fuel generator buffer persists");
        h.assertValueEqual(restored.burnRemaining(), 1599, "Fuel burn resumes after reload");
        restored.processTick();
        h.assertValueEqual(restored.storedFE(), 6, "Restored generator continues without consuming fuel twice");
        h.succeed();
    }

    private static void generatorPowersStation(GameTestHelper h) {
        h.setBlock(POS, EnergyRegistrationAdapter.GENERATOR.get());
        var chargerPos = POS.east();
        h.setBlock(chargerPos, EnergyRegistrationAdapter.STATION.get());
        var generator = h.getBlockEntity(POS, FuelGeneratorBlockEntity.class);
        var charger = h.getBlockEntity(chargerPos, StormStationBlockEntity.class);
        generator.setItem(0, new ItemStack(Items.CHARCOAL));
        charger.setItem(1, battery(0));
        for (int i = 0; i < 31; i++) {
            generator.processTick();
            charger.processTick();
        }
        int batteryFE = StormChargeData.charge(charger.getItem(1));
        h.assertTrue(batteryFE > 0, "Generator automatically supplies FE to adjacent charger");
        h.assertTrue(batteryFE <= 31 * FuelGeneratorBlockEntity.FE_PER_BURN_TICK,
                "Battery cannot gain more FE than generator produces");
        h.assertTrue(generator.storedFE() + charger.storedFE() + batteryFE
                        <= 31 * FuelGeneratorBlockEntity.FE_PER_BURN_TICK,
                "FE is conserved across generator, charger and portable battery");
        h.assertValueEqual(charger.getItem(1).getItem(),
                EnergyRegistrationAdapter.CAPACITOR.get(),
                "Automatic transfer preserves the real battery item");
        h.succeed();
    }

    private static void chargeDurability(GameTestHelper h) {
        var level = h.getLevel();
        var enchantments = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);
        var mending = enchantments.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.MENDING);
        var unbreaking = enchantments.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.UNBREAKING);
        for (var item : List.of(CombatRegistrationAdapter.BATON.get(), CombatRegistrationAdapter.WELDER.get())) {
            var weapon = item.getDefaultInstance();
            h.assertFalse(weapon.isBarVisible() || weapon.isDamaged(), "Unloaded weapon has no charge or repair demand");
            for (int charge : new int[] {0, 64, 512, 1024}) {
                var capacitor = battery(charge);
                StormWeaponItem.setBattery(weapon, capacitor);
                h.assertValueEqual(capacitor.getBarColor(), weapon.getBarColor(), "Capacitor and weapon share vanilla charge colors");
                h.assertValueEqual(capacitor.getBarWidth(), weapon.getBarWidth(), "Capacitor and weapon share charge bar width");
            }
            StormWeaponItem.setBattery(weapon, ItemStack.EMPTY);
            h.assertTrue(weapon.supportsEnchantment(mending) && weapon.supportsEnchantment(unbreaking),
                    "Both battery enchantments support the weapon");
            var cell = battery(512);
            cell.set(DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Named capacitor"));
            StormWeaponItem.setBattery(weapon, cell);
            h.assertTrue(weapon.isBarVisible(), "Installed battery shows a bar");
            h.assertValueEqual(weapon.getBarWidth(), 7, "Half charge occupies half the bar");
            h.assertValueEqual(weapon.getBarColor(), 0xFFFF00, "Half-charge bar is vanilla yellow");
            h.assertValueEqual(weapon.getDamageValue(), 128, "256-use durability view reflects 512 missing FE");
            var player = h.makeMockServerPlayer(net.minecraft.world.level.GameType.SURVIVAL);
            player.setItemInHand(InteractionHand.MAIN_HAND, weapon);
            weapon.enchant(mending, 1);
            player.takeXpDelay = 0;
            new net.minecraft.world.entity.ExperienceOrb(level, player.position(), net.minecraft.world.phys.Vec3.ZERO, 5).playerTouch(player);
            h.assertValueEqual(StormChargeData.charge(StormWeaponItem.battery(weapon)), 552, "Mending restores eight FE (two usable operations) per XP");
            h.assertValueEqual(player.totalExperience, 0, "Used repair XP is not awarded twice");
            h.assertValueEqual(StormWeaponItem.battery(weapon).getHoverName().getString(), "Named capacitor", "Mending preserves battery components");
            StormWeaponItem.setBattery(weapon, battery(1016));
            player.takeXpDelay = 0;
            new net.minecraft.world.entity.ExperienceOrb(level, player.position(), net.minecraft.world.phys.Vec3.ZERO, 5).playerTouch(player);
            h.assertValueEqual(StormChargeData.charge(StormWeaponItem.battery(weapon)), 1024, "Mending cannot overcharge");
            h.assertValueEqual(weapon.getBarColor(), 0x00FF00, "Full-charge bar is vanilla green");
            h.assertValueEqual(player.totalExperience, 4, "Unused XP reaches the player");
            StormWeaponItem.setBattery(weapon, ItemStack.EMPTY);
            player.takeXpDelay = 0;
            new net.minecraft.world.entity.ExperienceOrb(level, player.position(), net.minecraft.world.phys.Vec3.ZERO, 3).playerTouch(player);
            h.assertValueEqual(player.totalExperience, 7, "Unloaded weapon consumes no repair XP");
            h.assertTrue(StormWeaponItem.battery(weapon).isEmpty(), "Repair never creates a capacitor");
            StormWeaponItem.setBattery(weapon, battery(3));
            h.assertFalse(StormWeaponItem.consumeCharge(weapon, level),
                    "A partial 1-3 FE charge cannot trigger a full powered operation");
            StormWeaponItem.setBattery(weapon, battery(4));
            h.assertTrue(StormWeaponItem.consumeCharge(weapon, level), "Last four FE pay once");
            h.assertFalse(StormWeaponItem.consumeCharge(weapon, level), "Empty battery cannot power an operation");
            h.assertValueEqual(weapon.getBarColor(), 0xFF0000, "Empty-charge bar is vanilla red");
            weapon.hurtAndBreak(10, player, net.minecraft.world.entity.EquipmentSlot.MAINHAND);
            h.assertFalse(weapon.isEmpty(), "Empty battery and vanilla sword wear never break weapon");
            player.takeXpDelay = 0;
            new net.minecraft.world.entity.ExperienceOrb(level, player.position(), net.minecraft.world.phys.Vec3.ZERO, 1).playerTouch(player);
            h.assertValueEqual(StormChargeData.charge(StormWeaponItem.battery(weapon)), 8, "Completely empty installed battery gains eight FE per XP");
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            player.setItemInHand(InteractionHand.OFF_HAND, weapon);
            player.takeXpDelay = 0;
            new net.minecraft.world.entity.ExperienceOrb(level, player.position(), net.minecraft.world.phys.Vec3.ZERO, 2).playerTouch(player);
            h.assertValueEqual(StormChargeData.charge(StormWeaponItem.battery(weapon)), 24, "Offhand Mending also repairs the installed capacitor");
            player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            player.setItemInHand(InteractionHand.MAIN_HAND, weapon);
            StormWeaponItem.setBattery(weapon, battery(1024));
            weapon.enchant(unbreaking, 3);
            for (int i = 0; i < 128; i++) { h.assertTrue(StormWeaponItem.consumeCharge(weapon, level), "Unbreaking never cancels the operation"); }
            int remaining = StormChargeData.charge(StormWeaponItem.battery(weapon));
            h.assertTrue(remaining > 512 && remaining < 1024, "Unbreaking III probabilistically saves charge");
            var encoded = ItemStack.CODEC.encodeStart(level.registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE), weapon).getOrThrow();
            var restored = ItemStack.CODEC.parse(level.registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE), encoded).getOrThrow();
            h.assertValueEqual(restored.getDamageValue(), (1024 - remaining) / 4, "Charge durability survives serialization");
            StormWeaponItem.ejectBattery(player, weapon);
            h.assertTrue(player.getInventory().getNonEquipmentItems().stream().anyMatch(s -> StormChargeData.charge(s) == remaining),
                    "Ejected capacitor retains its actual charge");
        }
        h.succeed();
    }

    private static void noMeleeOrMining(GameTestHelper h) {
        var weapon = CombatRegistrationAdapter.WELDER.get().getDefaultInstance();
        var target = h.spawn(EntityTypes.COW, POS);
        float health = target.getHealth();
        for (var mode : List.of(net.minecraft.world.level.GameType.SURVIVAL, net.minecraft.world.level.GameType.CREATIVE)) {
            var player = new net.neoforged.neoforge.common.util.FakePlayer(h.getLevel(),
                    new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "welder-test"));
            player.setGameMode(mode);
            player.setItemInHand(InteractionHand.MAIN_HAND, weapon);
            for (int charge : List.of(0, 10)) {
                StormWeaponItem.setBattery(weapon, battery(charge));
                player.attack(target);
                h.assertValueEqual(target.getHealth(), health, "Welder cannot inflict melee damage");
                h.setBlock(POS, net.minecraft.world.level.block.Blocks.STONE);
                h.assertFalse(player.gameMode.destroyBlock(h.absolutePos(POS)), "Welder cannot break blocks in either game mode");
                h.assertBlockPresent(net.minecraft.world.level.block.Blocks.STONE, POS);
                var event = new net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.LeftClickBlock(
                        player, h.absolutePos(POS), Direction.UP,
                        net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.LeftClickBlock.Action.START);
                net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(event);
                h.assertTrue(event.isCanceled(), "Left-click mining never starts");
                h.assertValueEqual(StormChargeData.charge(StormWeaponItem.battery(weapon)), charge, "Blocked actions use no charge");
            }
        }
        h.succeed();
    }

    private static void reverseUnload(GameTestHelper h) {
        for (var item : List.of(CombatRegistrationAdapter.BATON.get(), CombatRegistrationAdapter.WELDER.get())) {
            for (var hand : InteractionHand.values()) {
                var player = h.makeMockServerPlayer(net.minecraft.world.level.GameType.SURVIVAL);
                var weapon = item.getDefaultInstance();
                player.setItemInHand(hand, weapon);
                StormWeaponItem.setBattery(weapon, battery(17));
                StormWeaponItem.requestReload(player, hand, true);
                h.assertTrue(StormWeaponItem.unloading(weapon), "Both weapons and hands reverse their loading animation");
                var data = weapon.get(DataComponents.CUSTOM_DATA).copyTag();
                data.putLong("TradingCellsStormReloadStart", h.getLevel().getGameTime() - 15);
                weapon.set(DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(data));
                h.assertValueEqual(StormWeaponItem.animationProgress(weapon, h.getLevel(), 0), 0.5F, "Reverse animation passes through the same midpoint");
                data.putLong("TradingCellsStormReloadStart", h.getLevel().getGameTime() - 30);
                weapon.set(DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(data));
                h.assertValueEqual(StormWeaponItem.animationProgress(weapon, h.getLevel(), 0), 0F, "Reverse animation ends outside the socket");
                item.inventoryTick(weapon, h.getLevel(), player, hand == InteractionHand.MAIN_HAND
                        ? net.minecraft.world.entity.EquipmentSlot.MAINHAND : net.minecraft.world.entity.EquipmentSlot.OFFHAND);
                h.assertFalse(StormWeaponItem.animating(weapon), "Visual completion clears transient state");
                h.assertTrue(StormWeaponItem.battery(weapon).isEmpty(), "Visual completion cannot auto-reload");
                h.assertValueEqual(player.getInventory().getNonEquipmentItems().stream()
                        .filter(stack -> StormChargeData.charge(stack) == 17).mapToInt(ItemStack::getCount).sum(), 1,
                        "Completing unload returns exactly one battery");
            }
        }
        var welderGrid = net.minecraft.world.item.crafting.CraftingInput.of(3, 3, List.of(
                Items.IRON_INGOT.getDefaultInstance(), net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(
                        net.minecraft.resources.Identifier.withDefaultNamespace("copper_block")).getDefaultInstance(), Items.IRON_INGOT.getDefaultInstance(),
                Items.COPPER_INGOT.getDefaultInstance(), CombatRegistrationAdapter.STORM_SHARD_ITEM.get().getDefaultInstance(), Items.COPPER_INGOT.getDefaultInstance(),
                ItemStack.EMPTY, Items.IRON_INGOT.getDefaultInstance(), net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(
                        net.minecraft.resources.Identifier.withDefaultNamespace("black_concrete")).getDefaultInstance()));
        var batonGrid = net.minecraft.world.item.crafting.CraftingInput.of(1, 3,
                List.of(Items.IRON_INGOT.getDefaultInstance(), Items.COPPER_INGOT.getDefaultInstance(), Items.STICK.getDefaultInstance()));
        for (var id : List.of("electric_arc_welder", "electric_baton")) {
            var recipe = (net.minecraft.world.item.crafting.ShapedRecipe) h.getLevel().recipeAccess().byKey(
                    net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE,
                            net.minecraft.resources.Identifier.fromNamespaceAndPath("trading_cells", id))).orElseThrow().value();
            h.assertTrue(recipe.matches(id.equals("electric_baton") ? batonGrid : welderGrid, h.getLevel()),
                    "Updated copper and storm-shard recipe matches: " + id);
        }
        h.succeed();
    }
    private static void capacities(GameTestHelper helper) {
        helper.assertValueEqual(StormChargeData.charge(battery(Integer.MAX_VALUE)), 1024, "Single battery clamps at 1024");
        var advanced = EnergyRegistrationAdapter.CAPACITOR.get().getDefaultInstance();
        StormChargeData.setCharge(advanced, Integer.MAX_VALUE);
        helper.assertValueEqual(StormChargeData.charge(advanced), 1024, "Advanced battery clamps at 1024");
        StormChargeData.setCharge(advanced, -1);
        helper.assertValueEqual(StormChargeData.charge(advanced), 0, "No negative charge");
        helper.assertValueEqual(StormChargeData.capacity(Items.IRON_INGOT.getDefaultInstance()), 0, "Other items are not batteries");
        helper.assertValueEqual(StormChargeData.charge(battery(4)), 4, "New FE value remains exact");
        for (String legacyKey : List.of("TradingCellsFE", "TradingCellsStormCharge")) {
            for (int oldCharge : List.of(0, 1, 128, 256)) {
                var legacyBattery = EnergyRegistrationAdapter.CAPACITOR.get().getDefaultInstance();
                var tag = new net.minecraft.nbt.CompoundTag();
                tag.putInt(legacyKey, oldCharge);
                tag.putString("ExternalData", "kept");
                legacyBattery.set(DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(tag));
                helper.assertValueEqual(StormChargeData.charge(legacyBattery), oldCharge * 4,
                        "Legacy charge preserves fullness: " + legacyKey);
                StormChargeData.setCharge(legacyBattery, StormChargeData.charge(legacyBattery));
                StormChargeData.setCharge(legacyBattery, StormChargeData.charge(legacyBattery));
                helper.assertValueEqual(StormChargeData.charge(legacyBattery), oldCharge * 4,
                        "Conversion is idempotent");
                var v2 = legacyBattery.get(DataComponents.CUSTOM_DATA).copyTag();
                helper.assertValueEqual(v2.getIntOr("TradingCellsFEVersion", 0), 2,
                        "Saved FE must carry its conversion version");
                helper.assertValueEqual(v2.getStringOr("ExternalData", ""), "kept",
                        "Unrelated metadata survives conversion");
                helper.assertFalse(v2.contains("TradingCellsStormCharge"), "Legacy key removed on write");
            }
        }
        helper.succeed();
    }
    private static void energyBalance(GameTestHelper h) {
        // The existing coal yield supports 6.25 cells or 1600 operations.
        int coalFE = FuelGeneratorFuels.burnTicks(new ItemStack(Items.COAL))
                * FuelGeneratorBlockEntity.FE_PER_BURN_TICK;
        h.assertValueEqual(coalFE, 6400, "Vanilla coal conversion stays 6400 FE");
        h.assertValueEqual(coalFE / StormChargeRules.CAPACITY, 6,
                "Coal charges six full 1024 FE capacitors");
        h.assertValueEqual(coalFE % StormChargeRules.CAPACITY, 256,
                "Coal leaves 256 FE for one partially charged capacitor");
        h.assertValueEqual(StormChargeRules.CAPACITY / StormChargeRules.FE_PER_USE, 256,
                "One capacitor still supports 256 weapon operations");
        var cell = battery(StormChargeRules.CAPACITY);
        for (int i = 0; i < 256; i++) {
            h.assertTrue(StormChargeData.consumeFE(cell, StormChargeRules.FE_PER_USE),
                    "Every powered operation extracts exactly four FE");
            h.assertValueEqual(StormChargeData.charge(cell),
                    StormChargeRules.CAPACITY - (i + 1) * StormChargeRules.FE_PER_USE,
                    "Energy is conserved per discharge");
        }
        h.assertFalse(StormChargeData.consumeFE(cell, StormChargeRules.FE_PER_USE),
                "Cannot create a 257th free operation");
        h.assertFalse(StormChargeData.consumeFE(battery(3), StormChargeRules.FE_PER_USE),
                "Under-four FE cannot power an entire attack");
        h.succeed();
    }

    private static void ticks(StormStationBlockEntity station, int count) { for (int i = 0; i < count; i++) { station.processTick(); } }
    private static void station(GameTestHelper helper) {
        // NeoForge 26.3 FE charging is transactional; old shards never supply
        // power. The capacitor stays in slot 1 for existing world compatibility.
        helper.setBlock(POS, EnergyRegistrationAdapter.STATION.get());
        var station = helper.getBlockEntity(POS, StormStationBlockEntity.class);
        var level = helper.getLevel();
        var pos = station.getBlockPos();
        var input = level.getCapability(Capabilities.Item.BLOCK, pos, Direction.UP);
        var energy = level.getCapability(Capabilities.Energy.BLOCK, pos, Direction.UP);
        helper.assertTrue(input != null && energy != null,
                "Legacy item and new FE capability available on this station");
        helper.assertFalse(station.canPlaceItem(0,
                new ItemStack(CombatRegistrationAdapter.STORM_SHARD_ITEM.get())),
                "Old storm shards no longer fuel this charger");
        helper.assertTrue(station.canPlaceItem(1, battery(0)),
                "Only a real capacitor may be inserted in active slot 1");
        helper.assertValueEqual(station.storedFE(), 0, "New FE buffer starts empty");
        try (var tx = Transaction.openRoot()) {
            helper.assertValueEqual(energy.insert(1024, tx), 1024,
                    "FE acceptance is bounded per transaction");
            // No commit: rollback should restore the original buffer.
        }
        helper.assertValueEqual(station.storedFE(), 0,
                "Aborted FE transfer is rolled back with no free energy");
        try (var tx = Transaction.openRoot()) {
            helper.assertValueEqual(energy.insert(2000, tx), 1024,
                    "One transaction accepts at most 1024 FE");
            tx.commit();
        }
        helper.assertValueEqual(station.storedFE(), 1024,
                "Committed external FE appears in station buffer");
        try (var tx = Transaction.openRoot()) {
            helper.assertValueEqual(energy.extract(50, tx), 0,
                    "Output extraction is prohibited: charger consumes FE only");
            tx.commit();
        }
        ticks(station, 20);
        helper.assertValueEqual(station.storedFE(), 1024,
                "No battery means zero idle power consumption");

        station.setItem(1, battery(0));
        ticks(station, 4);
        helper.assertValueEqual(StormChargeData.charge(station.getItem(1)), 0,
                "Charging does not duplicate energy before operation tick");
        ticks(station, 1);
        helper.assertValueEqual(StormChargeData.charge(station.getItem(1)), 64,
                "64 FE yields 64 stored battery charge every five ticks");
        helper.assertValueEqual(station.storedFE(), 960,
                "FE consumed exactly once when charge increases");

        var saved = station.saveWithFullMetadata(level.registryAccess());
        var restored = new StormStationBlockEntity(pos, station.getBlockState());
        restored.setLevel(level);
        restored.loadWithComponents(TagValueInput.create(
                ProblemReporter.DISCARDING, level.registryAccess(), saved));
        helper.assertValueEqual(restored.storedFE(), 960, "FE buffer survives reload");
        helper.assertValueEqual(StormChargeData.charge(restored.getItem(1)), 64,
                "Battery charge survives reload");
        ticks(restored, 5);
        helper.assertValueEqual(StormChargeData.charge(restored.getItem(1)), 128,
                "Reloaded charger continues using FE, not shards");

        restored.setItem(1, battery(1023));
        int before = restored.storedFE();
        ticks(restored, 5);
        helper.assertValueEqual(StormChargeData.charge(restored.getItem(1)), 1024,
                "Last charge clamps precisely at battery capacity");
        helper.assertValueEqual(restored.storedFE(), before - 1,
                "One remaining charge costs only one FE");
        ticks(restored, 100);
        helper.assertValueEqual(restored.storedFE(), before - 1,
                "Full battery does not waste stored FE");
        helper.assertTrue(restored.canTakeItemThroughFace(
                1, restored.getItem(1), Direction.DOWN),
                "Completed capacitor can be extracted from the bottom");

        var oldFuel = new ItemStack(CombatRegistrationAdapter.STORM_SHARD_ITEM.get(), 3);
        restored.setItem(0, oldFuel, true);
        helper.assertTrue(restored.canTakeItemThroughFace(0, oldFuel, Direction.DOWN),
                "Old-world fuel remains recoverable");
        helper.assertFalse(restored.canPlaceItemThroughFace(0, oldFuel, Direction.UP),
                "Legacy fuel cannot be reinserted through any upper face");
        var legacySave = restored.saveWithFullMetadata(level.registryAccess());
        var legacyRestore = new StormStationBlockEntity(pos, station.getBlockState());
        legacyRestore.setLevel(level);
        legacyRestore.loadWithComponents(TagValueInput.create(
                ProblemReporter.DISCARDING, level.registryAccess(), legacySave));
        helper.assertValueEqual(legacyRestore.getItem(0).getCount(), 3,
                "Legacy shard stacks preserved without being consumed or converted");
        helper.assertValueEqual(legacyRestore.storedFE(), restored.storedFE(),
                "Legacy shard recovery does not create FE");

        helper.succeed();
    }
    private static void stationHitbox(GameTestHelper helper) {
        helper.setBlock(POS, EnergyRegistrationAdapter.STATION.get());
        var block = EnergyRegistrationAdapter.STATION.get();
        var base = block.defaultBlockState();
        var level = helper.getLevel();
        var pos = helper.absolutePos(POS);
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            var state = base.setValue(
                    com.cosmocraft.trading_cells.platform.neoforge.machine.AbstractPortableMachineBlock.FACING,
                    facing);
            var selection = state.getShape(level, pos);
            var collision = state.getCollisionShape(level, pos);
            helper.assertTrue(net.minecraft.world.phys.shapes.Shapes.joinIsNotEmpty(
                    selection, collision, net.minecraft.world.phys.shapes.BooleanOp.NOT_SAME),
                    "Frame selection remains detailed and independent of collision for " + facing);
            helper.assertTrue(collision == net.minecraft.world.phys.shapes.Shapes.block(),
                    "Full-block collision prevents player/entity passage for " + facing);
            helper.assertTrue(collision == state.getCollisionShape(level, pos),
                    "Full-block collision is reused without rebuilding for " + facing);
            helper.assertTrue(selection == state.getShape(level, pos),
                    "Storm station shape remains cached for " + facing);
            helper.assertTrue(state.canOcclude(),
                    "Charging station opts into selective solid-face shading");
            var shading = state.getOcclusionShape();
            helper.assertTrue(shading == state.getOcclusionShape(),
                    "Station lighting footprint remains cached for " + facing);
            helper.assertTrue(Math.abs(shading.bounds().maxY - 14.25D / 16.0D) < 1e-6,
                    "Alloy crown is the highest lighting element for " + facing);
            helper.assertTrue(Math.abs(selection.bounds().maxY - 14.25D / 16.0D) < 1e-6,
                    "Alloy crown is the highest selectable frame part for " + facing);
            helper.assertTrue(net.minecraft.world.phys.shapes.Shapes.joinIsNotEmpty(
                    selection, net.minecraft.world.phys.shapes.Shapes.block(),
                    net.minecraft.world.phys.shapes.BooleanOp.NOT_SAME),
                    "Selection retains detailed structural frame despite solid collision for " + facing);
            // Outline has an actual alloy column at the front edge.
            double leftX = switch (facing) {
                case EAST -> 14.5D;
                case SOUTH -> 15.25D;
                case WEST -> 1.5D;
                default -> .75D;
            };
            double leftZ = switch (facing) {
                case EAST -> .75D;
                case SOUTH -> 14.5D;
                case WEST -> 15.25D;
                default -> 1.5D;
            };
            var pillarProbe = net.minecraft.world.level.block.Block.box(
                    leftX - .05D, 8D, leftZ - .05D,
                    leftX + .05D, 8.1D, leftZ + .05D);
            helper.assertTrue(net.minecraft.world.phys.shapes.Shapes.joinIsNotEmpty(
                    selection, pillarProbe, net.minecraft.world.phys.shapes.BooleanOp.AND),
                    "Alloy front pillar must be selectable for " + facing);
            // The finer caps are separate from the upright poles, not
            // approximated as a single 9px-wide vertical box.
            var capProbe = net.minecraft.world.level.block.Block.box(
                    leftX - .04D, 13.65D, leftZ + .18D,
                    leftX + .04D, 13.75D, leftZ + .28D);
            if (facing == Direction.NORTH) {
                helper.assertTrue(net.minecraft.world.phys.shapes.Shapes.joinIsNotEmpty(
                        selection, capProbe, net.minecraft.world.phys.shapes.BooleanOp.AND),
                        "Alloy capital is individually selectable");
            }
            // The new solid roof must be selectable and occlude light in every rotation.
            var roofProbe = net.minecraft.world.level.block.Block.box(
                    7.9D, 13.65D, 7.9D, 8.1D, 13.75D, 8.1D);
            helper.assertTrue(net.minecraft.world.phys.shapes.Shapes.joinIsNotEmpty(
                    selection, roofProbe, net.minecraft.world.phys.shapes.BooleanOp.AND),
                    "Solid cyberpunk roof is selectable for " + facing);
            helper.assertTrue(net.minecraft.world.phys.shapes.Shapes.joinIsNotEmpty(
                    shading, roofProbe, net.minecraft.world.phys.shapes.BooleanOp.AND),
                    "Solid roof contributes to light occlusion for " + facing);
            // Battery bay stays selectable/open visually, but the full
            // collision prevents walking into it from any orientation.
            double x = switch (facing) {
                case EAST -> 12;
                case WEST -> 4;
                default -> 8;
            };
            double z = switch (facing) {
                case NORTH -> 4;
                case SOUTH -> 12;
                default -> 8;
            };
            var openBay = net.minecraft.world.level.block.Block.box(
                    x - .1, 8, z - .1, x + .1, 8.2, z + .1);
            helper.assertFalse(net.minecraft.world.phys.shapes.Shapes.joinIsNotEmpty(
                    selection, openBay, net.minecraft.world.phys.shapes.BooleanOp.AND),
                    "Detailed selection does not fake a solid visual wall for " + facing);
            helper.assertTrue(net.minecraft.world.phys.shapes.Shapes.joinIsNotEmpty(
                    collision, openBay, net.minecraft.world.phys.shapes.BooleanOp.AND),
                    "Solid collision closes bay against entity clipping for " + facing);
        }
        helper.succeed();
    }

    private static void baton(GameTestHelper helper) {
        var player = helper.makeMockServerPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        var stack = CombatRegistrationAdapter.BATON.get().getDefaultInstance();
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        double baseDamage = stack.get(DataComponents.ATTRIBUTE_MODIFIERS).compute(
                net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE, 1,
                net.minecraft.world.entity.EquipmentSlot.MAINHAND);
        helper.assertValueEqual(baseDamage, 1D, "Unpowered baton deals one base damage");
        var empty = helper.spawn(EntityTypes.CREEPER, POS);
        helper.assertValueEqual(CombatRegistrationAdapter.BATON.get().getAttackDamageBonus(empty, 1,
                player.damageSources().playerAttack(player)), 0F, "No electrical damage without charge");
        CombatRegistrationAdapter.BATON.get().hurtEnemy(stack, empty, player);
        helper.assertFalse(empty.isPowered(), "No charged battery means ordinary hit only");
        var charged = battery(8);
        charged.set(DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Preserved battery"));
        StormWeaponItem.setBattery(stack, charged);
        helper.assertValueEqual(CombatRegistrationAdapter.BATON.get().getAttackDamageBonus(empty, 1, player.damageSources().playerAttack(player)),
                15F, "Charged baton retains sixteen total damage through standard attack pipeline");
        CombatRegistrationAdapter.BATON.get().hurtEnemy(stack, empty, player);
        helper.assertTrue(empty.isPowered(), "Native lightning effect charges creeper");
        helper.assertValueEqual(StormChargeData.charge(StormWeaponItem.battery(stack)), 4, "Powered hit consumes four FE");
        helper.assertTrue(StormWeaponItem.battery(stack).has(DataComponents.CUSTOM_NAME), "Unrelated components preserved");
        StormWeaponItem.setBattery(stack, battery(3));
        helper.assertValueEqual(CombatRegistrationAdapter.BATON.get().getAttackDamageBonus(
                        empty, 1, player.damageSources().playerAttack(player)), 0F,
                "Less than four FE grants no electrical damage");
        helper.assertFalse(StormWeaponItem.consumeCharge(stack, helper.getLevel()),
                "Insufficient battery energy cannot cause a charged hit");
        helper.assertTrue(helper.getLevel().getEntities(EntityTypes.LIGHTNING_BOLT, empty.getBoundingBox().inflate(12), e -> true).isEmpty(),
                "No sky lightning entity spawned");
        helper.succeed();
    }
    private static void welder(GameTestHelper helper) {
        var player = helper.makeMockServerPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        var stack = CombatRegistrationAdapter.WELDER.get().getDefaultInstance();
        var item = CombatRegistrationAdapter.WELDER.get();
        StormWeaponItem.setBattery(stack, battery(16));
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        item.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        for (int tick = 0; tick < 80; tick++) {
            item.onUseTick(helper.getLevel(), player, stack, 72_000 - tick);
            helper.assertValueEqual(StormChargeData.charge(StormWeaponItem.battery(stack)), 12 - 4 * (tick / 20), "Exactly four FE per 20 ticks");
        }
        item.onUseTick(helper.getLevel(), player, stack, 71_920);
        helper.assertFalse(player.isUsingItem(), "Empty battery stops sustained discharge");
        helper.assertTrue(StormWeaponItem.battery(stack).is(EnergyRegistrationAdapter.CAPACITOR.get()), "Empty physical battery retained inside weapon");
        StormWeaponItem.setBattery(stack, battery(8));
        item.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        player.stopUsingItem();
        helper.assertValueEqual(StormChargeData.charge(StormWeaponItem.battery(stack)), 4, "Release before first tick still spends four FE");
        item.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        player.stopUsingItem();
        helper.assertValueEqual(StormChargeData.charge(StormWeaponItem.battery(stack)), 0, "Repeated taps cannot fire free");
        item.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertFalse(player.isUsingItem(), "Empty battery cannot start a beam");
        StormWeaponItem.setBattery(stack, battery(3));
        helper.assertTrue(item.use(helper.getLevel(), player, InteractionHand.MAIN_HAND)
                        == net.minecraft.world.InteractionResult.FAIL,
                "Under-four FE cannot open a welding session");
        helper.succeed();
    }
    private static void finishStormAnimation(GameTestHelper h, net.minecraft.world.entity.player.Player player, ItemStack weapon) {
        var data = weapon.get(DataComponents.CUSTOM_DATA).copyTag();
        data.putLong("TradingCellsStormReloadStart", h.getLevel().getGameTime() - StormWeaponItem.RELOAD_TICKS);
        weapon.set(DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(data));
        weapon.getItem().inventoryTick(weapon, h.getLevel(), player, player.getMainHandItem() == weapon
                ? net.minecraft.world.entity.EquipmentSlot.MAINHAND : net.minecraft.world.entity.EquipmentSlot.OFFHAND);
    }
    private static void reloadTapAndHold(GameTestHelper h) {
        for (var item : List.of(CombatRegistrationAdapter.BATON.get(), CombatRegistrationAdapter.WELDER.get())) {
            for (var hand : InteractionHand.values()) {
                for (int charge : new int[] {0, 1, 128, 256}) {
                    var player = h.makeMockServerPlayer(net.minecraft.world.level.GameType.SURVIVAL);
                    var weapon = item.getDefaultInstance();
                    player.setItemInHand(hand, weapon);
                    var spare = battery(200);
                    player.getInventory().setItem(10, spare);
                    var previous = battery(charge);
                    previous.set(DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Old battery"));
                    StormWeaponItem.setBattery(weapon, previous);
                    StormWeaponItem.requestReload(player, hand, false);
                    h.assertTrue(StormWeaponItem.unloading(weapon) && StormWeaponItem.battery(weapon).isEmpty(),
                            "Tap first unloads installed battery");
                    h.assertTrue(spare.getCount() == 1, "Unloading does not consume replacement");
                    StormWeaponItem.requestReload(player, hand, false);
                    h.assertTrue(StormWeaponItem.unloading(weapon), "Duplicate request cannot skip unloading");
                    finishStormAnimation(h, player, weapon);
                    h.assertTrue(StormWeaponItem.reloading(weapon) && StormWeaponItem.battery(weapon).isEmpty(),
                            "Unloading automatically starts separate reload animation");
                    h.assertTrue(spare.getCount() == 1, "Reload animation does not consume replacement early");
                    finishStormAnimation(h, player, weapon);
                    h.assertValueEqual(StormChargeData.charge(StormWeaponItem.battery(weapon)), 200,
                            "Uses selected spare, not old battery returned to an earlier slot");
                    h.assertTrue(spare.isEmpty(), "Replacement consumed exactly once");
                    h.assertValueEqual(player.getInventory().getNonEquipmentItems().stream()
                            .filter(s -> ItemStack.isSameItemSameComponents(s, previous)).mapToInt(ItemStack::getCount).sum(), 1,
                            "Old battery returned once with charge and components");
                    StormWeaponItem.requestReload(player, hand, true);
                    finishStormAnimation(h, player, weapon);
                    h.assertTrue(StormWeaponItem.battery(weapon).isEmpty() && !StormWeaponItem.animating(weapon),
                            "Hold only ejects, even with charged replacements available");
                }
                var player = h.makeMockServerPlayer(net.minecraft.world.level.GameType.SURVIVAL);
                var weapon = item.getDefaultInstance();
                player.setItemInHand(hand, weapon);
                StormWeaponItem.setBattery(weapon, battery(128));
                StormWeaponItem.requestReload(player, hand, false);
                finishStormAnimation(h, player, weapon);
                h.assertTrue(StormWeaponItem.battery(weapon).isEmpty() && !StormWeaponItem.animating(weapon),
                        "Without a spare, tap only ejects and never reloads the returned battery");
                for (int slot = 0; slot < 36; slot++) { player.getInventory().setItem(slot, ItemStack.EMPTY); }
                player.setItemInHand(hand, weapon);
                var spare = battery(200);
                player.getInventory().setItem(10, spare);
                // A battery inserted during the animation must not be replaced at commit, even if empty.
                for (int charge : new int[] {0, 128}) {
                    StormWeaponItem.setBattery(weapon, ItemStack.EMPTY);
                    StormWeaponItem.requestReload(player, hand, false);
                    h.assertTrue(StormWeaponItem.reloading(weapon), "Unloaded weapon accepts a fresh reload press");
                    StormWeaponItem.setBattery(weapon, battery(charge));
                    finishStormAnimation(h, player, weapon);
                    h.assertFalse(StormWeaponItem.animating(weapon), "Conflicting reload is cancelled at commit");
                    h.assertValueEqual(StormChargeData.charge(StormWeaponItem.battery(weapon)), charge,
                            "Commit preserves newly installed battery");
                    h.assertTrue(player.getInventory().getItem(10) == spare && spare.getCount() == 1,
                            "Conflicting reload does not consume spare");
                }
                StormWeaponItem.requestReload(player, hand, false);
                player.getInventory().setItem(10, ItemStack.EMPTY);
                finishStormAnimation(h, player, weapon);
                h.assertFalse(StormWeaponItem.animating(weapon), "Missing selected spare cancels queued reload");
                h.assertTrue(StormWeaponItem.battery(weapon).isEmpty(), "Missing spare cannot reload returned battery instead");
            }
        }
        h.succeed();
    }
    private static void reloadAndUpgrade(GameTestHelper h) {
        var player = h.makeMockServerPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        var item = CombatRegistrationAdapter.WELDER.get();
        var weapon = item.getDefaultInstance();
        player.setItemInHand(InteractionHand.MAIN_HAND, weapon);
        player.getInventory().setItem(9, battery(0));
        player.getInventory().setItem(10, battery(30));
        player.setItemInHand(InteractionHand.OFF_HAND, battery(60));
        StormWeaponItem.requestReload(player, InteractionHand.MAIN_HAND, false);
        StormWeaponItem.requestReload(player, InteractionHand.MAIN_HAND, true);
        h.assertTrue(StormWeaponItem.battery(weapon).isEmpty(), "Cancelled reload never moves battery");
        h.assertValueEqual(StormChargeData.charge(player.getOffhandItem()), 60, "Offhand battery unchanged on cancel");
        StormWeaponItem.requestReload(player, InteractionHand.MAIN_HAND, false);
        item.inventoryTick(weapon, h.getLevel(), player, net.minecraft.world.entity.EquipmentSlot.MAINHAND);
        h.assertTrue(StormWeaponItem.battery(weapon).isEmpty(), "No early reload commit");
        h.runAfterDelay(31, () -> {
        item.inventoryTick(weapon, h.getLevel(), player, net.minecraft.world.entity.EquipmentSlot.MAINHAND);
        h.assertValueEqual(StormChargeData.charge(StormWeaponItem.battery(weapon)), 60, "Charged offhand has bow-style priority");
        h.assertTrue(player.getOffhandItem().isEmpty(), "Loaded battery removed exactly once");
        h.assertValueEqual(StormChargeData.charge(player.getInventory().getItem(10)), 30, "Spare remains untouched");
        StormWeaponItem.requestReload(player, InteractionHand.MAIN_HAND, false);
        finishStormAnimation(h, player, weapon);
        h.assertTrue(StormWeaponItem.reloading(weapon), "Swap starts loading after unloading");
        finishStormAnimation(h, player, weapon);
        h.assertValueEqual(StormChargeData.charge(StormWeaponItem.battery(weapon)), 30, "Tap replaces partially used battery");
        h.assertTrue(player.getInventory().getNonEquipmentItems().stream().anyMatch(s -> StormChargeData.charge(s) == 60), "Previous battery returned");
        var ops = h.getLevel().registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);
        var restored = ItemStack.CODEC.parse(ops, ItemStack.CODEC.encodeStart(ops, weapon).getOrThrow()).getOrThrow();
        h.assertValueEqual(StormChargeData.charge(StormWeaponItem.battery(restored)), 30, "Loaded battery persists in item data");
        var grid = net.minecraft.world.item.crafting.CraftingInput.of(3, 3, List.of(ItemStack.EMPTY, Items.REDSTONE_BLOCK.getDefaultInstance(), ItemStack.EMPTY,
                Items.DIAMOND.getDefaultInstance(), net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.withDefaultNamespace("copper_block")).getDefaultInstance(), Items.DIAMOND.getDefaultInstance(), ItemStack.EMPTY, Items.COPPER_INGOT.getDefaultInstance(), ItemStack.EMPTY));
        var recipe = h.getLevel().recipeAccess().byKey(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE,
                net.minecraft.resources.Identifier.fromNamespaceAndPath("trading_cells", "voltaic_capacitor"))).orElseThrow().value();
        var upgrade = (net.minecraft.world.item.crafting.ShapedRecipe) recipe;
        h.assertTrue(upgrade.matches(grid, h.getLevel()), "Battery uses central copper block");
        var output = upgrade.assemble(grid);
        h.assertTrue(output.is(EnergyRegistrationAdapter.CAPACITOR.get()), "One battery ID");
        h.assertValueEqual(StormChargeData.capacity(output), 1024, "Recipe creates 1024 FE capacity");
        var oldId = net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.fromNamespaceAndPath("trading_cells", "advanced_voltaic_capacitor"));
        h.assertTrue(oldId == EnergyRegistrationAdapter.CAPACITOR.get(), "Old advanced ID resolves to the retained item");
        // Empty tap ejects even without a replacement. Full inventories toss forwards once.
        for (int slot = 0; slot < 36; slot++) { player.getInventory().setItem(slot, new ItemStack(Items.DIRT, 64)); }
        player.setItemInHand(InteractionHand.MAIN_HAND, weapon);
        player.setPos(net.minecraft.world.phys.Vec3.atCenterOf(h.absolutePos(POS)));
        StormWeaponItem.setBattery(weapon, battery(0));
        StormWeaponItem.requestReload(player, InteractionHand.MAIN_HAND, false);
        StormWeaponItem.requestReload(player, InteractionHand.MAIN_HAND, false);
        h.assertTrue(StormWeaponItem.battery(weapon).isEmpty(), "Empty capacitor ejects without charged spare");
        var drops = h.getLevel().getEntities(EntityTypes.ITEM, player.getBoundingBox().inflate(4),
                entity -> entity.getItem().is(EnergyRegistrationAdapter.CAPACITOR.get()));
        h.assertValueEqual(drops.stream().mapToInt(entity -> entity.getItem().getCount()).sum(), 1, "Full inventory drops capacitor once");
        StormWeaponItem.setBattery(weapon, battery(19));
        player.getInventory().setItem(15, ItemStack.EMPTY);
        StormWeaponItem.requestReload(player, InteractionHand.MAIN_HAND, true);
        h.assertTrue(StormWeaponItem.battery(weapon).isEmpty(), "Hold ejects partial capacitor");
        h.assertTrue(player.getInventory().getNonEquipmentItems().stream().anyMatch(s -> StormChargeData.charge(s) == 19), "Eject preserves remaining charge");
        h.assertFalse(StormWeaponItem.reloading(weapon), "Ejection does not start another reload");
        h.assertTrue(StormWeaponItem.unloading(weapon) && StormWeaponItem.animating(weapon), "Ejection starts reverse visual animation");
        h.assertValueEqual(StormWeaponItem.animationProgress(weapon, h.getLevel(), 0), 1F, "Reverse animation starts at inserted endpoint");
        StormWeaponItem.requestReload(player, InteractionHand.MAIN_HAND, false);
        h.assertTrue(StormWeaponItem.reloading(weapon), "New press reloads immediately after ejection");
        h.assertFalse(StormWeaponItem.unloading(weapon), "New press replaces reverse animation without delay");
        StormWeaponItem.cancelReload(weapon);
        StormWeaponItem.setBattery(weapon, battery(0));
        StormWeaponItem.requestReload(player, InteractionHand.MAIN_HAND, false);
        h.assertTrue(StormWeaponItem.battery(weapon).isEmpty() && !StormWeaponItem.reloading(weapon),
                "Empty-battery tap starts with unloading");
        finishStormAnimation(h, player, weapon);
        h.assertTrue(StormWeaponItem.reloading(weapon), "Tap automatically loads spare after empty-battery ejection");
        h.succeed();
        });
    }
    private static void damage(GameTestHelper h) {
        var player = h.makeMockServerPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        var item = CombatRegistrationAdapter.WELDER.get();
        var weapon = item.getDefaultInstance();
        StormWeaponItem.setBattery(weapon, battery(8));
        player.setItemInHand(InteractionHand.MAIN_HAND, weapon);
        var cow = h.spawn(EntityTypes.COW, POS.above(2));
        cow.setNoAi(true);
        cow.setNoGravity(true);
        cow.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(100);
        cow.setHealth(100);
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(
                        h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class,
                                cow.getBoundingBox().inflate(1)).contains(cow),
                        "Spawned cow must be visible in the server entity index"))
                .thenExecute(() -> verifyDamage(h, player, item, weapon, cow))
                .thenSucceed();
    }

    private static void verifyDamage(GameTestHelper h, net.minecraft.world.entity.player.Player player,
                                     ElectricArcWelderItem item, ItemStack weapon,
                                     net.minecraft.world.entity.LivingEntity cow) {
        aim(player, cow);
        var initialHit = ElectricArcWelderItem.trace(h.getLevel(), player, 1);
        var eye = player.getEyePosition(1);
        var directIntersection = cow.getBoundingBox().inflate(0.15).clip(eye, initialHit.end());
        var candidates = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class,
                new net.minecraft.world.phys.AABB(eye, initialHit.end()).inflate(0.3),
                entity -> entity != player && entity.isAlive() && !entity.isSpectator());
        h.assertTrue(initialHit.target() == cow, "Test beam points at cow: " + initialHit
                + "; eye=" + eye + "; bounds=" + cow.getBoundingBox()
                + "; view=" + player.getViewVector(1) + "; direct=" + directIntersection
                + "; candidates=" + candidates + "; alive=" + cow.isAlive());
        item.use(h.getLevel(), player, InteractionHand.MAIN_HAND);
        item.onUseTick(h.getLevel(), player, weapon, 72_000);
        float first = cow.getHealth();
        for (int tick : List.of(5, 10, 15)) { item.onUseTick(h.getLevel(), player, weapon, 72_000 - tick); }
        h.assertValueEqual(cow.getHealth(), first - 6, "Three further pulses bypass vanilla hurt cooldown");
        cow.discard();
        var pig = h.spawn(EntityTypes.PIG, POS.above(2));
        pig.setNoAi(true);
        pig.setNoGravity(true);
        var converted = StormLightningEvents.strike(h.getLevel(), pig, player);
        h.assertTrue(converted != pig && converted instanceof net.minecraft.world.entity.LivingEntity, "Conversion follows replacement entity");
        var living = (net.minecraft.world.entity.LivingEntity) converted;
        aim(player, living);
        h.assertTrue(ElectricArcWelderItem.trace(h.getLevel(), player, 1).target() == living,
                "Test beam points at the converted entity");
        float before = living.getHealth();
        item.onUseTick(h.getLevel(), player, weapon, 71_980);
        h.assertTrue(living.getHealth() < before, "Converted creature takes beam damage");
    }
    private static void explosion(GameTestHelper helper) {
        var creeper = helper.spawn(EntityTypes.CREEPER, ARENA_POS);
        creeper.setNoAi(true);
        creeper.setNoGravity(true);
        StormLightningEvents.strike(helper.getLevel(), creeper, helper.makeMockServerPlayer(net.minecraft.world.level.GameType.SURVIVAL));
        helper.assertTrue(creeper.isPowered(), "Explosion fixture uses a charged creeper");
        creeper.ignite();
        // Observe the original drop while retaining the existing tick-60 survival oracle.
        var origin = new AABB(helper.absolutePos(ARENA_POS));
        List<ItemEntity> observed = new ArrayList<>();
        List<String> firstSightings = new ArrayList<>();
        for (int tick = 1; tick < 60; tick++) {
            final int observationTick = tick;
            helper.runAfterDelay(tick, () -> {
                if (creeper.isAlive()) {
                    return;
                }
                for (ItemEntity drop : helper.getLevel().getEntities(EntityTypes.ITEM, origin.inflate(2),
                        entity -> entity.getItem().is(CombatRegistrationAdapter.STORM_SHARD_ITEM.get()))) {
                    if (!observed.contains(drop)) {
                        observed.add(drop);
                        firstSightings.add(observationTick + ":" + drop.getUUID() + "@" + drop.position());
                    }
                }
            });
        }
        helper.runAfterDelay(60, () -> {
            var drops = helper.getLevel().getEntities(EntityTypes.ITEM, origin.inflate(5),
                    entity -> entity.getItem().is(CombatRegistrationAdapter.STORM_SHARD_ITEM.get()));
            int count = drops.stream().mapToInt(entity -> entity.getItem().getCount()).sum();
            if (count != 1) {
                var finalPositions = observed.stream().map(drop -> drop.getUUID() + "@" + drop.position()
                        + ":removed=" + drop.getRemovalReason() + ":count=" + drop.getItem().getCount()).toList();
                helper.assertValueEqual(count, 1,
                        "Charged explosion leaves one surviving shard; alive=" + creeper.isAlive()
                                + "; removed=" + creeper.getRemovalReason() + "; position=" + creeper.position()
                                + "; processed=" + creeper.getPersistentData().getBooleanOr("TradingCellsStormProcessed", false)
                                + "; blockDrops=" + helper.getLevel().getGameRules().get(GameRules.BLOCK_DROPS)
                                + "; firstSightings=" + firstSightings + "; trackedAt60=" + finalPositions);
            }
            helper.succeed();
        });
    }

    private static void aim(net.minecraft.world.entity.player.Player player, net.minecraft.world.entity.LivingEntity target) {
        player.setPos(target.getX() - 1, target.getY(), target.getZ() - 1);
        var direction = target.getBoundingBox().getCenter().subtract(player.getEyePosition());
        player.setYRot((float) Math.toDegrees(Math.atan2(-direction.x, direction.z)));
        player.setYHeadRot(player.getYRot());
        player.setXRot((float) -Math.toDegrees(Math.atan2(direction.y, Math.hypot(direction.x, direction.z))));
    }

    private static void lethalHits(GameTestHelper h) {
        var level = h.getLevel();
        var player = h.makeMockServerPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        var baton = CombatRegistrationAdapter.BATON.get().getDefaultInstance();
        StormWeaponItem.setBattery(baton, battery(8));
        player.setItemInHand(InteractionHand.MAIN_HAND, baton);
        // The full combat area must be loaded before synchronous death-loot queries.
        var targetPos = h.absolutePos(ARENA_POS);
        h.assertTrue(level.isPositionEntityTicking(targetPos)
                        && level.areEntitiesLoaded(ChunkPos.pack(targetPos)),
                "Combat fixture must have a loaded, entity-ticking target chunk");
        var pig = h.spawn(EntityTypes.PIG, ARENA_POS);
        // Same order as Player.attack: accepted melee damage, then Item.hurtEnemy.
        pig.hurtServer(level, player.damageSources().playerAttack(player), 16);
        CombatRegistrationAdapter.BATON.get().hurtEnemy(baton, pig, player);
        h.assertFalse(pig.isAlive(), "Lethal baton hit kills the original pig");
        h.assertTrue(level.getEntities(EntityTypes.ZOMBIFIED_PIGLIN, pig.getBoundingBox().inflate(4), e -> true).isEmpty(),
                "Dead pig cannot also become a living zombified piglin");
        var pigDrops = level.getEntities(EntityTypes.ITEM, pig.getBoundingBox().inflate(4), e -> true);
        h.assertTrue(pigDrops.stream().filter(e -> e.getItem().is(Items.PORKCHOP))
                        .mapToInt(e -> e.getItem().getCount()).sum() > 0,
                "Original pig drops its ordinary loot; baby=" + pig.isBaby()
                        + "; fire=" + pig.isOnFire() + "; table=" + pig.getLootTable()
                        + "; entityTicking=" + level.isPositionEntityTicking(pig.blockPosition())
                        + "; entitiesLoaded=" + level.areEntitiesLoaded(ChunkPos.pack(pig.blockPosition()))
                        + "; mobDrops=" + level.getGameRules().get(GameRules.MOB_DROPS)
                        + "; position=" + pig.position()
                        + "; drops=" + pigDrops.stream().map(e -> e.getItem() + " at " + e.position()).toList());
        pig.discard();

        var welder = CombatRegistrationAdapter.WELDER.get();
        var weapon = welder.getDefaultInstance();
        StormWeaponItem.setBattery(weapon, battery(8));
        player.setItemInHand(InteractionHand.MAIN_HAND, weapon);
        var chicken = h.spawn(EntityTypes.CHICKEN, ARENA_POS.above(2));
        aim(player, chicken);
        h.assertTrue(ElectricArcWelderItem.trace(level, player, 1).target() == chicken,
                "Test beam points at chicken: " + ElectricArcWelderItem.trace(level, player, 1));
        welder.use(level, player, InteractionHand.MAIN_HAND);
        welder.onUseTick(level, player, weapon, 72_000);
        h.assertValueEqual(chicken.getHealth(), 2F, "Electricity adds no hidden lightning damage");
        h.assertFalse(chicken.isOnFire(), "Electrical pulse does not cook the chicken");
        welder.onUseTick(level, player, weapon, 71_995);
        h.assertFalse(chicken.isAlive(), "Second pulse kills chicken");
        h.assertValueEqual(level.getEntities(EntityTypes.ITEM, chicken.getBoundingBox().inflate(4), e -> e.getItem().is(Items.CHICKEN))
                .stream().mapToInt(e -> e.getItem().getCount()).sum(), 1, "Welder leaves raw chicken");
        h.assertTrue(level.getEntities(EntityTypes.ITEM, chicken.getBoundingBox().inflate(4), e -> e.getItem().is(Items.COOKED_CHICKEN)).isEmpty(),
                "No cooked chicken from electrical fire");

        var weakPig = h.spawn(EntityTypes.PIG, ARENA_POS.above(2));
        weakPig.setHealth(1);
        aim(player, weakPig);
        welder.onUseTick(level, player, weapon, 71_980);
        h.assertFalse(weakPig.isAlive(), "Lethal conversion pulse kills original pig");
        h.assertTrue(level.getEntities(EntityTypes.ZOMBIFIED_PIGLIN, weakPig.getBoundingBox().inflate(4), e -> true).isEmpty(),
                "Welder cannot transform a lethally hit pig");
        h.succeed();
    }

    private static void survivingTransformations(GameTestHelper h) {
        var level = h.getLevel();
        var player = h.makeMockServerPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        var pig = h.spawn(EntityTypes.PIG, POS);
        pig.hurtServer(level, player.damageSources().playerAttack(player), 2);
        var converted = (net.minecraft.world.entity.LivingEntity) StormLightningEvents.strike(level, pig, player);
        h.assertTrue(converted.getType() == EntityTypes.ZOMBIFIED_PIGLIN && !pig.isAlive(), "Surviving pig converts once");
        h.assertValueEqual(converted.getHealth(), 8F, "Conversion retains post-hit health");
        h.assertTrue(level.getEntities(EntityTypes.ITEM, converted.getBoundingBox().inflate(4), e -> e.getItem().is(Items.PORKCHOP)).isEmpty(),
                "Successful conversion does not drop original loot");
        converted.discard();
        var mooshroom = h.spawn(EntityTypes.MOOSHROOM, POS);
        var variant = mooshroom.getVariant();
        mooshroom.hurtServer(level, player.damageSources().playerAttack(player), 2);
        StormLightningEvents.strike(level, mooshroom, player);
        h.assertTrue(mooshroom.getVariant() != variant, "Surviving mooshroom changes variant");
        h.assertValueEqual(mooshroom.getHealth(), 8F, "Mooshroom still receives weapon damage");
        mooshroom.discard();
        var creeper = h.spawn(EntityTypes.CREEPER, POS);
        creeper.hurtServer(level, player.damageSources().playerAttack(player), 2);
        StormLightningEvents.strike(level, creeper, player);
        h.assertTrue(creeper.isPowered(), "Surviving creeper charges");
        h.assertValueEqual(creeper.getHealth(), 18F, "Charging adds no extra lightning damage");
        h.assertFalse(creeper.isOnFire(), "Charging does not ignite creeper");
        creeper.discard();
        var cow = h.spawn(EntityTypes.COW, POS);
        var naturalBolt = new net.minecraft.world.entity.LightningBolt(EntityTypes.LIGHTNING_BOLT, level);
        cow.thunderHit(level, naturalBolt);
        h.assertTrue(cow.getHealth() < 10, "Real vanilla lightning keeps its damage");
        h.succeed();
    }
}
