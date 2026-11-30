package com.cosmocraft.trading_cells.gametest.feature.logistics;

import com.cosmocraft.trading_cells.feature.logistics.adapters.input.*;
import com.cosmocraft.trading_cells.feature.logistics.adapters.output.LogisticsRegistrationAdapter;
import com.cosmocraft.trading_cells.feature.logistics.domain.model.*;
import com.cosmocraft.trading_cells.gametest.shared.GameTestCase;
import com.cosmocraft.trading_cells.platform.neoforge.network.NetworkTerminalActionPayload;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import static com.cosmocraft.trading_cells.gametest.feature.logistics.LogisticsTestFixtures.*;

public final class LogisticsMenuGameTests {
    private LogisticsMenuGameTests() { }

    public static List<GameTestCase> tests() {
        return List.of(new GameTestCase("logistics_terminal_cursor_and_crafting", 160, LogisticsMenuGameTests::cursor),
                new GameTestCase("logistics_terminal_pending_route", 160, LogisticsMenuGameTests::pendingRoute),
                new GameTestCase("logistics_terminal_matching_inventory_deposit", 160, LogisticsMenuGameTests::matchingDeposit),
                new GameTestCase("logistics_copy_partial_invalid_fields", 20, LogisticsMenuGameTests::clipboard),
                new GameTestCase("logistics_terminal_shared_chest_count", 160, LogisticsMenuGameTests::sharedChest),
                new GameTestCase("logistics_horizontal_farm_extraction", 100, LogisticsMenuGameTests::horizontalFarm));
    }

