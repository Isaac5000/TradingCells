package com.cosmocraft.trading_cells.gametest.feature.trader;

import com.cosmocraft.trading_cells.feature.captures.adapters.api.CapturedMobStackAdapter;
import com.cosmocraft.trading_cells.feature.captures.domain.model.CapturedMobKind;
import com.cosmocraft.trading_cells.feature.trader.adapters.input.AutotraderBlockEntity;
import com.cosmocraft.trading_cells.feature.trader.adapters.output.AutotraderRegistrationAdapter;
import com.cosmocraft.trading_cells.gametest.shared.BlockEntityStateFixtures;
import com.cosmocraft.trading_cells.gametest.shared.GameTestFixtures;
import com.cosmocraft.trading_cells.platform.neoforge.bootstrap.TradingCells;
import com.cosmocraft.trading_cells.platform.neoforge.machine.AbstractPortableMachineBlock;
import java.util.Optional;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;

/** Verifies the public inventory and offer selection contracts of the Autotrader. */
final class AutotraderPaymentGameTests {
    private AutotraderPaymentGameTests() {
    }

    static void verify(GameTestHelper helper) {
        helper.setBlock(GameTestFixtures.TEST_POS, AutotraderRegistrationAdapter.AUTOTRADER_BLOCK.get());
        var machine = helper.getBlockEntity(GameTestFixtures.TEST_POS, AutotraderBlockEntity.class);
        int firstA = AutotraderBlockEntity.FIRST_INPUT_A_SLOT;
        int firstB = AutotraderBlockEntity.FIRST_INPUT_B_SLOT;
        int firstOutput = AutotraderBlockEntity.FIRST_OUTPUT_SLOT;

        Direction facing = machine.getBlockState().getValue(AbstractPortableMachineBlock.FACING);
        int[] exposed = machine.getSlotsForFace(facing.getClockWise());
        helper.assertValueEqual(exposed[0], firstA, "First A slot is unchanged");
        exposed[0] = firstOutput;
        helper.assertValueEqual(machine.getSlotsForFace(facing.getClockWise())[0], firstA,
                "External callers cannot corrupt the automation slots");

        var villager = EntityTypes.VILLAGER.create(helper.getLevel(), EntitySpawnReason.LOAD);
        helper.assertTrue(villager != null, "Villager created");
        var profession = helper.getLevel().registryAccess().lookupOrThrow(Registries.VILLAGER_PROFESSION)
                .getOrThrow(VillagerProfession.FARMER);
        villager.setVillagerData(villager.getVillagerData().withProfession(profession).withLevel(1));
        villager.setVillagerXp(1);
        var offers = new MerchantOffers();
        offers.add(new MerchantOffer(new ItemCost(Items.EMERALD, 3),
                Optional.of(new ItemCost(Items.WHEAT, 2)), new ItemStack(Items.BREAD), 12, 2, 0.05F));
        offers.add(new MerchantOffer(new ItemCost(Items.EMERALD, 3),
                new ItemStack(Items.APPLE), 12, 2, 0.05F));
        villager.setOffers(offers);
        var capture = new ItemStack(CapturedMobStackAdapter.capturerItem(CapturedMobKind.VILLAGER));
        CapturedMobStackAdapter.setData(CapturedMobKind.VILLAGER, capture,
                CapturedMobStackAdapter.createVillagerData(villager));
        machine.insertVillagerFromCapturer(capture);
        villager.discard();
        helper.assertValueEqual(machine.offersSnapshot().size(), 2, "Two fixed offers loaded");

        machine.setItem(firstA, new ItemStack(Items.EMERALD, 1));
        machine.setItem(firstA + 1, new ItemStack(Items.EMERALD, 4));
        machine.setItem(firstB, new ItemStack(Items.WHEAT, 1));
        machine.processTick();
        helper.assertTrue(machine.getItem(firstOutput).isEmpty(), "Incomplete second cost prevents trading");
        helper.assertValueEqual(machine.getItem(firstA).getCount(), 1, "No partial payment consumed");
        machine.setItem(firstB + 1, new ItemStack(Items.WHEAT, 4));
        machine.processTick();
        helper.assertTrue(machine.getItem(firstOutput).is(Items.BREAD), "Exactly one trade produces bread");
        helper.assertValueEqual(machine.getItem(firstOutput).getCount(), 1, "One result produced");
        helper.assertTrue(machine.getItem(firstA).isEmpty() && machine.getItem(firstB).isEmpty(),
                "Payment consumes the first slots before the next ones");
        helper.assertValueEqual(machine.getItem(firstA + 1).getCount(), 2, "Exact first cost consumed");
        helper.assertValueEqual(machine.getItem(firstB + 1).getCount(), 3, "Exact second cost consumed");

        var player = helper.makeMockServerPlayer(GameType.SURVIVAL);
        var inventory = player.getInventory();
        for (int slot = 0; slot < 36; slot++) {
            inventory.setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
        }
        inventory.setItem(0, new ItemStack(Items.WHEAT, 62));
        helper.assertTrue(!machine.trySelectOffer(player, 1), "Partial return cannot change the offer");
        helper.assertValueEqual(inventory.getItem(0).getCount(), 62, "Player inventory unchanged on failure");
        helper.assertValueEqual(machine.getItem(firstB + 1).getCount(), 3, "Second payment unchanged on failure");
        helper.assertTrue(machine.selectedOffer().getResult().is(Items.BREAD), "Old offer remains selected");
        inventory.setItem(1, ItemStack.EMPTY);
        helper.assertTrue(machine.trySelectOffer(player, 1), "Complete return changes the offer");
        helper.assertTrue(machine.selectedOffer().getResult().is(Items.APPLE), "New offer selected");
        helper.assertValueEqual(inventory.getItem(0).getCount(), 64, "Return merges first");
        helper.assertValueEqual(inventory.getItem(1).getCount(), 1, "Return places the remainder");
        helper.assertTrue(machine.getItem(firstB + 1).isEmpty(), "Incompatible second payment removed");
        helper.assertValueEqual(machine.getItem(firstA + 1).getCount(), 2, "Compatible first payment retained");
        helper.succeed();
    }

