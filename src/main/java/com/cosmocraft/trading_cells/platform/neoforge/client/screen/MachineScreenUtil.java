package com.cosmocraft.trading_cells.platform.neoforge.client.screen;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class MachineScreenUtil {
    private MachineScreenUtil() {
    }

    public static String remainingTime(int progressTicks, int maxTicks) {
        int remainingTicks = Math.max(0, Math.max(0, maxTicks) - Math.max(0, progressTicks));
        return formatDuration(remainingTicks);
    }

    public static String formatDuration(int ticks) {
        int totalSeconds = durationSeconds(ticks);
        int minutes = totalSeconds / 60;
        int seconds = totalSeconds % 60;
        return minutes > 0 ? minutes + "m " + seconds + "s" : seconds + "s";
    }

    public static int durationSeconds(int ticks) {
        return Math.ceilDiv(Math.max(0, ticks), 20);
    }

    /** Floor-scaled progress in [0, extent], including invalid or extreme inputs. */
    public static int scaledProgress(int value, int capacity, int extent) {
        if (capacity <= 0 || extent <= 0) {
            return 0;
        }
        return (int) ((long) Math.clamp(value, 0, capacity) * extent / capacity);
    }

    public static void drawCenteredCountdown(
            GuiGraphicsExtractor graphics,
            Font font,
            int centerX,
            int y,
            int progressTicks,
            int maxTicks
    ) {
        String text = remainingTime(progressTicks, maxTicks);
        graphics.text(font, text, centerX - font.width(text) / 2, y + 2, 0xFFFFFFFF, true);
    }
}
