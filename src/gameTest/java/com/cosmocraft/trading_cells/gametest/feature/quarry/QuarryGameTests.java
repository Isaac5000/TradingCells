package com.cosmocraft.trading_cells.gametest.feature.quarry;

import com.cosmocraft.trading_cells.gametest.shared.GameTestCase;
import com.cosmocraft.trading_cells.gametest.shared.GameTestFixtures;
import java.util.List;
import com.cosmocraft.trading_cells.feature.quarry.adapters.input.QuarryBlockEntity;
import com.cosmocraft.trading_cells.feature.quarry.adapters.input.QuarryMaterialCatalog;
import com.cosmocraft.trading_cells.feature.quarry.adapters.input.QuarryBiomeProfiles;
import com.cosmocraft.trading_cells.feature.quarry.adapters.input.VillagerQuarryMenuLayout;
import com.cosmocraft.trading_cells.feature.quarry.domain.model.QuarryKind;
import com.cosmocraft.trading_cells.feature.quarry.domain.model.QuarryUpgradeTier;
import com.cosmocraft.trading_cells.feature.quarry.adapters.output.QuarryRegistrationAdapter;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import com.cosmocraft.trading_cells.gametest.shared.BlockEntityStateFixtures;

/** Behaviour-oriented GameTests for Quarry. */
public final class QuarryGameTests {
    private QuarryGameTests() {
    }

    public static List<GameTestCase> tests() {
        return List.of(
            new GameTestCase("quarry_partial_output_capacity", 20,
                    QuarryGameTests::quarryPartialOutputCapacity),
            new GameTestCase("quarry_filters_preserve_roll_and_pause", 40, QuarryGameTests::filters),
            new GameTestCase("quarry_biome_terrain_and_ore_weights", 40, QuarryGameTests::biomeTerrainAndOreWeights),
            new GameTestCase("quarry_reserved_essence_slot_layout", 40, QuarryGameTests::reservedEssenceSlotLayout)
        );
    }

    private static int weight(QuarryMaterialCatalog.CatalogSnapshot snapshot, String id) {
        return snapshot.entries().stream()
                .filter(entry -> entry.definition().id().equals(
                        Identifier.fromNamespaceAndPath("trading_cells", id)))
                .mapToInt(QuarryMaterialCatalog.CatalogEntry::weight)
                .findFirst().orElse(0);
    }

    private static QuarryMaterialCatalog.CatalogSnapshot biome(String dimension, String biome) {
        return QuarryMaterialCatalog.snapshot(
                QuarryKind.OVERWORLD, QuarryUpgradeTier.NETHERITE, new ItemStack(Items.NETHERITE_PICKAXE),
                false, 0, Identifier.parse(dimension), Identifier.parse("minecraft:" + biome));
    }

    private static void biomeTerrainAndOreWeights(GameTestHelper helper) {
        var desert = biome("minecraft:overworld", "desert");
        var badlands = biome("minecraft:overworld", "badlands");
        var plains = biome("minecraft:overworld", "plains");
        var taiga = biome("minecraft:overworld", "old_growth_pine_taiga");
        var mushroom = biome("minecraft:overworld", "mushroom_fields");
        var mountain = biome("minecraft:overworld", "stony_peaks");
        helper.assertTrue(weight(desert, "terrain_sand") > 0
                && weight(desert, "terrain_sandstone") > 0
                && weight(desert, "stone") > 0, "Desert produces sand, sandstone and stone");
        helper.assertValueEqual(weight(desert, "terrain_red_sand"), 0, "No red sand in normal desert");
        helper.assertTrue(weight(badlands, "terrain_red_sand") > 0
                && weight(badlands, "terrain_red_sandstone") > 0
                && weight(badlands, "terrain_terracotta") > 0, "Badlands provides red sand and terracotta");
        helper.assertTrue(weight(badlands, "gold") > weight(plains, "gold"),
                "Badlands gold is more common than in plains");
        helper.assertTrue(weight(plains, "terrain_grass_block") > 0
                && weight(plains, "terrain_dirt") > 0, "Grass and dirt exist in plains");
        helper.assertTrue(weight(taiga, "terrain_podzol") > 0
                && weight(mushroom, "terrain_mycelium") > 0, "Special surface blocks follow biomes");
        helper.assertTrue(weight(mountain, "emerald") > weight(plains, "emerald"),
                "Emerald distribution depends on biome");
        var delta = biome("minecraft:the_nether", "basalt_deltas");
        var soul = biome("minecraft:the_nether", "soul_sand_valley");
        helper.assertTrue(weight(delta, "basalt") > 0 && weight(delta, "blackstone") > 0,
                "Basalt deltas provide basalt and blackstone");
        helper.assertValueEqual(weight(soul, "basalt"), 0,
                "Soul sand valleys do not use the basalt delta pool");
        helper.assertTrue(weight(soul, "terrain_soul_sand") > 0
                && weight(soul, "terrain_soul_soil") > 0,
                "Soul valleys provide both soul substrates");
        helper.assertTrue(weight(biome("minecraft:the_nether", "crimson_forest"), "terrain_crimson_nylium") > 0
                && weight(biome("minecraft:the_nether", "warped_forest"), "terrain_warped_nylium") > 0,
                "Nether fungal biomes provide their respective nylium");
        var end = biome("minecraft:the_end", "end_highlands");
        helper.assertTrue(weight(end, "terrain_end_stone") > 0, "End yields end stone");
        helper.assertValueEqual(weight(end, "stone"), 0, "End does not pretend to contain overworld stone");
        helper.assertTrue(biome("example_moon:dimension", "plains").entries().isEmpty(),
                "Unknown modded dimension has no invented materials without datapack");
        var configured = QuarryMaterialCatalog.snapshot(
                QuarryKind.OVERWORLD, QuarryUpgradeTier.NETHERITE,
                new ItemStack(Items.NETHERITE_PICKAXE), false, 0,
                Identifier.parse("example_moon:dimension"),
                Identifier.parse("example_moon:dunes"));
        helper.assertValueEqual(weight(configured, "terrain_sand"), 6_500,
                "Modded dimension receives only its datapack-defined biome materials");
        helper.assertValueEqual(weight(configured, "stone"), 500,
                "Modded biome profile sets exact per-material weights");
        helper.assertValueEqual(weight(configured, "terrain_red_sand"), 0,
                "Modded biome profile never invents unrelated surface materials");
        helper.succeed();
    }

