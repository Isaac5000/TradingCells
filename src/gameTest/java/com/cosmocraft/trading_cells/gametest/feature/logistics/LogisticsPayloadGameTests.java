package com.cosmocraft.trading_cells.gametest.feature.logistics;

import com.cosmocraft.trading_cells.feature.logistics.adapters.input.NetworkTerminalMenu;
import com.cosmocraft.trading_cells.feature.logistics.adapters.input.LogisticsNetworkManager;
import com.cosmocraft.trading_cells.feature.logistics.adapters.api.LogisticsResourceSnapshot;
import com.cosmocraft.trading_cells.feature.trader.adapters.minecraft.TemporaryTradeDiscountStore;
import com.cosmocraft.trading_cells.feature.trader.domain.service.TradeDiscountPolicy;
import com.cosmocraft.trading_cells.platform.neoforge.diagnostics.BoundedFailureLog;
import net.minecraft.network.chat.Component;
import com.cosmocraft.trading_cells.feature.logistics.adapters.input.NetworkCraftingCatalog;
import com.cosmocraft.trading_cells.feature.mobfarm.adapters.interaction.InteractionHarvestResult;
import com.cosmocraft.trading_cells.feature.trader.adapters.minecraft.PiglinBarterCatalog;
import com.cosmocraft.trading_cells.platform.neoforge.network.InfuserAutomationPayload;
import com.cosmocraft.trading_cells.feature.mobfarm.adapters.input.MobFarmMenu;
import com.cosmocraft.trading_cells.platform.neoforge.network.MobSimulationLootPayload;
import com.cosmocraft.trading_cells.platform.neoforge.network.NetworkCraftingSyncPayload;
import com.cosmocraft.trading_cells.platform.neoforge.network.PipeMenuSyncPayload;
import com.cosmocraft.trading_cells.platform.neoforge.network.QuarryCatalogSyncPayload;
import net.minecraft.nbt.CompoundTag;
import com.cosmocraft.trading_cells.feature.logistics.adapters.input.PipeFaceConfiguration;
import com.cosmocraft.trading_cells.feature.logistics.domain.model.LogisticsResourceType;
import com.cosmocraft.trading_cells.gametest.shared.GameTestCase;
import com.cosmocraft.trading_cells.platform.neoforge.network.NetworkTerminalActionPayload;
import com.cosmocraft.trading_cells.platform.neoforge.network.NetworkTerminalSyncPayload;
import com.cosmocraft.trading_cells.platform.neoforge.network.PipeConfigurationPayload;
import io.netty.buffer.Unpooled;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.network.connection.ConnectionType;

public final class LogisticsPayloadGameTests {
    private LogisticsPayloadGameTests() {
    }

    public static List<GameTestCase> tests() {
        return List.of(
                new GameTestCase("bounded_compatibility_diagnostics", 20, LogisticsPayloadGameTests::boundedDiagnostics),
                new GameTestCase("machine_snapshot_ownership", 20, LogisticsPayloadGameTests::snapshotOwnership),
                new GameTestCase("logistics_pipe_payload_bounds", 20, LogisticsPayloadGameTests::pipe),
                new GameTestCase("logistics_channel_payload_bounds", 20, LogisticsPayloadGameTests::channels),
                new GameTestCase("logistics_terminal_payload_long_amounts", 20, LogisticsPayloadGameTests::terminal),
                new GameTestCase("logistics_terminal_ignores_stale_revision", 20, LogisticsPayloadGameTests::revisions));
    }

    private static void boundedDiagnostics(GameTestHelper helper) {
        var diagnostics = new BoundedFailureLog<String>(2);
        var failure = new IllegalStateException("Intentional diagnostic regression probe");
        helper.assertTrue(diagnostics.report("a", "First probe", failure), "First failure reported");
        helper.assertFalse(diagnostics.report("a", "Duplicate probe", failure), "Repeated failure suppressed");
        helper.assertTrue(diagnostics.report("b", "Second probe", failure), "Other key reported");
        helper.assertFalse(diagnostics.report("c", "Overflow probe", failure), "Capacity is bounded");
        helper.succeed();
    }

