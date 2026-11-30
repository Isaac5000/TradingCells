package com.cosmocraft.trading_cells.platform.neoforge.integration.rei;

import com.cosmocraft.trading_cells.feature.electronics.adapters.output.ElectronicsRegistrationAdapter;
import com.cosmocraft.trading_cells.feature.electronics.domain.model.IndustrialMachineKind;
import com.cosmocraft.trading_cells.platform.neoforge.client.screen.FittedTextRenderer;
import com.cosmocraft.trading_cells.platform.neoforge.client.screen.trader.VillagerTradeScreenCommon;
import java.util.ArrayList;
import java.util.List;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.gui.Renderer;
import me.shedaniel.rei.api.client.gui.widgets.Widget;
import me.shedaniel.rei.api.client.gui.widgets.Widgets;
import me.shedaniel.rei.api.client.registry.display.DisplayCategory;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.util.EntryStacks;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public record IndustrialReiCategory(IndustrialMachineKind kind) implements DisplayCategory<IndustrialReiDisplay> {
    @Override
    public CategoryIdentifier<IndustrialReiDisplay> getCategoryIdentifier() {
        return IndustrialReiDisplay.category(kind);
    }

    @Override
    public Component getTitle() {
        return Component.translatable("block.trading_cells." + kind.id());
    }

    @Override
    public Renderer getIcon() {
        return EntryStacks.of(ElectronicsRegistrationAdapter.block(kind).get());
    }

    @Override
    public List<Widget> setupDisplay(IndustrialReiDisplay display, Rectangle bounds) {
        List<Widget> widgets = new ArrayList<>();
        widgets.add(Widgets.createDrawableWidget((graphics, mouseX, mouseY, delta) -> {
            int x = bounds.x;
            int y = bounds.y;
            graphics.fill(x, y, bounds.getMaxX(), bounds.getMaxY(), 0xFF151B1D);
            graphics.fill(x + 1, y + 1, bounds.getMaxX() - 1, bounds.getMaxY() - 1, 0xFF2C3438);
            var font = Minecraft.getInstance().font;
            FittedTextRenderer.centered(graphics, font,
                    Component.translatable("rei.trading_cells.electronics.energy", display.totalFE(), display.fePerTick()),
                    x + 6, bounds.getMaxX() - 6, y + 7, 10, 0xFF6DDBEF, false);
            VillagerTradeScreenCommon.drawEssenceArrow(graphics, x + 105, y + 28, 0xFFB8C1C4);
            FittedTextRenderer.centered(graphics, font,
                    Component.translatable("rei.trading_cells.electronics.duration", display.durationTicks() / 20),
                    x + 6, bounds.getMaxX() - 6, y + 56, 10, 0xFFEAF2F4, false);
            if (display.experience() > 0) {
                FittedTextRenderer.centered(graphics, font,
                        Component.translatable("rei.trading_cells.arcane_experience", display.experience()),
                        x + 6, bounds.getMaxX() - 6, y + 69, 10, 0xFFB5ED92, false);
            }
        }));
        int count = display.getInputEntries().size();
        for (int index = 0; index < count; index++) {
            int x = 41 + (2 * index - count + 1) * 12;
            widgets.add(Widgets.createSlot(new Rectangle(bounds.x + x, bounds.y + 27, 18, 18))
                    .entries(display.getInputEntries().get(index)).markInput());
        }
        widgets.add(Widgets.createSlot(new Rectangle(bounds.x + 155, bounds.y + 27, 18, 18))
                .entries(display.getOutputEntries().getFirst()).markOutput());
        return widgets;
    }

    @Override
    public int getDisplayHeight() { return kind == IndustrialMachineKind.SYNTHESIZER ? 86 : 72; }
    @Override
    public int getDisplayWidth(IndustrialReiDisplay display) { return 200; }
    @Override
    public int getMaximumDisplaysPerPage() { return 2; }
}
