package com.cosmocraft.trading_cells.platform.neoforge.integration.rei;

import com.cosmocraft.trading_cells.feature.electronics.adapters.minecraft.IndustrialRecipes;
import com.cosmocraft.trading_cells.feature.electronics.domain.model.IndustrialMachineKind;
import java.util.List;
import java.util.Optional;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.display.DisplaySerializer;
import me.shedaniel.rei.api.common.display.basic.BasicDisplay;
import me.shedaniel.rei.api.common.util.EntryIngredients;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Client-only projection of the authoritative industrial recipe catalogue. */
public final class IndustrialReiDisplay extends BasicDisplay {
    private final IndustrialMachineKind kind;
    private final int experience;

    public IndustrialReiDisplay(IndustrialMachineKind kind, IndustrialRecipes.Recipe recipe) {
        super(recipe.parts().stream()
                        .map(part -> EntryIngredients.of(new ItemStack(part.item(), part.count()))).toList(),
                List.of(EntryIngredients.of(new ItemStack(recipe.output(), recipe.count()))),
                Optional.of(Identifier.fromNamespaceAndPath("trading_cells",
                        "electronics/" + kind.id() + "/" + recipe.id())));
        this.kind = kind;
        this.experience = recipe.experience();
    }

    public static CategoryIdentifier<IndustrialReiDisplay> category(IndustrialMachineKind kind) {
        return CategoryIdentifier.of("trading_cells", kind.id());
    }

    @Override
    public CategoryIdentifier<IndustrialReiDisplay> getCategoryIdentifier() {
        return category(kind);
    }

    public int experience() { return experience; }
    public int durationTicks() { return kind.durationTicks(); }
    public int fePerTick() { return kind.fePerTick(); }
    public int totalFE() { return durationTicks() * fePerTick(); }

    @Override
    public @Nullable DisplaySerializer<? extends IndustrialReiDisplay> getSerializer() { return null; }
}