    /** Exhausts four payment stacks, with a full-output stop and a persisted reload halfway. */
    static void bulkAutomaticTrade(GameTestHelper helper) {
        BulkTradeProfile.runRounds("automatic", () -> bulkAutomaticTradeOnce(helper));
        helper.succeed();
    }

    private static long bulkAutomaticTradeOnce(GameTestHelper helper) {
        helper.setBlock(GameTestFixtures.TEST_POS, Blocks.AIR);
        final int operations = 4 * 64;
        final int initialVillagerXp = 250;
        var pos = GameTestFixtures.TEST_POS;
        helper.setBlock(pos, AutotraderRegistrationAdapter.AUTOTRADER_BLOCK.get());
        var machine = helper.getBlockEntity(pos, AutotraderBlockEntity.class);
        var villager = EntityTypes.VILLAGER.create(helper.getLevel(), EntitySpawnReason.LOAD);
        helper.assertTrue(villager != null, "Villager created");
        try {
            var profession = helper.getLevel().registryAccess().lookupOrThrow(Registries.VILLAGER_PROFESSION)
                    .getOrThrow(VillagerProfession.FARMER);
            villager.setVillagerData(villager.getVillagerData().withProfession(profession).withLevel(5));
            villager.setVillagerXp(initialVillagerXp);
            var offers = new MerchantOffers();
            offers.add(new MerchantOffer(new ItemCost(Items.EMERALD), Optional.of(new ItemCost(Items.WHEAT)),
                    new ItemStack(Items.BREAD), operations + 1, 2, 0.0F));
            villager.setOffers(offers);
            var capture = new ItemStack(CapturedMobStackAdapter.capturerItem(CapturedMobKind.VILLAGER));
            CapturedMobStackAdapter.setData(CapturedMobKind.VILLAGER, capture,
                    CapturedMobStackAdapter.createVillagerData(villager));
            machine.insertVillagerFromCapturer(capture);
        } finally {
            villager.discard();
        }

        for (int slot = 0; slot < 4; slot++) {
            machine.setItem(AutotraderBlockEntity.FIRST_INPUT_A_SLOT + slot, new ItemStack(Items.EMERALD, 64));
            machine.setItem(AutotraderBlockEntity.FIRST_INPUT_B_SLOT + slot, new ItemStack(Items.WHEAT, 64));
        }
        BlockEntityStateFixtures.fillIndexedSlots(helper, machine, "Slot",
                AutotraderBlockEntity.FIRST_OUTPUT_SLOT, 8, new ItemStack(Items.COBBLESTONE, 64));
        for (int tick = 0; tick < 20; tick++) {
            machine.processTick();
        }
        assertBalance(helper, machine, operations, 0, initialVillagerXp);
        for (int slot = AutotraderBlockEntity.FIRST_OUTPUT_SLOT; slot < AutotraderBlockEntity.CONTAINER_SIZE; slot++) {
            helper.assertTrue(machine.getItem(slot).is(Items.COBBLESTONE)
                    && machine.getItem(slot).getCount() == 64, "Blocked output remains intact");
        }
        BlockEntityStateFixtures.clearIndexedSlots(helper, machine, "Slot",
                AutotraderBlockEntity.FIRST_OUTPUT_SLOT, 8);

        long started = System.nanoTime();
        for (int tick = 0; tick < operations / 2; tick++) {
            machine.processTick();
        }
        long elapsed = System.nanoTime() - started;
        assertBalance(helper, machine, operations, operations / 2, initialVillagerXp);
        int rewardBeforeReload = machine.storedExperience();
        var saved = machine.saveWithFullMetadata(helper.getLevel().registryAccess());
        helper.setBlock(pos, Blocks.AIR);
        helper.setBlock(pos, AutotraderRegistrationAdapter.AUTOTRADER_BLOCK.get());
        var restored = helper.getBlockEntity(pos, AutotraderBlockEntity.class);
        helper.assertTrue(restored != machine, "Fresh block entity after reload");
        restored.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING,
                helper.getLevel().registryAccess(), saved));
        assertBalance(helper, restored, operations, operations / 2, initialVillagerXp);
        helper.assertValueEqual(restored.storedExperience(), rewardBeforeReload, "XP survives reload");

        started = System.nanoTime();
        for (int tick = 0; tick < operations / 2; tick++) {
            restored.processTick();
        }
        elapsed += System.nanoTime() - started;
        assertBalance(helper, restored, operations, operations, initialVillagerXp);
        int finalReward = restored.storedExperience();
        for (int tick = 0; tick < 20; tick++) {
            restored.processTick();
        }
        assertBalance(helper, restored, operations, operations, initialVillagerXp);
        helper.assertValueEqual(restored.storedExperience(), finalReward, "No reward without payment");
        TradingCells.LOGGER.info("AUTOTRADER_BULK_PROBE operations={} elapsed_ns={} reward_xp={}",
                operations, elapsed, finalReward);
        restored.clearContent();
        helper.setBlock(pos, Blocks.AIR);
        return elapsed;
    }

    private static void assertBalance(GameTestHelper helper, AutotraderBlockEntity machine,
            int operations, int completed, int initialVillagerXp) {
        int emeralds = 0;
        int wheat = 0;
        int bread = 0;
        for (int slot = AutotraderBlockEntity.FIRST_INPUT_A_SLOT;
                slot < AutotraderBlockEntity.FIRST_INPUT_B_SLOT; slot++) {
            var stack = machine.getItem(slot);
            helper.assertTrue(stack.isEmpty() || stack.is(Items.EMERALD), "First payment identity preserved");
            emeralds += stack.getCount();
        }
        for (int slot = AutotraderBlockEntity.FIRST_INPUT_B_SLOT;
                slot < AutotraderBlockEntity.FIRST_OUTPUT_SLOT; slot++) {
            var stack = machine.getItem(slot);
            helper.assertTrue(stack.isEmpty() || stack.is(Items.WHEAT), "Second payment identity preserved");
            wheat += stack.getCount();
        }
        for (int slot = AutotraderBlockEntity.FIRST_OUTPUT_SLOT; slot < AutotraderBlockEntity.CONTAINER_SIZE; slot++) {
            var stack = machine.getItem(slot);
            helper.assertTrue(stack.isEmpty() || stack.is(Items.BREAD)
                    || completed == 0 && stack.is(Items.COBBLESTONE), "Output identity preserved");
            if (stack.is(Items.BREAD)) {
                bread += stack.getCount();
            }
        }
        helper.assertValueEqual(emeralds, operations - completed, "Exact first payment balance");
        helper.assertValueEqual(wheat, operations - completed, "Exact second payment balance");
        helper.assertValueEqual(bread, completed, "Exact output balance");
        helper.assertValueEqual(machine.villagerXpSnapshot(), initialVillagerXp + 2 * completed, "Career XP balance");
        helper.assertTrue(machine.storedExperience() >= 3 * completed
                && machine.storedExperience() <= 6 * completed, "Reward XP bound");
        helper.assertValueEqual(machine.villagerDataSnapshot().level(), 5, "Master career unchanged");
        helper.assertValueEqual(machine.offersSnapshot().size(), 1, "Fixed offer preserved");
    }
}