    private static void sharedChest(GameTestHelper helper) {
        var chest = net.minecraft.world.level.block.Blocks.CHEST.defaultBlockState()
                .setValue(net.minecraft.world.level.block.ChestBlock.FACING, Direction.WEST);
        helper.setBlock(SOURCE, chest.setValue(net.minecraft.world.level.block.ChestBlock.TYPE,
                net.minecraft.world.level.block.state.properties.ChestType.RIGHT));
        helper.setBlock(SOURCE.south(), chest.setValue(net.minecraft.world.level.block.ChestBlock.TYPE,
                net.minecraft.world.level.block.state.properties.ChestType.LEFT));
        // Neighbour updates during placement can reset the first half.
        helper.setBlock(SOURCE, chest.setValue(net.minecraft.world.level.block.ChestBlock.TYPE,
                net.minecraft.world.level.block.state.properties.ChestType.RIGHT));
        var storage = helper.getBlockEntity(SOURCE, net.minecraft.world.level.block.entity.ChestBlockEntity.class);
        storage.setItem(0, new ItemStack(Items.DIAMOND, 64));
        var origin = pipe(helper, ORIGIN, PipeKind.ITEM);
        var second = pipe(helper, ORIGIN.south(), PipeKind.ITEM);
        origin.setMode(Direction.WEST, PipeSideMode.INSERT);
        second.setMode(Direction.WEST, PipeSideMode.INSERT);
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(
                network(helper).topologyReady(origin.getBlockPos(), LogisticsResourceType.ITEM), "Shared chest route ready"))
                .thenExecute(() -> {
                    var listed = network(helper).resourcesFrom(origin.getBlockPos(), LogisticsResourceType.ITEM);
                    helper.assertValueEqual(listed.size(), 1, "One logical resource");
                    helper.assertValueEqual(listed.getFirst().amount(), 64L, "Two chest connections count storage only once");
                    var incremental = network(helper).beginListing(origin.getBlockPos(), LogisticsResourceType.ITEM);
                    helper.assertTrue(incremental.advance(), "Small listing finishes within budget");
                    helper.assertValueEqual(incremental.result().getFirst().amount(), 64L, "Incremental terminal count agrees");
                    var target = new net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler(1);
                    var resource = listed.getFirst();
                    helper.assertValueEqual(network(helper).transferFromNetwork(origin.getBlockPos(), resource.adapterId(),
                            resource.resourceId(), resource.componentFingerprint(), target, 1), 1L, "Withdraw one");
                    helper.assertValueEqual(network(helper).resourcesFrom(origin.getBlockPos(), LogisticsResourceType.ITEM)
                            .getFirst().amount(), 63L, "Display decreases by one, not two");
                }).thenSucceed();
    }

    private static void matchingDeposit(GameTestHelper helper) {
        var storage = barrel(helper, SOURCE, Items.DIAMOND, 0);
        helper.setBlock(ORIGIN.east(), LogisticsRegistrationAdapter.TERMINAL_BLOCK.get());
        var terminal = helper.getBlockEntity(ORIGIN.east(), NetworkTerminalBlockEntity.class);
        var pipe = pipe(helper, ORIGIN, PipeKind.ITEM);
        pipe.setMode(Direction.WEST, PipeSideMode.INSERT);
        var player = connectedPlayer(helper, GameType.SURVIVAL);
        player.setPos(Vec3.atCenterOf(terminal.getBlockPos()));
        var menu = new NetworkTerminalMenu(18, player.getInventory(), terminal, player, false);
        player.containerMenu = menu;
        player.getInventory().setItem(0, new ItemStack(Items.DIAMOND, 23));
        player.getInventory().setItem(9, new ItemStack(Items.DIAMOND, 47));
        player.getInventory().setItem(10, new ItemStack(Items.EMERALD, 13));
        var named = new ItemStack(Items.DIAMOND, 7);
        named.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Keep"));
        player.getInventory().setItem(11, named);
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.DIAMOND, 5));
        menu.setCarried(new ItemStack(Items.STICK, 3));
        menu.handleAction(player, new NetworkTerminalActionPayload(menu.containerId, NetworkTerminalActionPayload.Action.INSERT_INVENTORY,
                LogisticsResourceType.ITEM, 0, "", InteractionHand.MAIN_HAND, null, Identifier.parse("minecraft:diamond"),
                com.cosmocraft.trading_cells.feature.logistics.adapters.neoforge.LogisticsComponentData
                        .fingerprint(new ItemStack(Items.DIAMOND).getComponentsPatch()), Long.MAX_VALUE));
        helper.startSequence().thenWaitUntil(() -> {
            menu.broadcastChanges();
            helper.assertValueEqual(count(storage, Items.DIAMOND), 70, "Bulk matching deposit resumes once network is ready");
        }).thenExecute(() -> {
            helper.assertValueEqual(player.getInventory().getItem(11), named, "Named variant is not selected by bare item");
            helper.assertValueEqual(player.getInventory().countItem(Items.EMERALD), 13, "Other resource stays in inventory");
            helper.assertValueEqual(player.getOffhandItem().getCount(), 5, "Bulk deposit excludes offhand");
            helper.assertTrue(menu.getCarried().is(Items.STICK) && menu.getCarried().getCount() == 3, "Bulk deposit leaves cursor intact");
        }).thenSucceed();
    }

    private static void pendingRoute(GameTestHelper helper) {
        var storage = barrel(helper, SOURCE, Items.OAK_LOG, 0);
        helper.setBlock(ORIGIN.east(), LogisticsRegistrationAdapter.CRAFTING_TERMINAL_BLOCK.get());
        var terminal = helper.getBlockEntity(ORIGIN.east(), NetworkTerminalBlockEntity.class);
        var pipe = pipe(helper, ORIGIN, PipeKind.ITEM);
        pipe.setMode(Direction.WEST, PipeSideMode.INSERT);
        var player = connectedPlayer(helper, GameType.SURVIVAL);
        player.setPos(Vec3.atCenterOf(terminal.getBlockPos()));
        var menu = new NetworkTerminalMenu(14, player.getInventory(), terminal, player, true);
        player.containerMenu = menu;
        menu.setCarried(new ItemStack(Items.OAK_LOG, 64));
        menu.handleAction(player, action(menu, NetworkTerminalActionPayload.Action.CURSOR_DEPOSIT, 64));
        helper.assertValueEqual(menu.getCarried().getCount(), 64, "Unready route leaves cursor untouched");
        helper.startSequence().thenWaitUntil(() -> {
            menu.broadcastChanges();
            helper.assertTrue(menu.getCarried().isEmpty(), "Queued deposit resumes after rebuilding route");
        }).thenExecute(() -> {
            helper.assertValueEqual(count(storage, Items.OAK_LOG), 64, "Queued deposit conserves whole stack");
            pipe.setPriority(Direction.WEST, 2);
            menu.setCarried(new ItemStack(Items.IRON_INGOT, 5));
            menu.handleAction(player, action(menu, NetworkTerminalActionPayload.Action.CURSOR_DEPOSIT, 5));
            menu.setCarried(new ItemStack(Items.DIAMOND, 3));
        }).thenWaitUntil(() -> {
            menu.broadcastChanges();
            helper.assertTrue(network(helper).topologyReady(pipe.getBlockPos(), LogisticsResourceType.ITEM), "Second rebuild ready");
        }).thenExecute(() -> {
            helper.assertValueEqual(menu.getCarried().getCount(), 3, "Changing cursor cancels pending transfer");
            helper.assertValueEqual(count(storage, Items.DIAMOND), 0, "Different cursor resource never deposited");
        }).thenSucceed();
    }

    private static void cursor(GameTestHelper helper) {
        var source = barrel(helper, SOURCE, Items.OAK_LOG, 8);
        helper.setBlock(ORIGIN.east(), LogisticsRegistrationAdapter.CRAFTING_TERMINAL_BLOCK.get());
        var terminal = helper.getBlockEntity(ORIGIN.east(), NetworkTerminalBlockEntity.class);
        var pipe = pipe(helper, ORIGIN, PipeKind.ITEM);
        pipe.setMode(Direction.WEST, PipeSideMode.INSERT);
        var player = connectedPlayer(helper, GameType.SURVIVAL);
        player.setPos(Vec3.atCenterOf(terminal.getBlockPos()));
        var menu = new NetworkTerminalMenu(13, player.getInventory(), terminal, player, true);
        player.containerMenu = menu;
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(
                network(helper).topologyReady(pipe.getBlockPos(), LogisticsResourceType.ITEM), "Routes ready"))
                .thenExecute(() -> {
                    menu.handleAction(player, NetworkTerminalActionPayload.view(13, LogisticsResourceType.ITEM, 0, ""));
                    var entry = menu.entries().getFirst();
                    menu.handleAction(player, new NetworkTerminalActionPayload(13, NetworkTerminalActionPayload.Action.CURSOR_WITHDRAW,
                            LogisticsResourceType.ITEM, 0, "", InteractionHand.MAIN_HAND, entry.adapterId(), entry.resourceId(), entry.componentFingerprint(), 1));
                    helper.assertTrue(menu.getCarried().is(Items.OAK_LOG), "Network pickup uses cursor from INSERT storage");
                    helper.assertValueEqual(count(source, Items.OAK_LOG), 7, "Pickup consumes exactly one log");
                    menu.handleAction(player, action(menu, NetworkTerminalActionPayload.Action.GHOST, 1));
                    helper.assertTrue(menu.craftingResult().is(Items.OAK_PLANKS), "Ghost grid previews real recipe");
                    menu.craftingGrid().stream().filter(stack -> !stack.isEmpty()).findFirst().orElseThrow().setCount(0);
                    menu.craftingResult().setCount(0);
                    helper.assertTrue(menu.craftingGrid().stream().anyMatch(stack -> stack.is(Items.OAK_LOG)),
                            "External ghost-grid mutation cannot alter server ingredients");
                    helper.assertValueEqual(menu.craftingResult().getCount(), 4, "External preview mutation is isolated");
                    menu.handleAction(player, action(menu, NetworkTerminalActionPayload.Action.CURSOR_DEPOSIT, 1));
                    helper.assertTrue(menu.getCarried().isEmpty(), "Deposit clears only transferred cursor items");
                    menu.handleAction(player, action(menu, NetworkTerminalActionPayload.Action.CRAFT_CURSOR, 1));
                    helper.assertTrue(menu.getCarried().is(Items.OAK_PLANKS), "Recipe output goes to cursor");
                    helper.assertValueEqual(menu.getCarried().getCount(), 4, "Exact recipe output");
                    helper.assertValueEqual(count(source, Items.OAK_LOG), 7, "Crafting consumes INSERT storage shown by terminal");
                }).thenIdle(1).thenWaitUntil(() -> helper.assertTrue(
                        network(helper).topologyReady(pipe.getBlockPos(), LogisticsResourceType.ITEM), "Routes ready after neighboring test updates"))
                .thenExecute(() -> {
                    menu.handleAction(player, action(menu, NetworkTerminalActionPayload.Action.CRAFT_STACK, 64));
                    helper.assertValueEqual(count(source, Items.OAK_LOG), 0, "Bulk crafting stops when ingredients run out");
                    helper.assertValueEqual(player.getInventory().countItem(Items.OAK_PLANKS), 28, "Shift crafts available recipes into inventory");
                    menu.removed(player);
                    helper.assertValueEqual(player.getInventory().countItem(Items.OAK_PLANKS), 32, "Closing returns cursor without loss");
                }).thenSucceed();
    }

    private static NetworkTerminalActionPayload action(NetworkTerminalMenu menu, NetworkTerminalActionPayload.Action action, long amount) {
        return new NetworkTerminalActionPayload(menu.containerId, action, LogisticsResourceType.ITEM,
                0, "", InteractionHand.MAIN_HAND, null, null, "", amount);
    }

    private static void clipboard(GameTestHelper helper) {
        var original = new PipeFaceConfiguration();
        original.setPriority(35);
        var pasted = PipeConfigurationClipboard.paste("""
                {"schema_version":1,"priority":2147483648,"item":{"enabled":false,"channel":"IRON",
                "mode":"BLACKLIST","rules":[{"kind":"ID","id":"minecraft:iron_ingot"},
                {"kind":"ID","id":"missing:unknown"},{"kind":"TAG","id":"missing:tag"}]}}
                """, original);
        helper.assertValueEqual(pasted.priority(), 35, "Overflow leaves destination priority unchanged");
        var profile = pasted.profile(LogisticsResourceType.ITEM);
        helper.assertFalse(profile.enabled(), "Per-resource activation copied");
        helper.assertValueEqual(profile.channel(), "iron", "Channel normalized");
        helper.assertValueEqual(profile.filters().size(), 1, "Unknown IDs and tags ignored individually");
        helper.assertFalse(profile.allows(rule -> true), "Blacklist denies selected resource");
        helper.assertTrue(profile.allows(rule -> false), "Blacklist permits other resources");
        var roundTrip = PipeConfigurationClipboard.paste(PipeConfigurationClipboard.copy(pasted), original);
        helper.assertValueEqual(roundTrip.profile(LogisticsResourceType.ITEM), profile, "Clipboard roundtrip exact");
        var partial = PipeConfigurationClipboard.paste("""
                {"schema_version":1,"priority":[],"item":{"enabled":"true","channel":{},"mode":"unknown",
                "routing":null,"rules":[false,{"kind":"ID","id":"minecraft:diamond","action":"unknown",
                "component_match":"EXACT","components":"not compound",
                "target":{"dimension":"minecraft:overworld","x":"invalid","y":64,"z":0}}]}}
                """, pasted);
        var partialProfile = partial.profile(LogisticsResourceType.ITEM);
        helper.assertValueEqual(partial.priority(), 35, "Malformed priority preserves current value");
        helper.assertFalse(partialProfile.enabled(), "Nonboolean activation preserves current value");
        helper.assertValueEqual(partialProfile.channel(), profile.channel(), "Malformed channel preserves current value");
        helper.assertValueEqual(partialProfile.filterMode(), profile.filterMode(), "Unknown filter mode preserves current value");
        helper.assertValueEqual(partialProfile.routingMode(), profile.routingMode(), "Null routing preserves current value");
        helper.assertValueEqual(partialProfile.filters().size(), 1, "Malformed sibling does not discard valid rule");
        var partialRule = partialProfile.filters().getFirst();
        helper.assertValueEqual(partialRule.key(), "minecraft:diamond", "Valid resource retained");
        helper.assertValueEqual(partialRule.action(), PipeFilterRule.Action.ALLOW, "Invalid action defaults to allow");
        helper.assertValueEqual(partialRule.componentMatch(), PipeFilterRule.ComponentMatch.IGNORE, "Malformed components ignored");
        helper.assertTrue(partialRule.target() == null, "Malformed target ignored independently");
        for (String invalid : List.of("[]", "{", "{\"schema_version\":2}")) {
            var unchanged = PipeConfigurationClipboard.paste(invalid, pasted);
            helper.assertValueEqual(unchanged.profile(LogisticsResourceType.ITEM), profile, "Invalid root preserves profile");
            helper.assertValueEqual(unchanged.priority(), pasted.priority(), "Invalid root preserves priority");
        }
        var whitelist = new PipeResourceProfile(true, "", List.of(), PipeResourceProfile.FilterMode.WHITELIST);
        helper.assertFalse(whitelist.allows(rule -> false), "Empty whitelist accepts nothing");
        helper.assertTrue(new PipeResourceProfile(true, "", profile.filters(), PipeResourceProfile.FilterMode.OFF)
                .allows(rule -> true), "Disabled filters keep entries but allow resources");
        helper.succeed();
    }

    private static void horizontalFarm(GameTestHelper helper) {
        helper.setBlock(SOURCE, com.cosmocraft.trading_cells.feature.mobfarm.adapters.output.MobFarmRegistrationAdapter.BLOCK.get());
        var farm = helper.getBlockEntity(SOURCE, com.cosmocraft.trading_cells.feature.mobfarm.adapters.input.MobFarmBlockEntity.class);
        com.cosmocraft.trading_cells.gametest.shared.BlockEntityStateFixtures.fillIndexedSlots(helper, farm,
                "Slot", com.cosmocraft.trading_cells.feature.mobfarm.adapters.input.MobFarmBlockEntity.FIRST_OUTPUT_SLOT,
                1, new ItemStack(Items.ROTTEN_FLESH, 8));
        helper.assertValueEqual(farm.getItem(com.cosmocraft.trading_cells.feature.mobfarm.adapters.input.MobFarmBlockEntity.FIRST_OUTPUT_SLOT)
                .getCount(), 8, "Fixture contains actual produced loot");
        var target = barrel(helper, TARGET, Items.ROTTEN_FLESH, 0);
        var origin = line(helper, PipeKind.ITEM);
        origin.setMode(Direction.WEST, PipeSideMode.EXTRACT);
        helper.startSequence().thenWaitUntil(() -> helper.assertValueEqual(count(target, Items.ROTTEN_FLESH), 8,
                "Horizontal pipe extracts farm loot through the side")).thenSucceed();
    }
}