    private static void snapshotOwnership(GameTestHelper helper) {
        var input = new ItemStack(Items.DIAMOND, 2);
        var grid = new java.util.ArrayList<>(java.util.Collections.nCopies(9, ItemStack.EMPTY));
        grid.set(0, input);
        var crafting = new NetworkCraftingSyncPayload(7, grid, input);
        var terminalEntry = new NetworkTerminalSyncPayload.Entry(id("trading_cells", "item"),
                id("minecraft", "diamond"), "", "Diamond", input, 20);
        var lootEntry = new MobFarmMenu.LootEntry(input, true, 100, 1, 3);
        var quarryEntry = new QuarryCatalogSyncPayload.Entry(id("minecraft", "diamond"), input, input, input, input,
                100, 1, 3, 0, 1.0, true, true, false, 0, "");
        var infusion = new InfuserAutomationPayload(7, "test:recipe", input, null);
        var harvest = new InteractionHarvestResult(input, List.of(input), InteractionHarvestResult.Status.READY);
        var barter = new PiglinBarterCatalog.Entry(input, List.of(input), 1, 3);
        var ingredients = new java.util.ArrayList<net.minecraft.world.item.crafting.display.SlotDisplay>();
        var recipe = new NetworkCraftingCatalog.Entry(id("test", "recipe"), input, ingredients, 1);
        ingredients.add(null);
        var resource = new LogisticsResourceSnapshot<>("test", id("minecraft", "diamond"), "",
                Component.literal("Diamond"), input, 20);
        var aggregate = new LogisticsNetworkManager.AggregatedResource(id("trading_cells", "item"),
                LogisticsResourceType.ITEM, id("minecraft", "diamond"), "", Component.literal("Diamond"), input, 20);
        var offerIdentity = new CompoundTag();
        offerIdentity.putInt("probe", 12);
        var discounts = new TemporaryTradeDiscountStore.ActiveDiscounts(
                List.of(new TradeDiscountPolicy.ActiveDiscount<>(offerIdentity, 100L)), helper.getLevel().registryAccess());
        offerIdentity.putInt("probe", 99);
        discounts.entries().getFirst().offerIdentity().putInt("probe", 100);
        helper.assertValueEqual(discounts.entries().getFirst().offerIdentity().getInt("probe").orElseThrow(), 12,
                "Discount identity cannot be mutated through snapshots");
        resource.icon().setCount(40);
        aggregate.icon().setCount(40);
        input.setCount(32);
        helper.assertValueEqual(resource.icon().getCount(), 1, "Resource icon stays normalized");
        helper.assertValueEqual(aggregate.icon().getCount(), 2, "Aggregate owns its icon");
        grid.set(0, ItemStack.EMPTY);
        crafting.grid().getFirst().setCount(40);
        crafting.result().setCount(40);
        terminalEntry.icon().setCount(40);
        lootEntry.stack().setCount(40);
        quarryEntry.preview().setCount(40);
        quarryEntry.normalResult().setCount(40);
        quarryEntry.silkResult().setCount(40);
        quarryEntry.deepResult().setCount(40);
        infusion.result().setCount(40);
        harvest.remainder().setCount(40);
        harvest.products().getFirst().setCount(40);
        barter.filter().setCount(40);
        barter.outputs().getFirst().setCount(40);
        recipe.result().setCount(40);
        helper.assertValueEqual(roundTrip(helper, InfuserAutomationPayload.STREAM_CODEC, infusion)
                .result().getCount(), 2, "Infusion sync owns recipe result");
        helper.assertValueEqual(harvest.remainder().getCount(), 2, "Pending harvest owns remainder");
        helper.assertValueEqual(harvest.products().getFirst().getCount(), 2, "Pending harvest owns products");
        helper.assertValueEqual(barter.filter().getCount(), 2, "Barter catalog owns filter");
        helper.assertValueEqual(barter.outputs().getFirst().getCount(), 2, "Barter catalog owns output");
        helper.assertValueEqual(recipe.result().getCount(), 2, "Crafting catalog owns result");
        helper.assertTrue(recipe.ingredients().isEmpty(), "Crafting catalog owns ingredient list");
        var decoded = roundTrip(helper, NetworkCraftingSyncPayload.STREAM_CODEC, crafting);
        helper.assertValueEqual(decoded.grid().getFirst().getCount(), 2, "Crafting ingredient owned by message");
        helper.assertValueEqual(decoded.result().getCount(), 2, "Crafting result owned by message");
        helper.assertValueEqual(terminalEntry.icon().getCount(), 1, "Terminal icon retains normalized count");
        var loot = roundTrip(helper, MobSimulationLootPayload.STREAM_CODEC,
                new MobSimulationLootPayload(7, 1, List.of(lootEntry)));
        helper.assertValueEqual(loot.entries().getFirst().stack().getCount(), 2, "Loot message owns display stack");
        for (ItemStack stack : List.of(quarryEntry.preview(), quarryEntry.normalResult(),
                quarryEntry.silkResult(), quarryEntry.deepResult())) {
            helper.assertValueEqual(stack.getCount(), 2, "Quarry display owns each stack");
        }
        var tag = new CompoundTag();
        tag.putInt("probe", 12);
        var pipe = new PipeConfigurationPayload(BlockPos.ZERO, Direction.UP, InteractionHand.MAIN_HAND, 1, tag);
        var menuState = new PipeMenuSyncPayload(7, 1, 1, tag);
        tag.putInt("probe", 99);
        pipe.configuration().putInt("probe", 100);
        menuState.configuration().putInt("probe", 100);
        helper.assertValueEqual(roundTrip(helper, PipeConfigurationPayload.STREAM_CODEC, pipe)
                .configuration().getInt("probe").orElseThrow(), 12, "Pipe request owns original NBT");
        helper.assertValueEqual(roundTrip(helper, PipeMenuSyncPayload.STREAM_CODEC, menuState)
                .configuration().getInt("probe").orElseThrow(), 12, "Pipe snapshot owns original NBT");
        helper.succeed();
    }

