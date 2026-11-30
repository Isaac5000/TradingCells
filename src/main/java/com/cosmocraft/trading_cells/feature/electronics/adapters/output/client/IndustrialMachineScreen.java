package com.cosmocraft.trading_cells.feature.electronics.adapters.output.client;

import com.cosmocraft.trading_cells.feature.electronics.adapters.minecraft.IndustrialMachineBlockEntity;
import com.cosmocraft.trading_cells.feature.electronics.adapters.minecraft.IndustrialMachineMenu;
import com.cosmocraft.trading_cells.platform.neoforge.client.screen.FittedTextRenderer;
import com.cosmocraft.trading_cells.platform.neoforge.client.screen.MachineContainerScreen;
import com.cosmocraft.trading_cells.platform.neoforge.client.screen.MachineScreenUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/** Shared compact graphite console; fixed art is drawn with a single blit. */
public final class IndustrialMachineScreen extends MachineContainerScreen<IndustrialMachineMenu> {
    public static final int RECIPE_VIEWER_X = 105;
    public static final int RECIPE_VIEWER_Y = 44;
    public static final int RECIPE_VIEWER_WIDTH = 37;
    public static final int RECIPE_VIEWER_HEIGHT = 15;
    private static final Identifier BACKGROUND = Identifier.fromNamespaceAndPath(
            "trading_cells", "textures/gui/container/electronics/background.png");

    private static final Identifier COMPACT_BACKGROUND = Identifier.fromNamespaceAndPath(
            "trading_cells", "textures/gui/container/electronics/background_compact.png");

    public IndustrialMachineScreen(IndustrialMachineMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 216, 190);
        inventoryLabelX = 28;
        inventoryLabelY = 94;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int x, int y, float partial) {
        super.extractBackground(graphics, x, y, partial);
        graphics.blit(RenderPipelines.GUI_TEXTURED, menu.inputSlotCount() == 1 ? COMPACT_BACKGROUND : BACKGROUND,
                leftPos, topPos,
                0, 0, imageWidth, imageHeight, imageWidth, imageHeight);
        int fe = MachineScreenUtil.scaledProgress(menu.energy(), IndustrialMachineBlockEntity.FE_CAPACITY, 158);
        int progress = MachineScreenUtil.scaledProgress(menu.progress(), menu.duration(), 25);
        graphics.fill(leftPos + 29, topPos + 34, leftPos + 29 + fe, topPos + 37, 0xFF2BD9E8);
        int accent = switch (menu.kind()) {
            case PRESS -> 0xFFE3A36B;
            case REFINERY -> 0xFF48D9E4;
            case LITHOGRAPHY -> 0xFFBBA0F5;
            case ASSEMBLER -> 0xFF78DBAA;
            case SYNTHESIZER -> 0xFFC3A8FF;
        };
        graphics.fill(leftPos + 106, topPos + 50, leftPos + 106 + progress, topPos + 54, accent);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int x, int y) {
        FittedTextRenderer.left(graphics, font, title, 12, 204, 7, 11, 0xFFEAF2F4, true);
        FittedTextRenderer.centeredAtMost(graphics, font,
                Component.literal("FE: " + menu.energy() + " / " + IndustrialMachineBlockEntity.FE_CAPACITY),
                28, 188, 23, 9, 0xFF2BD9E8, false, 0.9F);
        FittedTextRenderer.centeredAtMost(graphics, font,
                Component.translatable("gui.trading_cells.electronics.progress",
                        MachineScreenUtil.scaledProgress(menu.progress(), menu.duration(), 100)),
                28, 188, 68, 9, 0xFFEAF2F4, false, 0.9F);
        if (menu.usesExperience()) {
            FittedTextRenderer.centeredAtMost(graphics, font,
                    Component.literal("XP: " + menu.experience() + " / " + IndustrialMachineBlockEntity.XP_CAPACITY),
                    28, 188, 81, 9, 0xFF84DCE4, false, 0.9F);
        }
        graphics.text(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0xFFB8C4D1, false);
    }
}
