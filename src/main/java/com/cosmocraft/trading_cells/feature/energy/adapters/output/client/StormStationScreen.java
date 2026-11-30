package com.cosmocraft.trading_cells.feature.energy.adapters.output.client;

import com.cosmocraft.trading_cells.feature.energy.adapters.minecraft.StormStationMenu;
import com.cosmocraft.trading_cells.platform.neoforge.client.screen.FittedTextRenderer;
import com.cosmocraft.trading_cells.platform.neoforge.client.screen.MachineContainerScreen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/** FE charger with one active battery slot and visible energy/charge gauges. */
public final class StormStationScreen extends MachineContainerScreen<StormStationMenu> {
    private static final Identifier BACKGROUND =
            Identifier.fromNamespaceAndPath("trading_cells",
                    "textures/gui/container/storm_station/background.png");

    public StormStationScreen(StormStationMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 216, 180);
        inventoryLabelX = 28;
        inventoryLabelY = 84;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int x, int y, float partial) {
        super.extractBackground(graphics, x, y, partial);
        graphics.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, leftPos, topPos,
                0, 0, imageWidth, imageHeight, imageWidth, imageHeight);
        // The 36 player slots and the main capacitor slot are part of the
        // static PNG (no per-frame fills). Only occupied recovery slots need
        // a dynamic backing, in the same row as the active capacitor.
        for (int index = 0; index < 4; index++) {
            if (index == 1) { continue; }
            var slot = menu.slots.get(index);
            if (!slot.isActive()) { continue; }
            int sx = leftPos + slot.x, sy = topPos + slot.y;
            graphics.fill(sx - 1, sy - 1, sx + 17, sy + 17, EnergyConsole.FRAME);
            graphics.fill(sx, sy, sx + 16, sy + 16, EnergyConsole.RECESS);
        }
        EnergyConsole.drawEnergy(graphics, leftPos, topPos, menu.energyStored(), menu.energyCapacity());
        EnergyConsole.drawSecondary(graphics, leftPos, topPos,
                menu.charge(), menu.capacity(), EnergyConsole.ENERGY);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int x, int y) {
        FittedTextRenderer.left(graphics, font, title, 12, 204, 7, 11, 0xFFEAF2F4, true);
        FittedTextRenderer.centeredAtMost(graphics, font,
                Component.literal("FE: " + menu.energyStored() + " / " + menu.energyCapacity()),
                46, 170, 26, 9, 0xFF2BD9E8, false, 0.9F);
        FittedTextRenderer.centeredAtMost(graphics, font,
                menu.capacity() == 0
                        ? Component.translatable("gui.trading_cells.storm_station.empty")
                        : Component.translatable("gui.trading_cells.storm_station.battery",
                                menu.charge(), menu.capacity()),
                46, 170, 64, 9, 0xFF84DCE4, false, 0.85F);
        graphics.text(font, playerInventoryTitle,
                inventoryLabelX, inventoryLabelY, 0xFFB8C4D1, false);
    }
}