    private static void reservedEssenceSlotLayout(GameTestHelper helper) {
        helper.setBlock(GameTestFixtures.TEST_POS, QuarryRegistrationAdapter.QUARRY_BLOCK.get());
        var quarry = helper.getBlockEntity(GameTestFixtures.TEST_POS, QuarryBlockEntity.class);
        helper.assertValueEqual(QuarryBlockEntity.SPEED_SLOT, 30, "Speed slot NBT index remains unchanged");
        helper.assertValueEqual(QuarryBlockEntity.BIOME_ESSENCE_SLOT, 31, "Essence slot is appended");
        helper.assertValueEqual(QuarryBlockEntity.OUTPUT_SLOT_COUNT, 27, "Outputs are not moved");
        helper.assertTrue(VillagerQuarryMenuLayout.PICKAXE_SLOT_Y < VillagerQuarryMenuLayout.WORKER_SLOT_Y
                        && VillagerQuarryMenuLayout.WORKER_SLOT_Y < VillagerQuarryMenuLayout.BIOME_ESSENCE_SLOT_Y
                        && VillagerQuarryMenuLayout.BIOME_ESSENCE_SLOT_Y < VillagerQuarryMenuLayout.UPGRADE_SLOT_Y
                        && VillagerQuarryMenuLayout.UPGRADE_SLOT_Y < VillagerQuarryMenuLayout.SPEED_SLOT_Y,
                "Visible order is pickaxe, villager, biome essence, materials and speed");
        // A shared layout must center the real server menu hitboxes within
        // the client-drawn input rows, not merely arrange their labels.
        var player = helper.makeMockServerPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        var menu = quarry.createMenu(1, player.getInventory(), player);
        helper.assertTrue(menu != null, "The quarry menu is available for layout verification");
        int[] inputs = {
                QuarryBlockEntity.PICKAXE_SLOT,
                QuarryBlockEntity.WORKER_SLOT,
                QuarryBlockEntity.BIOME_ESSENCE_SLOT,
                QuarryBlockEntity.UPGRADE_SLOT,
                QuarryBlockEntity.SPEED_SLOT
        };
        for (int row = 0; row < inputs.length; row++) {
            var slot = menu.getSlot(inputs[row]);
            int rowTop = VillagerQuarryMenuLayout.inputRowY(row);
            int frameTop = slot.y - VillagerQuarryMenuLayout.SLOT_ITEM_INSET;
            int frameLeft = slot.x - VillagerQuarryMenuLayout.SLOT_ITEM_INSET;
            int topInset = frameTop - rowTop;
            int bottomInset = rowTop + VillagerQuarryMenuLayout.INPUT_ROW_HEIGHT
                    - (frameTop + VillagerQuarryMenuLayout.SLOT_FRAME_SIZE);
            int leftInset = frameLeft - VillagerQuarryMenuLayout.INPUT_ROW_X;
            int rightInset = VillagerQuarryMenuLayout.INPUT_ROW_X
                    + VillagerQuarryMenuLayout.INPUT_ICON_COLUMN_WIDTH
                    - (frameLeft + VillagerQuarryMenuLayout.SLOT_FRAME_SIZE);
            helper.assertValueEqual(topInset, bottomInset,
                    "Slot frame has equal top/bottom margins in input row " + row);
            helper.assertValueEqual(leftInset, rightInset,
                    "Slot frame has equal left/right margins in input row " + row);
            helper.assertValueEqual(topInset, 4,
                    "The 18px frame is centered with 4px padding in input row " + row);
        }
        quarry.setItem(QuarryBlockEntity.BIOME_ESSENCE_SLOT, new ItemStack(Items.DIRT));
        helper.assertTrue(quarry.getItem(QuarryBlockEntity.BIOME_ESSENCE_SLOT).isEmpty(),
                "Ordinary blocks cannot bypass the future essence tag");
        helper.assertTrue(java.util.Arrays.stream(quarry.getSlotsForFace(net.minecraft.core.Direction.NORTH))
                        .anyMatch(slot -> slot == QuarryBlockEntity.BIOME_ESSENCE_SLOT),
                "Future essence may be inserted through the input capability");
        helper.succeed();
    }

