package com.cosmocraft.trading_cells.platform.neoforge.integration.rei;

import com.cosmocraft.trading_cells.feature.energy.adapters.output.OilRegistration;
import com.cosmocraft.trading_cells.platform.neoforge.client.screen.MultiblockScene;
import java.util.ArrayList;
import java.util.List;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.gui.Renderer;
import me.shedaniel.rei.api.client.gui.widgets.Tooltip;
import me.shedaniel.rei.api.client.gui.widgets.Widget;
import me.shedaniel.rei.api.client.gui.widgets.Widgets;
import me.shedaniel.rei.api.client.registry.display.DisplayCategory;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.util.EntryStacks;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** One layer selector per displayed blueprint, with native REI entry tooltips. */
public final class OilRigReiCategory implements DisplayCategory<OilRigReiDisplay> {
    private static final int CELL = 20;


    @Override public CategoryIdentifier<OilRigReiDisplay> getCategoryIdentifier() { return OilRigReiDisplay.CATEGORY; }
    @Override public Component getTitle() { return Component.translatable("category.trading_cells.multiblock"); }
    @Override public Renderer getIcon() { return EntryStacks.of(OilRegistration.DRILL_ITEM.get()); }
    @Override public int getDisplayWidth(OilRigReiDisplay display) { return Math.min(300, Math.max(190, Minecraft.getInstance().getWindow().getGuiScaledWidth() - 110)); }
    @Override public int getDisplayHeight() { return Math.min(230, Math.max(154, Minecraft.getInstance().getWindow().getGuiScaledHeight() - 86)); }
    @Override public int getMaximumDisplaysPerPage() { return 1; }

    @Override public List<Widget> setupDisplay(OilRigReiDisplay display, Rectangle bounds) {
        var blueprint = display.blueprint();
        var widgets = new ArrayList<Widget>();
        var scene = new MultiblockScene(blueprint);
        int x = bounds.x + 6, y = bounds.y + 42, w = bounds.width - 12, h = bounds.height - 88;
        int center = bounds.x + bounds.width / 2;
        widgets.add(Widgets.createDrawableWidget((g, mx, my, delta) -> {
            g.fill(bounds.x, bounds.y, bounds.getMaxX(), bounds.getMaxY(), 0xFF20292E);
            g.outline(bounds.x, bounds.y, bounds.width, bounds.height, 0xFF71848C);
            var font = Minecraft.getInstance().font;
            g.centeredText(font, blueprint.title(), center, bounds.y + 5, 0xFFF1F4F5);
            g.centeredText(font, Component.translatable("gui.trading_cells.multiblock.layer",
                    scene.layer()+1, blueprint.height()), center, bounds.y+22, 0xFFCAE9EC);
            g.centeredText(font, Component.translatable("gui.trading_cells.multiblock.mouse"),
                    center,bounds.y+32,0xFF8BBFC8);
            g.centeredText(font, Component.translatable(scene.isolated()
                    ? "gui.trading_cells.multiblock.single" : "gui.trading_cells.multiblock.accumulated"),
                    center,bounds.y+bounds.height-42,0xFF8BBFC8);
            g.centeredText(font, Component.translatable("gui.trading_cells.multiblock.materials"),
                    center,bounds.y+bounds.height-29,0xFF8BBFC8);
        }));
        widgets.add(new MultiblockSceneWidget(scene, new Rectangle(x,y,w,h)));
        widgets.add(Widgets.createTooltip(point -> {
            var label = scene.hover(point.x,point.y,x,y,w,h);
            return label == null ? null : Tooltip.create(label);
        }));
        var previous = Widgets.createButton(new Rectangle(bounds.x+8,bounds.y+16,22,17),
                Component.literal("<"));
        var next = Widgets.createButton(new Rectangle(bounds.getMaxX()-30,bounds.y+16,22,17),
                Component.literal(">"));
        previous.setEnabled(false);
        next.setEnabled(blueprint.height() > 1);
        previous.onClick(button -> {
            scene.select(scene.layer()-1);
            previous.setEnabled(scene.layer() > 0);
            next.setEnabled(scene.layer()+1 < blueprint.height());
        });
        next.onClick(button -> {
            scene.select(scene.layer()+1);
            previous.setEnabled(scene.layer() > 0);
            next.setEnabled(scene.layer()+1 < blueprint.height());
        });
        widgets.add(previous);
        widgets.add(next);
        widgets.add(Widgets.createButton(new Rectangle(bounds.getMaxX()-36,bounds.y+bounds.height-44,28,14),
                Component.literal("1/+")).onClick(button -> scene.toggle()).tooltipLine(Component.translatable("gui.trading_cells.multiblock.toggle")));
        var materials = blueprint.materials();
        int start = bounds.x + (bounds.width - materials.size() * CELL) / 2;
        for (int i = 0; i < materials.size(); i++) {
            widgets.add(Widgets.createSlot(new Rectangle(start + i * CELL + 1, bounds.y + bounds.height - 20, 18, 18))
                    .entry(EntryStacks.of(materials.get(i))).markInput());
        }
        return widgets;
    }
}
