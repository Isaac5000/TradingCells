package com.cosmocraft.trading_cells.performance;

import com.cosmocraft.trading_cells.feature.energy.adapters.minecraft.OilRigBlueprint;
import com.cosmocraft.trading_cells.platform.neoforge.client.screen.MultiblockScene;
import com.cosmocraft.trading_cells.platform.neoforge.client.screen.MultiblockBlueprintScreen;
import me.shedaniel.rei.api.client.registry.entry.EntryRegistry;
import me.shedaniel.rei.api.client.view.ViewSearchBuilder;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Screenshot;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.neoforged.neoforge.client.ClientHooks;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.bus.api.EventPriority;
import java.util.function.Consumer;
import me.shedaniel.rei.api.client.gui.widgets.WidgetWithBounds;
import me.shedaniel.rei.api.client.gui.widgets.Button;
import me.shedaniel.rei.api.client.gui.widgets.Widgets;
import com.cosmocraft.trading_cells.feature.energy.adapters.output.OilRegistration;

final class OilRigUiFixture {
    private static boolean opened;
    private static long firstAttempt;
    private static long nextAttempt;
    private static int stage;
    private static long nextAction;
    private static boolean ready;
    private OilRigUiFixture() {}
    static boolean active() { return System.getProperty("trading_cells.performance.client.uiFixture", "").equals("oil-rig-3d"); }
    static boolean ready() { return ready; }
    static void inspect(Minecraft mc) {
        if (ready || mc.level == null || mc.player == null) { return; }
        if (!opened) {
            if (mc.gui.screen() != null || EntryRegistry.getInstance().isReloading() || EntryRegistry.getInstance().size() == 0) { return; }
            long now = System.nanoTime();
            if (now < nextAttempt) { return; }
            if (firstAttempt == 0) { firstAttempt = now; }
            nextAttempt = now + 500_000_000L;
            var scene = new MultiblockScene(OilRigBlueprint.create());
            if (scene.state(0,0,180,100,null).visible().size() != 7) {
                throw new IllegalStateException("Invalid first layer");
            }
            scene.select(3);
            if (scene.state(0,0,180,100,null).visible().size() != 26) { throw new IllegalStateException("Invalid complete rig"); }
            scene.toggle();
            scene.rotate(90);
            if (scene.state(0,0,180,100,null).visible().size() != 9
                    || scene.state(0,0,180,100,null).yaw() != 235) { throw new IllegalStateException("Invalid isolated rotated layer"); }
            scene.orbit(12, -7);
            if (scene.state(0,0,180,100,null).yaw() != 247
                    || scene.state(0,0,180,100,null).pitch() != 39) {
                throw new IllegalStateException("Two-axis orbit failed");
            }
            var hover = scene.hover(90,50,0,0,180,100);
            if (!OilRegistration.MOTOR.get().getName().equals(hover)) {
                throw new IllegalStateException("Isolated motor hover mismatch: " + hover);
            }
            if (scene.beginDrag(0,true) || scene.beginDrag(InputConstants.MOUSE_BUTTON_MIDDLE,true)) {
                throw new IllegalStateException("Unsupported mouse button captured");
            }
            var before = scene.state(0,0,180,100,null);
            if (!scene.beginDrag(InputConstants.MOUSE_BUTTON_RIGHT,true) || !scene.drag(InputConstants.MOUSE_BUTTON_RIGHT,18,-9,180,100) || !scene.endDrag(InputConstants.MOUSE_BUTTON_RIGHT)) {
                throw new IllegalStateException("Pan gesture rejected");
            }
            var after = scene.state(0,0,180,100,null);
            if (after.panX() != 18 || after.panY() != -9 || after.yaw() != before.yaw()
                    || after.pitch() != before.pitch() || !OilRegistration.MOTOR.get().getName().equals(
                            scene.hover(108,41,0,0,180,100))) {
                throw new IllegalStateException("Pan or picking mismatch");
            }
            if (!scene.beginDrag(InputConstants.MOUSE_BUTTON_LEFT,true) || !scene.drag(InputConstants.MOUSE_BUTTON_LEFT,10,-4,180,100) || !scene.endDrag(InputConstants.MOUSE_BUTTON_LEFT)
                    || scene.state(0,0,180,100,null).yaw() != before.yaw()+15
                    || scene.state(0,0,180,100,null).pitch() != before.pitch()+6) {
                throw new IllegalStateException("Left gesture did not orbit");
            }
            var category = CategoryIdentifier.of("trading_cells","multiblock");
            if (!ViewSearchBuilder.builder().addCategory(category).filterCategory(category).open()) {
                if (now-firstAttempt > 30_000_000_000L) { throw new IllegalStateException("Cannot open multiblock REI category"); }
                return;
            }
            opened = true;
            nextAction = now + 800_000_000L;
        } else {
            if (stage >= 7) {
                inspectStandalone(mc);
                return;
            }
            if (mc.gui.screen() == null || !mc.gui.screen().getClass().getName().contains("DisplayViewingScreen")
                    || System.nanoTime() < nextAction) { return; }
            Screenshot.grab(mc.gameDirectory, "oil-rig-stage-" + stage + ".png",
                    mc.gameRenderer.mainRenderTarget(), 1, message -> {});
            if (stage == 3 || stage == 4) {
                for (WidgetWithBounds widget : Widgets.<WidgetWithBounds>walk(mc.gui.screen().children(),
                        w -> w.getClass().getSimpleName().equals("MultiblockSceneWidget"))) {
                    var b = widget.getBounds();
                    double x = b.x + b.width / 2.0, y = b.y + b.height / 2.0;
                    int mouseButton = stage == 3 ? InputConstants.MOUSE_BUTTON_LEFT : InputConstants.MOUSE_BUTTON_RIGHT;
                    var screen = mc.gui.screen();
                    var outside = new MouseButtonEvent(0,0,new MouseButtonInfo(mouseButton,0));
                    if (ClientHooks.onScreenMouseClickedPre(screen,outside,false)) {
                        throw new IllegalStateException("Outside click captured");
                    }
                    nativeDrag(mc,x,y,20,-8,mouseButton);
                    stage++;
                    nextAction = System.nanoTime() + 800_000_000L;
                    return;
                }
                throw new IllegalStateException("Missing multiblock drag widget");
            }
            String label = stage < 3 ? ">" : stage == 5 ? "1/+" : null;
            if (label == null) {
                mc.gui.setScreen(new MultiblockBlueprintScreen(OilRigBlueprint.create()));
                stage = 7;
                nextAction = System.nanoTime() + 800_000_000L;
                return;
            }
            for (Button button : Widgets.<Button>walk(mc.gui.screen().children(), w -> w instanceof Button)) {
                if (button.getText().getString().equals(label)) {
                    if (!button.isEnabled()) { throw new IllegalStateException("Disabled expected button " + label); }
                    button.onClick();
                    stage++;
                    nextAction = System.nanoTime() + 800_000_000L;
                    return;
                }
            }
            throw new IllegalStateException("Missing REI button " + label);
        }
    }
    private static void inspectStandalone(Minecraft mc) {
        if (!(mc.gui.screen() instanceof MultiblockBlueprintScreen screen)
                || System.nanoTime() < nextAction) { return; }
        Screenshot.grab(mc.gameDirectory, "oil-rig-standalone-" + stage + ".png",
                mc.gameRenderer.mainRenderTarget(), 1, message -> {});
        if (stage == 7 || stage == 8) {
            int button = stage == 7 ? InputConstants.MOUSE_BUTTON_LEFT : InputConstants.MOUSE_BUTTON_RIGHT;
            double x = screen.width / 2.0, y = screen.height / 2.0;
            nativeDrag(mc,x,y,24,12,button);
            stage++;
            nextAction = System.nanoTime() + 800_000_000L;
            return;
        }
        ready = true;
    }