    private static void channels(GameTestHelper helper) {
        var query = new com.cosmocraft.trading_cells.platform.neoforge.network.PipeChannelQueryPayload(2, LogisticsResourceType.GAS, "x".repeat(256), true);
        helper.assertValueEqual(roundTrip(helper, com.cosmocraft.trading_cells.platform.neoforge.network.PipeChannelQueryPayload.STREAM_CODEC, query), query, "Maximum query roundtrip");
        var result = new com.cosmocraft.trading_cells.platform.neoforge.network.PipeChannelSuggestionsPayload(2, LogisticsResourceType.GAS, "x",
                java.util.Collections.nCopies(16, "x".repeat(256)), true);
        helper.assertValueEqual(roundTrip(helper, com.cosmocraft.trading_cells.platform.neoforge.network.PipeChannelSuggestionsPayload.STREAM_CODEC, result), result, "Maximum response roundtrip");
        var state = new com.cosmocraft.trading_cells.platform.neoforge.network.PipeMenuSyncPayload(2, Long.MAX_VALUE, Long.MAX_VALUE, new PipeFaceConfiguration().save());
        helper.assertValueEqual(roundTrip(helper, com.cosmocraft.trading_cells.platform.neoforge.network.PipeMenuSyncPayload.STREAM_CODEC, state), state, "Menu revision and physical generation roundtrip");
        var buffer = buffer(helper);
        try {
            buffer.writeContainerId(2); buffer.writeVarInt(LogisticsResourceType.ITEM.ordinal()); buffer.writeUtf(""); buffer.writeVarInt(Integer.MAX_VALUE);
            boolean rejected = false;
            try { com.cosmocraft.trading_cells.platform.neoforge.network.PipeChannelSuggestionsPayload.STREAM_CODEC.decode(buffer); }
            catch (IllegalArgumentException expected) { rejected = true; }
            helper.assertTrue(rejected, "Reject oversized result count before allocating entries");
        } finally { buffer.release(); }
        helper.succeed();
    }

