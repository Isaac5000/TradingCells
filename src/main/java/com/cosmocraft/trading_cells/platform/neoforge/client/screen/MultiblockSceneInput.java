package com.cosmocraft.trading_cells.platform.neoforge.client.screen;

import com.cosmocraft.trading_cells.platform.neoforge.bootstrap.TradingCells;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import org.jspecify.annotations.Nullable;

/** Captures only gestures started in the currently drawn blueprint viewport.
 * Bypasses container focus/drag dispatch, which is asymmetric between mouse buttons.
 */
@EventBusSubscriber(modid = TradingCells.MOD_ID, value = Dist.CLIENT)
public final class MultiblockSceneInput {
    private record View(Screen screen, MultiblockScene scene, int x, int y, int width, int height) {
        boolean contains(double mx, double my) {
            return mx >= x && mx < x + width && my >= y && my < y + height;
        }
    }

    private static @Nullable View visible;
    private static @Nullable View captured;
    private static int button = -1;

    private MultiblockSceneInput() {}

    static void show(MultiblockScene scene, int x, int y, int width, int height) {
        Screen screen = Minecraft.getInstance().gui.screen();
        if (screen == null) { return; }
        if (captured != null && (captured.screen() != screen || captured.scene() != scene)) {
            resetCapture();
        }
        visible = new View(screen, scene, x, y, width, height);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void beforeRender(ScreenEvent.Render.Pre event) {
        visible = null;
        if (captured != null && (captured.screen() != event.getScreen()
                || !Minecraft.getInstance().isWindowActive())) {
            resetCapture();
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
    public static void mouseButton(InputEvent.MouseButton.Pre event) {
        var mc = Minecraft.getInstance();
        if (event.getAction() == InputConstants.RELEASE) {
            if (captured != null && button == event.getButton()) {
                resetCapture();
                event.setCanceled(true);
            }
            return;
        }
        if (event.getAction() != InputConstants.PRESS) { return; }
        resetCapture();
        View view = visible;
        if (view == null || view.screen() != mc.gui.screen() || mc.gui.overlay() != null
                || !mc.isWindowActive()) { return; }
        var window = mc.getWindow();
        double x = mc.mouseHandler.xpos() * window.getGuiScaledWidth() / window.getScreenWidth();
        double y = mc.mouseHandler.ypos() * window.getGuiScaledHeight() / window.getScreenHeight();
        if (view.scene().beginDrag(event.getButton(), view.contains(x, y))) {
            captured = view;
            button = event.getButton();
            event.setCanceled(true);
        }
    }
    @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
    public static void drag(ScreenEvent.MouseDragged.Pre event) {
        View view = captured;
        if (view == null) { return; }
        if (view.screen() != event.getScreen() || visible == null || visible.scene() != view.scene()
                || button != event.getMouseButton()) {
            resetCapture();
            return;
        }
        if (view.scene().drag(button, event.getDragX(), event.getDragY(), visible.width(), visible.height())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void closing(ScreenEvent.Closing event) {
        if (visible != null && visible.screen() == event.getScreen()) { visible = null; }
        if (captured != null && captured.screen() == event.getScreen()) { resetCapture(); }
    }

    private static void resetCapture() {
        if (captured != null) { captured.scene().endDrag(button); }
        captured = null;
        button = -1;
    }
}
