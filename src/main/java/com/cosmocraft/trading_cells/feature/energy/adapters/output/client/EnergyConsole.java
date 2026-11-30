package com.cosmocraft.trading_cells.feature.energy.adapters.output.client;

import com.cosmocraft.trading_cells.platform.neoforge.client.screen.MachineScreenUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Shared drawing contract for the two FE consoles. Coordinates are GUI-local. */
final class EnergyConsole {
    static final int FRAME = 0xFF536177;
    static final int RECESS = 0xFF101924;
    static final int ENERGY = 0xFF2BD9E8;
    static final int COMBUSTION = 0xFFEF9F4D;

    private static final int BAR_X = 62;
    private static final int BAR_WIDTH = 92;

    private EnergyConsole() {
    }

    static void drawEnergy(GuiGraphicsExtractor graphics, int left, int top,
                           int stored, int capacity) {
        drawGauge(graphics, left, top + 36, 5, stored, capacity, ENERGY);
    }

    static void drawSecondary(GuiGraphicsExtractor graphics, int left, int top,
                              int value, int capacity, int color) {
        drawGauge(graphics, left, top + 75, 4, value, capacity, color);
    }

    private static void drawGauge(GuiGraphicsExtractor graphics, int left, int y, int height,
                                  int value, int capacity, int color) {
        int x = left + BAR_X;
        int filled = MachineScreenUtil.scaledProgress(value, capacity, BAR_WIDTH);
        graphics.fill(x - 1, y - 1, x + BAR_WIDTH + 1, y + height + 1, FRAME);
        graphics.fill(x, y, x + BAR_WIDTH, y + height, RECESS);
        graphics.fill(x, y, x + filled, y + height, color);
    }
}
