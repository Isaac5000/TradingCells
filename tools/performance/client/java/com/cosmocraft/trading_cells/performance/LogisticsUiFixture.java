package com.cosmocraft.trading_cells.performance;

import com.mojang.blaze3d.platform.InputConstants;

import com.cosmocraft.trading_cells.feature.logistics.adapters.input.*;
import com.cosmocraft.trading_cells.feature.logistics.adapters.output.LogisticsRegistrationAdapter;
import com.cosmocraft.trading_cells.feature.logistics.domain.model.*;
import java.util.HashSet;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;

/** Opt-in screenshot fixture, installed only in a benchmark's disposable world copy. */
final class LogisticsUiFixture {
    private static final HashSet<UUID> PREPARED = new HashSet<>();
    private static boolean inspected;
    private static boolean terminalKeyboardChecked;
    private static int phase;
    private static long nextAction;
    private static long checkStarted;
    private static volatile boolean scenePrepared;
    private LogisticsUiFixture() { }

    static void inspect(net.minecraft.client.Minecraft minecraft) {
        if (OilRigUiFixture.active()) { OilRigUiFixture.inspect(minecraft); return; }
        if (StormUiFixture.active()) { StormUiFixture.inspect(minecraft); return; }
        if (MachineFixesUiFixture.active()) { MachineFixesUiFixture.inspect(minecraft); return; }
        if (InteractionFarmUiFixture.active()) { InteractionFarmUiFixture.inspect(minecraft); return; }
        if (EssenceAutomationUiFixture.active()) { EssenceAutomationUiFixture.inspect(minecraft); return; }
        if (ItemTextureUiFixture.active()) { ItemTextureUiFixture.inspect(minecraft); return; }
        if (InfusionUiFixture.active()) { InfusionUiFixture.inspect(minecraft); return; }
        if (TooltipUiFixture.active()) { TooltipUiFixture.inspect(minecraft); return; }
        if (MobSimulationUiFixture.active()) { MobSimulationUiFixture.inspect(minecraft); return; }
        if (worldScene()) {
            return;
        }
        if (!(minecraft.gui.screen() instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> screen)) { return; }
        if (!inspected) {
            inspected = true;
            System.out.println("Logistics UI slot count: " + screen.getMenu().slots.size());
        }
        if (screen instanceof com.cosmocraft.trading_cells.feature.logistics.adapters.output.client.PipeConfigurationScreen pipeScreen) {
            if (System.getProperty("trading_cells.performance.client.uiFixture", "").equals("interactions")) {
                PipeInteractionUiFixture.inspect(pipeScreen);
                return;
            }
            if (System.getProperty("trading_cells.performance.client.uiFixture", "").equals("materials")) {
                phase = 2;
                return;
            }
            checkPipeEditor(pipeScreen);
            return;
        }
        if (!(screen instanceof com.cosmocraft.trading_cells.feature.logistics.adapters.output.client.NetworkTerminalScreen terminal)
                || System.nanoTime() < nextAction || phase >= 12) { return; }
        var menu = terminal.getMenu();
        if (checkStarted == 0) { checkStarted = System.nanoTime(); }
        if (System.nanoTime() - checkStarted > 30_000_000_000L) {
            throw new IllegalStateException("Logistics UI action timed out at phase " + phase);
        }
        int left = screen.getLeftPos(), top = screen.getTopPos();
        if (phase == 0) { MachineFixesUiFixture.verifySearchFooter(screen, 0); }
        switch (phase) {
            case 0 -> {
                if (!terminalKeyboardChecked) {
                    var search = screen.children().stream().filter(net.minecraft.client.gui.components.EditBox.class::isInstance)
                            .map(net.minecraft.client.gui.components.EditBox.class::cast).findFirst().orElseThrow();
                    PipeInteractionUiFixture.checkTyping(screen, search);
                    terminalKeyboardChecked = true;
                    System.out.println("Terminal search consumes inventory, drop and hotbar keys while typing");
                }
                int index = java.util.stream.IntStream.range(0, menu.entries().size())
                        .filter(i -> menu.entries().get(i).icon().is(Items.OAK_LOG)).findFirst().orElse(-1);
                if (index < 0) { return; }
                click(screen, left + 186 + index % 8 * 18 + 8, top + 71 + index / 8 * 18 + 8);
            }
            case 1 -> {
                if (!menu.getCarried().is(Items.OAK_LOG)) { return; }
                click(screen, left + 31, top + 60);
            }
            case 2 -> {
                if (!menu.craftingResult().is(Items.OAK_PLANKS)) { return; }
                click(screen, left + 206, top + 79);
            }
            case 3 -> {
                if (!menu.getCarried().isEmpty()) { return; }
                click(screen, left + 143, top + 80);
            }
            case 4 -> {
                if (!menu.getCarried().is(Items.OAK_PLANKS) || menu.getCarried().getCount() != 4) {
                    return;
                }
                click(screen, left + 206, top + 79);
            }
            case 5 -> {
                System.out.println("Logistics UI pickup, ghost recipe, deposit and crafting verified");
                click(screen, left + 320, top + 34);
            }
            case 6 -> {
                terminal.mouseScrolled(left + 220, top + 110, 0, -3);
                for (int index = 0; index < 36; index++) {
                    var slot = menu.slots.get(index);
                    if (!slot.isActive() || slot.x < 12 || slot.x > 156 || slot.y < 124 || slot.y > 182) {
                        throw new IllegalStateException("Terminal player slot moved outside its inventory: " + index);
                    }
                }
            }
            case 7 -> {
                if (menu.page() != 1 || menu.entries().size() < 80) { return; }
                System.out.println("Logistics smooth-scroll window covers both partial boundary rows");
            }
            case 8 -> click(screen, left + 45, top + 34);
            case 9 -> {
                if (menu.selectedType() != LogisticsResourceType.ITEM) { return; }
                click(screen, left + 92, top + 132);
            }
            case 10 -> {
                if (!menu.getCarried().is(Items.STICK)) { return; }
                var event = new net.minecraft.client.input.MouseButtonEvent(left + 20, top + 132,
                        new net.minecraft.client.input.MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, InputConstants.MOD_SHIFT));
                screen.mouseClicked(event, false);
                screen.mouseReleased(event);
                screen.mouseClicked(event, true);
                screen.mouseReleased(event);
            }
            case 11 -> {
                if (!menu.getSlot(0).getItem().isEmpty() || !menu.getSlot(1).getItem().isEmpty()) { return; }
                if (!menu.getCarried().is(Items.STICK) || menu.getCarried().getCount() != 3
                        || !menu.getSlot(2).getItem().is(Items.EMERALD) || menu.getSlot(2).getItem().getCount() != 5
                        || !menu.getSlot(3).getItem().has(net.minecraft.core.component.DataComponents.CUSTOM_NAME)) {
                    throw new IllegalStateException("Shift double-click changed the cursor or a different item variant");
                }
                click(screen, left + 92, top + 132);
                System.out.println("Terminal Shift double-click deposits matching stacks with a carried item and preserves variants");
            }
            default -> { }
        }
        phase++;
        nextAction = System.nanoTime() + 700_000_000L;
    }

    static boolean readyForCapture() {
        if (OilRigUiFixture.active()) { return OilRigUiFixture.ready(); }
        if (StormUiFixture.active()) { return StormUiFixture.ready(); }
        if (MachineFixesUiFixture.active()) { return MachineFixesUiFixture.ready(); }
        if (InteractionFarmUiFixture.active()) { return InteractionFarmUiFixture.ready(); }
        if (EssenceAutomationUiFixture.active()) { return EssenceAutomationUiFixture.ready(); }
        if (ItemTextureUiFixture.active()) { return ItemTextureUiFixture.ready(); }
        if (InfusionUiFixture.active()) { return InfusionUiFixture.ready(); }
        if (TooltipUiFixture.active()) { return TooltipUiFixture.ready(); }
        if (MobSimulationUiFixture.active()) { return MobSimulationUiFixture.ready(); }
        if (worldScene()) { return scenePrepared; }
        if (System.getProperty("trading_cells.performance.client.uiFixture", "").equals("interactions")) { return PipeInteractionUiFixture.ready(); }
        if (System.getProperty("trading_cells.performance.client.uiFixture", "").equals("rules")) { return phase >= 8; }
        return System.getProperty("trading_cells.performance.client.uiFixture", "").equals("crafting") ? phase >= 12 : phase >= 2;
    }

    static boolean worldScene() {
        if (StormUiFixture.active() || MachineFixesUiFixture.active()) { return true; }
        String fixture = System.getProperty("trading_cells.performance.client.uiFixture", "");
        return InteractionFarmUiFixture.active() || EssenceAutomationUiFixture.active() || ItemTextureUiFixture.active() || TooltipUiFixture.active() || fixture.equals("connections") || fixture.equals("caps") || fixture.equals("terminals")
                || MobSimulationUiFixture.modelScene() || InfusionUiFixture.modelScene();
    }

    private static void checkPipeEditor(com.cosmocraft.trading_cells.feature.logistics.adapters.output.client.PipeConfigurationScreen screen) {
        boolean advanced = System.getProperty("trading_cells.performance.client.uiFixture", "").equals("rules");
        if (phase >= (advanced ? 8 : 2) || System.nanoTime() < nextAction) { return; }
        int left = screen.getLeftPos(), top = screen.getTopPos();
        if (phase == 0) { MachineFixesUiFixture.verifySearchFooter(screen, 0); }
        if (advanced && phase >= 2) {
            var menu = screen.getMenu();
            if (phase >= 6) {
                var field = screen.children().stream().filter(net.minecraft.client.gui.components.EditBox.class::isInstance)
                        .map(net.minecraft.client.gui.components.EditBox.class::cast).filter(box -> box.getY() == top + 92).findFirst().orElseThrow();
                if (phase == 6) {
                    click(screen, left + 25, top + 96); field.setValue("me"); phase++;
                } else {
                    var suggestions = menu.channelSuggestions();
                    if (suggestions == null || !suggestions.complete() || !suggestions.prefix().equals("almacen/me")) { return; }
                    if (!suggestions.channels().contains("almacen/metales")) { throw new IllegalStateException("Channel completion missed saved rule"); }
                    click(screen, left + 35, top + 112);
                    if (!field.getValue().equals("metales")) { throw new IllegalStateException("Completion duplicated the parent channel"); }
                    System.out.println("Bounded server channel completion and subchannel prefix verified"); phase++;
                }
                nextAction = System.nanoTime() + 700_000_000L;
                return;
            }
            if (phase == 2 || phase == 5) {
                if (phase == 5) {
                    var rule = menu.initial().profile(LogisticsResourceType.ITEM).filters().getFirst();
                    if (!rule.inverted() || rule.target() == null || !rule.routeChannel().equals("almacen/metales")
                            || rule.componentMatch() != PipeFilterRule.ComponentMatch.SUBSET) {
                        throw new IllegalStateException("Advanced pipe rule did not persist");
                    }
                    System.out.println("Advanced pipe rule, marker ghost slot, NBT, inversion and subchannel verified");
                }
                click(screen, left + 90, top + 60);
                click(screen, left + 268, top + 107);
                phase++;
            } else if (phase == 3) {
                screen.children().stream().filter(net.minecraft.client.gui.components.EditBox.class::isInstance)
                        .map(net.minecraft.client.gui.components.EditBox.class::cast).forEach(box -> {
                            if (box.getY() == top + 58) { box.setValue("{\"minecraft:custom_data\":{grade:1}}"); }
                            if (box.getY() == top + 92) { box.setValue("metales"); }
                        });
                click(screen, left + 300, top + 66);
                click(screen, left + 214, top + 172);
                click(screen, left + 152, top + 132);
                if (!(menu.getCarried().getItem() instanceof PipeTargetSelectorItem)) { throw new IllegalStateException("Marker pickup failed"); }
                click(screen, left + 212, top + 134);
                if (!(menu.getCarried().getItem() instanceof PipeTargetSelectorItem)) { throw new IllegalStateException("Ghost destination consumed marker"); }
                click(screen, left + 152, top + 132);
                click(screen, left + 310, top + 193);
                phase++;
            } else {
                screen.onClose(); phase++;
            }
            nextAction = System.nanoTime() + 700_000_000L;
            return;
        }
        if (phase == 0) {
            screen.children().stream().filter(child -> child instanceof net.minecraft.client.gui.components.EditBox)
                    .map(child -> (net.minecraft.client.gui.components.EditBox) child).forEach(box -> {
                        if (box.getY() == top + 28) { box.setValue("100000"); }
                        if (box.getY() == top + 148) { box.setValue("almacen"); }
                    });
            click(screen, left + 21, top + 98);
            click(screen, left + 223, top + 107);
            screen.children().stream().filter(child -> child instanceof net.minecraft.client.gui.components.EditBox)
                    .map(child -> (net.minecraft.client.gui.components.EditBox) child)
                    .filter(box -> box.getY() == top + 24).forEach(box -> box.setValue("minecraft:iron_ingot"));
            click(screen, left + 310, top + 193);
            screen.onClose();
            phase = 1;
        } else {
            var settings = screen.getMenu().initial();
            var profile = settings.profile(LogisticsResourceType.ITEM);
            if (settings.priority() != 100000 || !profile.channel().equals("almacen")
                    || profile.filterMode() != PipeResourceProfile.FilterMode.WHITELIST || profile.filters().size() != 1) {
                throw new IllegalStateException("Pipe editor did not persist edits on close");
            }
            System.out.println("Logistics pipe editor autosave and reopen verified");
            phase = 2;
        }
    }

    private static void click(net.minecraft.client.gui.screens.Screen screen, int x, int y) {
        var event = new net.minecraft.client.input.MouseButtonEvent(x, y, new net.minecraft.client.input.MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0));
        screen.mouseClicked(event, false);
        screen.mouseReleased(event);
    }

    static void prepare(ServerPlayer player, BlockPos pos) {
        String fixture = System.getProperty("trading_cells.performance.client.uiFixture", "");
        if (fixture.isEmpty() || !PREPARED.add(player.getUUID())) { return; }
        if (MachineFixesUiFixture.active()) { MachineFixesUiFixture.prepare(player, pos); return; }
        if (StormUiFixture.active()) { StormUiFixture.prepare(player, pos); return; }
        if (InteractionFarmUiFixture.active()) { InteractionFarmUiFixture.prepare(player, pos); return; }
        var level = player.level();
        if (EssenceAutomationUiFixture.active()) { EssenceAutomationUiFixture.prepare(player, pos); return; }
        if (ItemTextureUiFixture.active()) { ItemTextureUiFixture.prepare(player); return; }
        if (InfusionUiFixture.active()) { InfusionUiFixture.prepare(player, pos); return; }
        if (TooltipUiFixture.active()) { TooltipUiFixture.prepare(player); return; }
        if (MobSimulationUiFixture.active()) { MobSimulationUiFixture.prepare(player, pos); return; }
        if (fixture.equals("caps")) {
            for (BlockPos target : BlockPos.betweenClosed(pos.offset(-2, -1, -3), pos.offset(2, 2, 2))) {
                level.setBlockAndUpdate(target, target.getY() == pos.getY() - 1 ? Blocks.GRASS_BLOCK.defaultBlockState() : Blocks.AIR.defaultBlockState());
            }
            level.setBlockAndUpdate(pos, com.cosmocraft.trading_cells.feature.experience.adapters.output.ExperienceStorageRegistrationAdapter.BLOCK.get().defaultBlockState());
            level.setBlockAndUpdate(pos.north(), LogisticsRegistrationAdapter.pipeBlock(PipeKind.UNIVERSAL).get().defaultBlockState());
            var pipe = (LogisticsPipeBlockEntity) level.getBlockEntity(pos.north());
            pipe.setMode(Direction.SOUTH, PipeSideMode.EXTRACT);
            pipe.refreshConnectionsAround();
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            player.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
            scenePrepared = true;
            return;
        }
        if (worldScene()) {
            for (BlockPos target : BlockPos.betweenClosed(pos.offset(-2, -1, -2), pos.offset(28, 5, 7))) {
                level.setBlockAndUpdate(target, target.getY() == pos.getY() - 1
                        ? Blocks.GRASS_BLOCK.defaultBlockState() : Blocks.AIR.defaultBlockState());
            }
            // Replacing a previous fixture can drop its inventory into the new screenshot.
            level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                    net.minecraft.world.phys.AABB.encapsulatingFullBlocks(pos.offset(-3, -2, -3), pos.offset(30, 6, 9)))
                    .forEach(net.minecraft.world.entity.item.ItemEntity::discard);
            if (fixture.equals("terminals")) {
                level.setBlockAndUpdate(pos, LogisticsRegistrationAdapter.TERMINAL_BLOCK.get().defaultBlockState()
                        .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
                level.setBlockAndUpdate(pos.east(2), LogisticsRegistrationAdapter.CRAFTING_TERMINAL_BLOCK.get().defaultBlockState()
                        .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
                for (int x = 0; x <= 2; x++) {
                    level.setBlockAndUpdate(pos.north().east(x),
                            LogisticsRegistrationAdapter.pipeBlock(PipeKind.UNIVERSAL).get().defaultBlockState());
                }
                player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                player.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
                scenePrepared = true;
                return;
            }
            int index = 0;
            for (PipeKind kind : PipeKind.values()) {
                BlockPos start = pos.east(index++ * 6);
                var block = LogisticsRegistrationAdapter.pipeBlock(kind).get();
                for (int x = 0; x <= 4; x++) {
                    for (int z = 0; z <= 4; z++) {
                        if (x % 2 == 0 || z % 2 == 0) {
                            level.setBlockAndUpdate(start.offset(x, 0, z), block.defaultBlockState());
                        }
                    }
                }
                // A vertical elbow and a three-axis joint exercise the non-horizontal UVs.
                level.setBlockAndUpdate(start.offset(2, 1, 2), block.defaultBlockState());
                level.setBlockAndUpdate(start.offset(2, 2, 2), block.defaultBlockState());
                level.setBlockAndUpdate(start.offset(2, 2, 3), block.defaultBlockState());
                level.setBlockAndUpdate(start.offset(2, 2, 4), block.defaultBlockState());
            }
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            player.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
            scenePrepared = true;
            return;
        }
        level.setBlockAndUpdate(pos, (!fixture.equals("crafting")
                ? LogisticsRegistrationAdapter.pipeBlock(PipeKind.UNIVERSAL).get()
                : LogisticsRegistrationAdapter.CRAFTING_TERMINAL_BLOCK.get()).defaultBlockState());
        level.setBlockAndUpdate(pos.west(), LogisticsRegistrationAdapter.pipeBlock(PipeKind.UNIVERSAL).get().defaultBlockState());
        level.setBlockAndUpdate(pos.west(2), Blocks.BARREL.defaultBlockState());
        var barrel = (BarrelBlockEntity) level.getBlockEntity(pos.west(2));
        var items = java.util.List.of(Items.OAK_LOG, Items.IRON_INGOT, Items.COPPER_INGOT, Items.GOLD_INGOT,
                Items.DIAMOND, Items.REDSTONE, Items.BUCKET, Items.CHEST, Items.CRAFTING_TABLE,
                Items.AMETHYST_BLOCK, Items.QUARTZ, Items.WIND_CHARGE, Items.GLASS_PANE);
        for (int index = 0; index < items.size(); index++) { barrel.setItem(index, new ItemStack(items.get(index), 64)); }
        player.setItemInHand(InteractionHand.MAIN_HAND, LogisticsRegistrationAdapter.WRENCH_ITEM.get().getDefaultInstance());
        for (int index = 0; index < 5; index++) {
            player.getInventory().setItem(9 + index, LogisticsRegistrationAdapter.upgradeItem(PipeUpgradeTier.values()[index + 1]).get().getDefaultInstance());
        }
        if (fixture.equals("crafting")) {
            player.getInventory().setItem(9, new ItemStack(Items.DIAMOND, 7));
            player.getInventory().setItem(10, new ItemStack(Items.DIAMOND, 11));
            player.getInventory().setItem(11, new ItemStack(Items.EMERALD, 5));
            var named = new ItemStack(Items.DIAMOND, 3);
            named.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, Component.literal("Keep"));
            player.getInventory().setItem(12, named);
            player.getInventory().setItem(13, new ItemStack(Items.STICK, 3));
        }
        if (fixture.equals("rules")) {
            var marker = LogisticsRegistrationAdapter.TARGET_SELECTOR_ITEM.get().getDefaultInstance();
            BlockPos target = pos.west(2);
            PipeTargetSelectorItem.setTarget(marker, new PipeRuleTarget(level.dimension().identifier().toString(), target.getX(), target.getY(), target.getZ()));
            player.getInventory().setItem(15, marker);
        }
        if (fixture.equals("materials")) {
            int index = 0;
            for (PipeKind kind : PipeKind.values()) {
                player.getInventory().setItem(index + 1, LogisticsRegistrationAdapter.pipeBlock(kind).get().asItem().getDefaultInstance());
                player.getInventory().setItem(27 + index, LogisticsRegistrationAdapter.upgradeItem(PipeUpgradeTier.values()[index + 1]).get().getDefaultInstance());
                String material = java.util.List.of("copper", "iron", "gold", "diamond", "netherite").get(index);
                for (int family = 0; family < 2; family++) {
                    String id = (family == 0 ? "quarry_" : "piglin_barter_") + material + "_upgrade";
                    var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(
                            net.minecraft.resources.Identifier.fromNamespaceAndPath("trading_cells", id));
                    player.getInventory().setItem(9 + family * 9 + index, item.getDefaultInstance());
                }
                index++;
            }
            player.getInventory().setItem(14, LogisticsRegistrationAdapter.TERMINAL_BLOCK.get().asItem().getDefaultInstance());
            player.getInventory().setItem(15, LogisticsRegistrationAdapter.CRAFTING_TERMINAL_BLOCK.get().asItem().getDefaultInstance());
        }
        if (level.getBlockEntity(pos) instanceof LogisticsPipeBlockEntity pipe) {
            pipe.setMode(Direction.SOUTH, PipeSideMode.EXTRACT);
            pipe.upgrades(Direction.SOUTH).setItem(0, LogisticsRegistrationAdapter.upgradeItem(PipeUpgradeTier.ULTIMATE).get().getDefaultInstance());
            if (fixture.equals("interactions")) {
                pipe.upgrades(Direction.SOUTH).setItem(0, ItemStack.EMPTY);
                player.getInventory().setItem(9, new ItemStack(LogisticsRegistrationAdapter.upgradeItem(PipeUpgradeTier.INFINITE).get(), 64));
                player.getInventory().setItem(12, ItemStack.EMPTY);
                player.getInventory().setItem(13, ItemStack.EMPTY);
            }
        }
    }

    static boolean openPipe(ServerPlayer player, net.minecraft.world.level.block.entity.BlockEntity entity) {
        if (!(entity instanceof LogisticsPipeBlockEntity pipe)) { return false; }
        var face = Direction.SOUTH;
        var hand = InteractionHand.MAIN_HAND;
        player.setItemInHand(hand, LogisticsRegistrationAdapter.WRENCH_ITEM.get().getDefaultInstance());
        player.openMenu(new SimpleMenuProvider((id, inventory, owner) -> new PipeConfigurationMenu(id, inventory, pipe, face, hand),
                Component.translatable("gui.trading_cells.pipe.title")), buffer -> {
            buffer.writeBlockPos(pipe.getBlockPos());
            buffer.writeVarInt(face.ordinal());
            buffer.writeVarInt(hand.ordinal());
            buffer.writeVarInt(pipe.kind().ordinal());
            buffer.writeNbt(pipe.face(face).save());
            buffer.writeVarLong(pipe.revision());
        });
        return true;
    }
}
