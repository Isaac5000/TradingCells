package com.cosmocraft.trading_cells.feature.quarry.adapters.output.client;

import com.cosmocraft.trading_cells.feature.quarry.adapters.input.QuarryBlockEntity;
import com.cosmocraft.trading_cells.feature.quarry.adapters.input.QuarryMenu;
import com.cosmocraft.trading_cells.feature.quarry.adapters.input.VillagerQuarryMenuLayout;
import com.cosmocraft.trading_cells.feature.quarry.adapters.output.QuarryRegistrationAdapter;
import com.cosmocraft.trading_cells.platform.neoforge.client.screen.FittedTextRenderer;
import com.cosmocraft.trading_cells.platform.neoforge.client.screen.MachineScreenUtil;
import com.cosmocraft.trading_cells.platform.neoforge.client.screen.MachineSlotSprites;
import com.cosmocraft.trading_cells.platform.neoforge.client.screen.SlotRenderer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import com.cosmocraft.trading_cells.platform.neoforge.client.screen.MachineContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class VillagerQuarryScreen extends MachineContainerScreen<QuarryMenu> {
    public static final int RECIPE_VIEWER_X = 199;
    public static final int RECIPE_VIEWER_Y = 21;
    public static final int RECIPE_VIEWER_WIDTH = 69;
    public static final int RECIPE_VIEWER_HEIGHT = 13;
    private static final Identifier SURFACE = Identifier.fromNamespaceAndPath(
            "minecraft",
            "textures/block/stone.png"
    );
    private static final SlotRenderer.Palette SLOT_PALETTE = new SlotRenderer.Palette(
            0xFF2F2F2F,
            0xFF575757,
            0xFF343D41,
            0xFF869397
    );
    private static final int FRAME_DARK = 0xFF34383B;
    private static final int FRAME_LIGHT = 0xFFAEB5B9;
    private static final int[] INPUT_ROW_Y = {
            VillagerQuarryMenuLayout.inputRowY(0),
            VillagerQuarryMenuLayout.inputRowY(1),
            VillagerQuarryMenuLayout.inputRowY(2),
            VillagerQuarryMenuLayout.inputRowY(3),
            VillagerQuarryMenuLayout.inputRowY(4)
    };
    private static final int INPUT_ROW_X = VillagerQuarryMenuLayout.INPUT_ROW_X;
    private static final int INPUT_ROW_WIDTH = VillagerQuarryMenuLayout.INPUT_ROW_WIDTH;
    private static final int INPUT_ROW_HEIGHT = VillagerQuarryMenuLayout.INPUT_ROW_HEIGHT;
    private static final int OUTPUT_HEADER_X = 151;
    private static final int OUTPUT_HEADER_Y = 36;
    private static final int OUTPUT_HEADER_WIDTH = 162;
    private static final int OUTPUT_HEADER_HEIGHT = 11;
    private static final int OUTPUT_LABEL_HEIGHT = 13;
    private static final int INVENTORY_HEADER_X = 162;
    private static final int INVENTORY_HEADER_Y = 111;
    private static final int INVENTORY_HEADER_WIDTH = 162;
    private static final int INVENTORY_HEADER_HEIGHT = 11;
    private static final int INVENTORY_LABEL_HEIGHT = 13;
    private static final int DEEP_X = 10;
    private static final int DEEP_Y = 180;
    private static final int DEEP_WIDTH = 103;
    private static final int DEEP_HEIGHT = 18;
    private static final int CATALOG_BUTTON_X = 134;
    private static final int CATALOG_BUTTON_Y = 49;
    private static final int CATALOG_BUTTON_SIZE = 12;
    private static final int TEXT_DARK = 0xFFE0E5E6;
    private static final int PANEL_DARK = 0xFF566166;
    private static final int PANEL_LIGHT = 0xFF343D41;
    private static final int ACCENT = 0xFF708591;
    private static final int OFFSCREEN_MOUSE_COORDINATE = -10_000;

    private final QuarryCatalogPanel catalog = new QuarryCatalogPanel();
    private Button catalogButton;
    private boolean catalogClick;

    public VillagerQuarryScreen(QuarryMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, VillagerQuarryMenuLayout.WIDTH, VillagerQuarryMenuLayout.HEIGHT);
        titleLabelY = 8;
        inventoryLabelX = 164;
        inventoryLabelY = 112;
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(new com.cosmocraft.trading_cells.platform.neoforge.client.screen.MachineToggleButton(
                leftPos + 10, topPos + 7, 103, menu::enabled, button -> {
                    if (minecraft.gameMode != null) {
                        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, QuarryMenu.TOGGLE_ENABLED_BUTTON);
                    }
                }));
        catalogButton = addRenderableWidget(Button.builder(Component.literal("?"), button -> catalog.toggle(menu))
                .bounds(leftPos + CATALOG_BUTTON_X, topPos + CATALOG_BUTTON_Y,
                        CATALOG_BUTTON_SIZE, CATALOG_BUTTON_SIZE)
                .build());
        catalogButton.setTooltip(Tooltip.create(Component.translatable("button.trading_cells.quarry_catalog")));
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        catalog.tick(menu);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        drawBackground(graphics);
        drawCompactInputRows(graphics);
        drawInventorySlots(graphics);
        drawMachineSlots(graphics);
        drawProgress(graphics);
        drawDeepMining(graphics, mouseX, mouseY);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        drawLabels(graphics);
    }

    @Override
    public void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int contentMouseX = catalog.isOpen() ? OFFSCREEN_MOUSE_COORDINATE : mouseX;
        int contentMouseY = catalog.isOpen() ? OFFSCREEN_MOUSE_COORDINATE : mouseY;
        super.extractContents(graphics, contentMouseX, contentMouseY, partialTick);
        if (!catalog.isOpen() && inside(mouseX, mouseY,
                VillagerQuarryMenuLayout.BIOME_ESSENCE_SLOT_X,
                VillagerQuarryMenuLayout.BIOME_ESSENCE_SLOT_Y, 16, 16)) {
            graphics.setTooltipForNextFrame(font,
                    Component.translatable("tooltip.trading_cells.quarry_biome_slot"), mouseX, mouseY);
        }
        if (catalog.isOpen()) {
            graphics.nextStratum();
            catalog.draw(graphics, font, menu, leftPos, topPos, mouseX, mouseY, FRAME_DARK, FRAME_LIGHT);
        }
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        if (catalog.mouseScrolled(x, y, scrollY, leftPos, topPos, menu)) {
            return true;
        }
        return catalog.isOpen() || super.mouseScrolled(x, y, scrollX, scrollY);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        catalogClick = catalog.mouseClicked(event.x(), event.y(), event.button(), leftPos, topPos, menu);
        if (catalogClick) { return true; }
        boolean overCatalogButton = catalogButton != null && catalogButton.isMouseOver(event.x(), event.y());
        if (catalog.isOpen() && !overCatalogButton) {
            catalog.close();
            return true;
        }
        if (!catalog.isOpen() && inside(event.x(), event.y(), DEEP_X, DEEP_Y, DEEP_WIDTH, DEEP_HEIGHT)) {
            toggleDeepMining();
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    private void drawBackground(GuiGraphicsExtractor graphics) {
        com.cosmocraft.trading_cells.platform.neoforge.client.screen.MachineGuiSkin.QUARRY.draw(
                graphics, leftPos, topPos, imageWidth, imageHeight);
    }

    @Override public boolean mouseReleased(MouseButtonEvent event) {
        if (catalogClick) { catalogClick = false; return true; }
        return super.mouseReleased(event);
    }

    private void drawInventorySlots(GuiGraphicsExtractor graphics) {
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                drawSlot(graphics, VillagerQuarryMenuLayout.PLAYER_INVENTORY_X + column * 18,
                        VillagerQuarryMenuLayout.PLAYER_INVENTORY_Y + row * 18);
            }
        }
        for (int column = 0; column < 9; column++) {
            drawSlot(graphics, VillagerQuarryMenuLayout.PLAYER_INVENTORY_X + column * 18,
                    VillagerQuarryMenuLayout.PLAYER_HOTBAR_Y);
        }
        drawSlot(graphics, VillagerQuarryMenuLayout.EQUIPMENT_X, VillagerQuarryMenuLayout.EQUIPMENT_HEAD_Y);
        drawSlot(graphics, VillagerQuarryMenuLayout.EQUIPMENT_X, VillagerQuarryMenuLayout.EQUIPMENT_CHEST_Y);
        drawSlot(graphics, VillagerQuarryMenuLayout.EQUIPMENT_X, VillagerQuarryMenuLayout.EQUIPMENT_LEGS_Y);
        drawSlot(graphics, VillagerQuarryMenuLayout.EQUIPMENT_X, VillagerQuarryMenuLayout.EQUIPMENT_FEET_Y);
        drawSlot(graphics, VillagerQuarryMenuLayout.EQUIPMENT_X, VillagerQuarryMenuLayout.EQUIPMENT_OFFHAND_Y);
    }

    private void drawCompactInputRows(GuiGraphicsExtractor graphics) {
        int x = leftPos + INPUT_ROW_X;
        int y = topPos + INPUT_ROW_Y[0];
        graphics.fill(x - 1, y - 1, x + INPUT_ROW_WIDTH + 1,
                topPos + INPUT_ROW_Y[4] + INPUT_ROW_HEIGHT + 1, 0xFF343D41);
        for (int rowY : INPUT_ROW_Y) {
            int top = topPos + rowY;
            graphics.fill(x, top, x + INPUT_ROW_WIDTH, top + INPUT_ROW_HEIGHT, 0xFF566166);
            graphics.fill(x + 1, top + 1, x + INPUT_ROW_WIDTH - 1,
                    top + INPUT_ROW_HEIGHT - 1, 0xFF343D41);
        }
    }

    private void drawMachineSlots(GuiGraphicsExtractor graphics) {
        drawSlot(graphics, VillagerQuarryMenuLayout.SPEED_SLOT_X, VillagerQuarryMenuLayout.SPEED_SLOT_Y);
        com.cosmocraft.trading_cells.platform.neoforge.client.screen.MachineSlotGhosts.upgrade(
                graphics, menu.getSlot(QuarryBlockEntity.SPEED_SLOT), leftPos, topPos, false);
        drawSlot(graphics, VillagerQuarryMenuLayout.WORKER_SLOT_X, VillagerQuarryMenuLayout.WORKER_SLOT_Y);
        drawSlot(graphics, VillagerQuarryMenuLayout.PICKAXE_SLOT_X, VillagerQuarryMenuLayout.PICKAXE_SLOT_Y);
        drawSlot(graphics, VillagerQuarryMenuLayout.UPGRADE_SLOT_X, VillagerQuarryMenuLayout.UPGRADE_SLOT_Y);
        drawSlot(graphics, VillagerQuarryMenuLayout.BIOME_ESSENCE_SLOT_X, VillagerQuarryMenuLayout.BIOME_ESSENCE_SLOT_Y);
        if (!menu.getSlot(QuarryBlockEntity.BIOME_ESSENCE_SLOT).hasItem()) {
            drawGhostItem(graphics, new ItemStack(Items.AMETHYST_SHARD),
                    VillagerQuarryMenuLayout.BIOME_ESSENCE_SLOT_X,
                    VillagerQuarryMenuLayout.BIOME_ESSENCE_SLOT_Y);
        }
        if (!menu.getSlot(QuarryBlockEntity.WORKER_SLOT).hasItem()) {
            drawEmptySprite(graphics, VillagerQuarryMenuLayout.WORKER_SLOT_X,
                    VillagerQuarryMenuLayout.WORKER_SLOT_Y, MachineSlotSprites.VILLAGER_HEAD);
        }
        if (!menu.getSlot(QuarryBlockEntity.PICKAXE_SLOT).hasItem()) {
            drawGhostItem(graphics, new ItemStack(Items.IRON_PICKAXE),
                    VillagerQuarryMenuLayout.PICKAXE_SLOT_X, VillagerQuarryMenuLayout.PICKAXE_SLOT_Y);
        }
        if (!menu.getSlot(QuarryBlockEntity.UPGRADE_SLOT).hasItem()) {
            drawGhostItem(graphics, QuarryRegistrationAdapter.QUARRY_COPPER_UPGRADE_ITEM.get().getDefaultInstance(),
                    VillagerQuarryMenuLayout.UPGRADE_SLOT_X, VillagerQuarryMenuLayout.UPGRADE_SLOT_Y);
        }
        for (int index = 0; index < QuarryBlockEntity.OUTPUT_SLOT_COUNT; index++) {
            drawSlot(graphics, menu.outputSlotX(index), menu.outputSlotY(index));
        }
    }

    private void drawProgress(GuiGraphicsExtractor graphics) {
        int x = leftPos + RECIPE_VIEWER_X;
        int y = topPos + RECIPE_VIEWER_Y;
        drawProgressFrame(graphics, x, y);
        int fill = Math.min(RECIPE_VIEWER_WIDTH - 4,
                menu.cycleTicks() * (RECIPE_VIEWER_WIDTH - 4) / menu.maximumCycleTicks());
        if (fill > 0) {
            graphics.fill(x + 2, y + 2, x + 2 + fill, y + RECIPE_VIEWER_HEIGHT - 2, 0xFF8AA6B7);
        }
        if (menu.cycleTicks() > 0) {
            MachineScreenUtil.drawCenteredCountdown(graphics, font, x + RECIPE_VIEWER_WIDTH / 2, y + 1,
                    menu.cycleTicks(), menu.maximumCycleTicks());
        }
    }

    private void drawDeepMining(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        int x = leftPos + DEEP_X;
        int y = topPos + DEEP_Y;
        boolean available = menu.deepMiningAvailable();
        boolean hovered = inside(mouseX, mouseY, DEEP_X, DEEP_Y, DEEP_WIDTH, DEEP_HEIGHT);
        int fill = !available ? 0xFF686868 : hovered ? 0xFF78946A : 0xFF677F58;
        graphics.fill(x, y, x + DEEP_WIDTH, y + DEEP_HEIGHT, 0xFF383838);
        graphics.fill(x + 1, y + 1, x + DEEP_WIDTH - 1, y + DEEP_HEIGHT - 1, fill);
        int boxX = x + 4;
        int boxY = y + 3;
        graphics.fill(boxX, boxY, boxX + 11, boxY + 11, 0xFF272727);
        graphics.fill(boxX + 1, boxY + 1, boxX + 10, boxY + 10, available ? 0xFFB7B7B7 : 0xFF858585);
        if (menu.deepMining()) {
            drawCheckmark(graphics, boxX, boxY);
        }
        FittedTextRenderer.centered(graphics, font, Component.translatable("button.trading_cells.deep_mining"),
                x + 19, x + DEEP_WIDTH - 3, y, DEEP_HEIGHT, 0xFFFFFFFF, false);
        if (hovered) {
            graphics.setTooltipForNextFrame(
                    font,
                    Component.translatable(available
                            ? "button.trading_cells.deep_mining"
                            : "tooltip.trading_cells.deep_mining_requires_diamond"),
                    mouseX,
                    mouseY
            );
        }
    }

    private void drawLabels(GuiGraphicsExtractor graphics) {
        FittedTextRenderer.centered(graphics, font, title, 126, 340, 7, 12, TEXT_DARK, false);
        FittedTextRenderer.centered(graphics, font, playerInventoryTitle,
                INVENTORY_HEADER_X, INVENTORY_HEADER_X + INVENTORY_HEADER_WIDTH,
                INVENTORY_HEADER_Y, INVENTORY_LABEL_HEIGHT, TEXT_DARK, false);
        FittedTextRenderer.centered(graphics, font, Component.translatable("gui.trading_cells.outputs"),
                OUTPUT_HEADER_X, OUTPUT_HEADER_X + OUTPUT_HEADER_WIDTH,
                OUTPUT_HEADER_Y, OUTPUT_LABEL_HEIGHT, TEXT_DARK, false);
        drawInputLabel(graphics, "gui.trading_cells.input.pickaxe", INPUT_ROW_Y[0]);
        drawInputLabel(graphics, "gui.trading_cells.input.villager", INPUT_ROW_Y[1]);
        drawInputLabel(graphics, "gui.trading_cells.input.biome_essence", INPUT_ROW_Y[2]);
        drawInputLabel(graphics, "gui.trading_cells.input.upgrade", INPUT_ROW_Y[3]);
        drawInputLabel(graphics, "gui.trading_cells.interaction.speed", INPUT_ROW_Y[4]);
    }

    private void drawInputLabel(GuiGraphicsExtractor graphics, String key, int rowY) {
        FittedTextRenderer.centered(graphics, font, Component.translatable(key),
                39, 109, rowY, INPUT_ROW_HEIGHT, TEXT_DARK, false);
    }

    private void toggleDeepMining() {
        if (!menu.deepMiningAvailable() || minecraft == null || minecraft.gameMode == null) {
            return;
        }
        boolean enabled = !menu.deepMining();
        menu.setClientDeepMining(enabled);
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, QuarryMenu.TOGGLE_DEEP_MINING_BUTTON);
    }

    private void drawSlot(GuiGraphicsExtractor graphics, int x, int y) {
        SlotRenderer.drawAtItemPosition(graphics, leftPos, topPos, x, y, SLOT_PALETTE);
    }

    private void drawEmptySprite(GuiGraphicsExtractor graphics, int x, int y, Identifier sprite) {
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, leftPos + x, topPos + y, 16, 16);
    }

    private void drawGhostItem(GuiGraphicsExtractor graphics, ItemStack stack, int x, int y) {
        graphics.fakeItem(stack, leftPos + x, topPos + y);
        graphics.fill(leftPos + x, topPos + y, leftPos + x + 16, topPos + y + 16, 0x80606060);
    }

    private boolean inside(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= leftPos + x && mouseX < leftPos + x + width
                && mouseY >= topPos + y && mouseY < topPos + y + height;
    }

    private static void drawProgressFrame(GuiGraphicsExtractor graphics, int x, int y) {
        graphics.fill(x, y, x + RECIPE_VIEWER_WIDTH, y + RECIPE_VIEWER_HEIGHT, FRAME_DARK);
        graphics.fill(x + 1, y + 1, x + RECIPE_VIEWER_WIDTH - 1, y + RECIPE_VIEWER_HEIGHT - 1, FRAME_LIGHT);
        graphics.fill(x + 2, y + 2, x + RECIPE_VIEWER_WIDTH - 2, y + RECIPE_VIEWER_HEIGHT - 2, 0xFF555B5E);
    }

    private static void drawCheckmark(GuiGraphicsExtractor graphics, int x, int y) {
        int color = 0xFF2F7D32;
        graphics.fill(x + 2, y + 5, x + 4, y + 7, color);
        graphics.fill(x + 3, y + 6, x + 5, y + 8, color);
        graphics.fill(x + 4, y + 7, x + 6, y + 9, color);
        graphics.fill(x + 5, y + 6, x + 7, y + 8, color);
        graphics.fill(x + 6, y + 5, x + 8, y + 7, color);
        graphics.fill(x + 7, y + 4, x + 9, y + 6, color);
        graphics.fill(x + 8, y + 3, x + 10, y + 5, color);
    }
}