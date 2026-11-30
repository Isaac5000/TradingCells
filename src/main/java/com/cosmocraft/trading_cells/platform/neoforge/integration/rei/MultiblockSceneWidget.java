package com.cosmocraft.trading_cells.platform.neoforge.integration.rei;

import com.cosmocraft.trading_cells.platform.neoforge.client.screen.MultiblockScene;
import java.util.List;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.gui.widgets.WidgetWithBounds;
import me.shedaniel.rei.api.client.gui.compat.GuiGraphics;
import net.minecraft.client.gui.components.events.GuiEventListener;

final class MultiblockSceneWidget extends WidgetWithBounds {
    private final MultiblockScene scene;
    private final Rectangle bounds;

    MultiblockSceneWidget(MultiblockScene scene, Rectangle bounds) {
        this.scene = scene;
        this.bounds = bounds;
    }

    @Override public Rectangle getBounds() { return bounds; }
    @Override public List<? extends GuiEventListener> children() { return List.of(); }

    @Override public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        scene.draw(g, bounds.x, bounds.y, bounds.width, bounds.height);
    }
}
