package com.cosmocraft.trading_cells.platform.neoforge.client.screen;

import java.util.List;
import com.cosmocraft.trading_cells.platform.neoforge.machine.MultiblockBlueprint;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Local construction guide; the world and the player's inventory are never changed. */
public final class MultiblockBlueprintScreen extends Screen {
    private int panelWidth;
    private int panelHeight;
    private int sceneHeight;
    private static final int CELL = 22;
    private final MultiblockBlueprint blueprint;
    private final List<ItemStack> materials;
    private final MultiblockScene scene;
    private int layer;
    private int left;
    private int top;
    private Button previous;
    private Button next;

    public MultiblockBlueprintScreen(MultiblockBlueprint blueprint) {
        super(blueprint.title());
        this.blueprint = blueprint;
        materials = blueprint.materials();
        scene = new MultiblockScene(blueprint);
    }

    @Override protected void init() {
        panelWidth = Math.min(360, width - 16);
        panelHeight = Math.min(300, height - 16);
        sceneHeight = panelHeight - 101;
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;
        previous = addRenderableWidget(Button.builder(Component.literal("<"), b -> select(layer - 1))
                .bounds(left + 10, top + 22, 22, 18).build());
        next = addRenderableWidget(Button.builder(Component.literal(">"), b -> select(layer + 1))
                .bounds(left + panelWidth - 32, top + 22, 22, 18).build());
        addRenderableWidget(Button.builder(Component.literal("1/+"), b -> scene.toggle())
                .bounds(left+panelWidth-38,top+52+sceneHeight,28,16).build());
        select(layer);
    }

    private void select(int index) {
        layer = Math.clamp(index, 0, blueprint.height() - 1);
        scene.select(layer);
        previous.active = layer > 0;
        next.active = layer + 1 < blueprint.height();
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
        g.fill(left, top, left + panelWidth, top + panelHeight, 0xFF20292E);
        g.outline(left, top, panelWidth, panelHeight, 0xFF71848C);
        g.centeredText(font, title, width / 2, top + 7, 0xFFF1F4F5);
        g.centeredText(font, Component.translatable("gui.trading_cells.multiblock.layer",
                layer + 1, blueprint.height()), width / 2, top + 27, 0xFFCAE9EC);
        g.centeredText(font, Component.translatable("gui.trading_cells.multiblock.mouse"),
                width / 2, top + 41, 0xFF8BBFC8);

        scene.draw(g,left+8,top+50,panelWidth-16,sceneHeight);
        var hovered = scene.hover(mouseX,mouseY,left+8,top+50,panelWidth-16,sceneHeight);
        if (hovered != null) { g.setTooltipForNextFrame(hovered,mouseX,mouseY); }
        g.centeredText(font, Component.translatable(scene.isolated()
                ? "gui.trading_cells.multiblock.single" : "gui.trading_cells.multiblock.accumulated"),
                width/2,top+56+sceneHeight,0xFF8BBFC8);
        g.centeredText(font, Component.translatable("gui.trading_cells.multiblock.materials"),
                width / 2, top + panelHeight - 30, 0xFF8BBFC8);
        int materialX = left + (panelWidth - materials.size() * CELL) / 2;
        for (int i = 0; i < materials.size(); i++) {
            var stack = materials.get(i);
            int x = materialX + i * CELL;
            int y = top + panelHeight - 18;
            g.item(stack, x + 3, y);
            g.itemDecorations(font, stack, x + 3, y);
            if (mouseX >= x && mouseX < x + CELL && mouseY >= y && mouseY < y + 20) {
                g.setTooltipForNextFrame(font, stack, mouseX, mouseY);
            }
        }
        super.extractRenderState(g, mouseX, mouseY, partial);
    }

    @Override public boolean isPauseScreen() { return false; }
}