    private static void filters(GameTestHelper helper) {
        helper.setBlock(GameTestFixtures.TEST_POS, QuarryRegistrationAdapter.QUARRY_BLOCK.get());
        var quarry = helper.getBlockEntity(GameTestFixtures.TEST_POS, QuarryBlockEntity.class);
        quarry.setItem(0, GameTestFixtures.adultVillagerCapture(helper));
        quarry.setItem(1, new ItemStack(Items.DIAMOND_PICKAXE));
        var catalog = quarry.catalogSnapshot();
        helper.assertTrue(quarry.enabled() && !quarry.whitelist(), "Legacy defaults are enabled and blacklist");
        quarry.processTick();
        CompoundTag rolled = quarry.saveWithFullMetadata(helper.getLevel().registryAccess());
        Identifier selected = Identifier.parse(rolled.getStringOr("PendingMaterial", ""));
        helper.assertTrue(quarry.toggleMaterial(selected) && !quarry.collects(selected), "Blacklist excludes marked material");
        helper.assertTrue(quarry.catalogSnapshot() == catalog, "Filtering never rebuilds weighted selection");
        helper.assertFalse(quarry.toggleMaterial(Identifier.parse("external_test:missing")), "Unknown material rejected");
        quarry.toggleEnabled();
        CompoundTag paused = quarry.saveWithFullMetadata(helper.getLevel().registryAccess());
        reload(helper, quarry, paused);
        quarry.processTick();
        helper.assertValueEqual(quarry.dataAccess().get(0), rolled.getIntOr("CycleTicks", -1), "Pause survives reload without advancing");
        helper.assertTrue(!quarry.enabled() && !quarry.collects(selected), "Filter and pause persist");
        helper.assertValueEqual(quarry.saveWithFullMetadata(helper.getLevel().registryAccess()).getStringOr("PendingMaterial", ""),
                selected.toString(), "Pausing keeps the selected material");
        quarry.toggleEnabled();
        BlockEntityStateFixtures.fillIndexedSlots(helper, quarry, "Slot", 3, 27, new ItemStack(Items.COBBLESTONE, 64));
        int damage = quarry.getItem(1).getDamageValue();
        quarry.processTick();
        helper.assertValueEqual(quarry.dataAccess().get(0), rolled.getIntOr("CycleTicks", 0) + 1,
                "Discarded material still advances with full outputs");
        quarry.dataAccess().set(0, quarry.dataAccess().get(1) - 1);
        quarry.processTick();
        helper.assertValueEqual(quarry.dataAccess().get(0), 0, "Discarded cycle completes normally");
        helper.assertValueEqual(quarry.getItem(1).getDamageValue(), damage + 1, "Discarded cycle charges tool wear");
        helper.assertTrue(quarry.lastResult().isEmpty(), "Discarded cycle produces no result");
        helper.assertValueEqual(quarry.getItem(3).getCount(), 64, "Existing outputs unchanged");

        // Restore the same roll, then change only the filter and storage capacity.
        reload(helper, quarry, rolled);
        quarry.toggleFilterMode();
        helper.assertFalse(quarry.collects(selected), "Empty whitelist collects nothing");
        quarry.toggleMaterial(selected);
        helper.assertTrue(quarry.collects(selected), "Whitelist collects marked material");
        var allowed = quarry.saveWithFullMetadata(helper.getLevel().registryAccess());
        reload(helper, quarry, allowed);
        helper.assertTrue(quarry.whitelist() && quarry.collects(selected), "Whitelist survives reload");
        BlockEntityStateFixtures.fillIndexedSlots(helper, quarry, "Slot", 3, 27, new ItemStack(Items.COBBLESTONE, 64));
        quarry.dataAccess().set(0, quarry.dataAccess().get(1) - 1);
        int before = quarry.getItem(1).getDamageValue();
        quarry.processTick();
        helper.assertValueEqual(quarry.getItem(1).getDamageValue(), before, "Blocked output charges no wear");
        helper.assertValueEqual(quarry.saveWithFullMetadata(helper.getLevel().registryAccess()).getStringOr("PendingMaterial", ""),
                selected.toString(), "Full output never rerolls");
        quarry.removeItem(3, 64);
        quarry.processTick();
        helper.assertFalse(quarry.getItem(3).isEmpty(), "Selected result reaches freed output");
        helper.assertValueEqual(quarry.getItem(1).getDamageValue(), before + 1, "Accepted cycle charges once");
        var player = helper.makeMockServerPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        player.setPos(net.minecraft.world.phys.Vec3.atCenterOf(quarry.getBlockPos()));
        var menu = (com.cosmocraft.trading_cells.feature.quarry.adapters.input.QuarryMenu)
                quarry.createMenu(12, player.getInventory(), player);
        menu.broadcastChanges();
        menu.toggleMaterial(player, menu.filterRevision() - 1, selected);
        helper.assertTrue(quarry.collects(selected), "Stale filter edit rejected");
        menu.toggleMaterial(player, menu.filterRevision(), Identifier.parse("external_test:missing"));
        helper.assertTrue(quarry.collects(selected), "Unknown network selection rejected");
        menu.toggleMaterial(player, menu.filterRevision(), selected);
        helper.assertFalse(quarry.collects(selected), "Current menu edit accepted");
        menu.toggleMaterial(player, menu.filterRevision(), selected);
        quarry.toggleEnabled();
        quarry.prepareForBlockDrop(helper.getLevel().registryAccess());
        var dropped = quarry.getPreparedBlockDropData(helper.getLevel().registryAccess());
        reload(helper, quarry, dropped);
        helper.assertTrue(!quarry.enabled() && quarry.whitelist() && quarry.collects(selected),
                "Portable block snapshot retains pause and filter");
        helper.succeed();
    }