    private static void pipe(GameTestHelper helper) {
        var face = new PipeFaceConfiguration();
        face.setPriority(Integer.MIN_VALUE);
        var payload = new PipeConfigurationPayload(new BlockPos(-30, -60, 90), Direction.WEST,
                InteractionHand.OFF_HAND, Long.MAX_VALUE, face.save());
        helper.assertValueEqual(roundTrip(helper, PipeConfigurationPayload.STREAM_CODEC, payload), payload,
                "Exact position, hand, priority and revision round trip");
        for (int invalidField = 0; invalidField < 3; invalidField++) {
            var input = buffer(helper);
            try {
                input.writeLong(BlockPos.ZERO.asLong());
                input.writeByte(invalidField == 0 ? 255 : Direction.UP.ordinal());
                input.writeByte(invalidField == 1 ? 255 : InteractionHand.MAIN_HAND.ordinal());
                input.writeVarLong(invalidField == 2 ? -1 : 0);
                input.writeNbt(face.save());
                boolean rejected = false;
                try {
                    PipeConfigurationPayload.STREAM_CODEC.decode(input);
                } catch (IllegalArgumentException expected) {
                    rejected = true;
                }
                helper.assertTrue(rejected, "Reject invalid face, hand or revision before applying configuration");
            } finally {
                input.release();
            }
        }
        helper.succeed();
    }

    private static void terminal(GameTestHelper helper) {
        for (LogisticsResourceType type : LogisticsResourceType.values()) {
            var action = new NetworkTerminalActionPayload(7, NetworkTerminalActionPayload.Action.WITHDRAW,
                    type, 0, "", InteractionHand.OFF_HAND, id("trading_cells", type.serializedName()),
                    id("minecraft", "diamond"), "{}", Long.MAX_VALUE);
            helper.assertValueEqual(roundTrip(helper, NetworkTerminalActionPayload.STREAM_CODEC, action), action,
                    "Terminal preserves long quantities and resource identity");
        }
        var entry = new NetworkTerminalSyncPayload.Entry(id("trading_cells", "item"), id("minecraft", "diamond"),
                "{}", "Diamond", new ItemStack(Items.DIAMOND), Long.MAX_VALUE);
        var page = new NetworkTerminalSyncPayload(1, 7, LogisticsResourceType.ITEM, 0, 1, 8,
                true, List.of(entry), List.of());
        var decoded = roundTrip(helper, NetworkTerminalSyncPayload.STREAM_CODEC, page);
        helper.assertValueEqual(decoded.entries().getFirst().amount(), Long.MAX_VALUE, "Listing amount cannot overflow");
        helper.assertTrue(ItemStack.matches(decoded.entries().getFirst().icon(), entry.icon()), "Icon round trip");
        helper.succeed();
    }

    private static void revisions(GameTestHelper helper) {
        var player = helper.makeMockServerPlayer(GameType.SURVIVAL);
        var menu = new NetworkTerminalMenu(7, player.getInventory(), false);
        var entry = new NetworkTerminalSyncPayload.Entry(id("trading_cells", "item"), id("minecraft", "diamond"),
                "{}", "Diamond", new ItemStack(Items.DIAMOND), 64);
        menu.applyServerState(new NetworkTerminalSyncPayload(1, 7, LogisticsResourceType.ITEM, 0, 1, 9,
                true, List.of(entry), List.of()));
        menu.applyServerState(new NetworkTerminalSyncPayload(1, 7, LogisticsResourceType.FLUID, 0, 1, 8,
                true, List.of(), List.of()));
        helper.assertValueEqual(menu.revision(), 9L, "Older revision ignored");
        helper.assertValueEqual(menu.selectedType(), LogisticsResourceType.ITEM, "Older page cannot change tab");
        helper.assertValueEqual(menu.entries().size(), 1, "Older page cannot erase entries");
        helper.succeed();
    }

    private static RegistryFriendlyByteBuf buffer(GameTestHelper helper) {
        return new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess(), ConnectionType.OTHER);
    }

    private static <T> T roundTrip(GameTestHelper helper, StreamCodec<RegistryFriendlyByteBuf, T> codec, T value) {
        var buffer = buffer(helper);
        try {
            codec.encode(buffer, value);
            T decoded = codec.decode(buffer);
            helper.assertValueEqual(buffer.readableBytes(), 0, "No trailing payload bytes");
            return decoded;
        } finally {
            buffer.release();
        }
    }

    private static Identifier id(String namespace, String path) {
        return Identifier.fromNamespaceAndPath(namespace, path);
    }
}