    private static void nativeDrag(Minecraft mc,double x,double y,double dx,double dy,int button) {
        var window = mc.getWindow();
        var mouse = mc.mouseHandler;
        double sx = window.getScreenWidth() / (double) window.getGuiScaledWidth();
        double sy = window.getScreenHeight() / (double) window.getGuiScaledHeight();
        var info = new MouseButtonInfo(button,0);
        mouse.onMove(window.handle(), x*sx, y*sy, 0,0);
        mouse.handleAccumulatedMovement();
        var screen = mc.gui.screen();
        boolean[] captured = new boolean[3];
        Consumer<InputEvent.MouseButton.Pre> press = e -> captured[0] |= e.getAction() == InputConstants.PRESS
                && e.getButton() == button && e.isCanceled();
        Consumer<ScreenEvent.MouseDragged.Pre> drag = e -> captured[1] |= e.getScreen() == screen
                && e.getMouseButton() == button && e.isCanceled()
                && Math.abs(e.getDragX()-dx) < .01 && Math.abs(e.getDragY()-dy) < .01;
        Consumer<InputEvent.MouseButton.Pre> release = e -> captured[2] |= e.getAction() == InputConstants.RELEASE
                && e.getButton() == button && e.isCanceled();
        var bus = NeoForge.EVENT_BUS;
        bus.addListener(EventPriority.LOWEST,true,InputEvent.MouseButton.Pre.class,press);
        bus.addListener(EventPriority.LOWEST,true,ScreenEvent.MouseDragged.Pre.class,drag);
        bus.addListener(EventPriority.LOWEST,true,InputEvent.MouseButton.Pre.class,release);
        try {
            mouse.onButton(window.handle(),info,InputConstants.PRESS);
            mouse.onMove(window.handle(), (x+dx)*sx,(y+dy)*sy,dx*sx,dy*sy);
            mouse.handleAccumulatedMovement();
            mouse.onButton(window.handle(),info,InputConstants.RELEASE);
        } finally {
            bus.unregister(press);
            bus.unregister(drag);
            bus.unregister(release);
        }
        if (!captured[0] || !captured[1] || !captured[2]) {
            throw new IllegalStateException("Native capture incomplete for button " + button
                    + ": " + java.util.Arrays.toString(captured));
        }
        System.out.println("Oil rig: native MouseHandler drag exercised, button " + button);
    }

}