    private static void reload(GameTestHelper helper, QuarryBlockEntity quarry, CompoundTag state) {
        quarry.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), state));
    }

    private static void quarryPartialOutputCapacity(GameTestHelper helper) {
        helper.setBlock(GameTestFixtures.TEST_POS, QuarryRegistrationAdapter.QUARRY_BLOCK.get());
        QuarryBlockEntity quarry = helper.getBlockEntity(GameTestFixtures.TEST_POS, QuarryBlockEntity.class);
        quarry.setItem(QuarryBlockEntity.WORKER_SLOT, GameTestFixtures.adultVillagerCapture(helper));
        quarry.setItem(QuarryBlockEntity.PICKAXE_SLOT, new ItemStack(Items.WOODEN_PICKAXE));
        prepareQuarryPartialOutput(helper, quarry);
        quarry.dataAccess().set(0, quarry.dataAccess().get(1) - 1);

        quarry.processTick();

        helper.assertValueEqual(
                quarry.getItem(QuarryBlockEntity.FIRST_OUTPUT_SLOT).getCount(),
                64,
                "Quarry must fill the remaining compatible capacity and discard only the overflow"
        );
        quarry.processTick();
        helper.assertValueEqual(
                quarry.dataAccess().get(0),
                0,
                "Quarry must pause the next cycle once no output has capacity"
        );
        helper.succeed();
    }

    private static void prepareQuarryPartialOutput(GameTestHelper helper, QuarryBlockEntity quarry) {
        BlockEntityStateFixtures.fillIndexedSlots(helper, quarry, "Slot",
                QuarryBlockEntity.FIRST_OUTPUT_SLOT, 1, new ItemStack(Items.REDSTONE, 63));
        BlockEntityStateFixtures.fillIndexedSlots(helper, quarry, "Slot",
                QuarryBlockEntity.FIRST_OUTPUT_SLOT + 1, QuarryBlockEntity.OUTPUT_SLOT_COUNT - 1,
                new ItemStack(Items.COBBLESTONE, 64));
        CompoundTag state = quarry.saveWithFullMetadata(helper.getLevel().registryAccess());
        state.putInt("PendingResultCount", 1);
        state.put("PendingResult0", ItemStack.CODEC.encodeStart(
                helper.getLevel().registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE),
                new ItemStack(Items.REDSTONE, 8)).getOrThrow());
        reload(helper, quarry, state);
    }
}