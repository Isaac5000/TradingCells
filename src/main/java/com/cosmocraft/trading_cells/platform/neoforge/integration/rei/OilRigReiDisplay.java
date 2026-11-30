package com.cosmocraft.trading_cells.platform.neoforge.integration.rei;

import com.cosmocraft.trading_cells.feature.energy.adapters.output.OilRegistration;
import com.cosmocraft.trading_cells.feature.energy.adapters.minecraft.OilRigBlueprint;
import com.cosmocraft.trading_cells.platform.neoforge.machine.MultiblockBlueprint;
import java.util.List;
import java.util.Optional;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.display.DisplaySerializer;
import me.shedaniel.rei.api.common.display.basic.BasicDisplay;
import me.shedaniel.rei.api.common.util.EntryIngredients;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/** Informational display: never registers a crafting recipe or a transfer handler. */
public final class OilRigReiDisplay extends BasicDisplay {
    public static final CategoryIdentifier<OilRigReiDisplay> CATEGORY =
            CategoryIdentifier.of("trading_cells", "multiblock");
    private final MultiblockBlueprint blueprint;

    public OilRigReiDisplay() {
        this(OilRigBlueprint.create());
    }

    private OilRigReiDisplay(MultiblockBlueprint blueprint) {
        super(blueprint.materials().stream().map(EntryIngredients::of).toList(),
                List.of(EntryIngredients.of(OilRegistration.DRILL_ITEM.get())),
                Optional.of(Identifier.fromNamespaceAndPath("trading_cells", "multiblock/oil_rig")));
        this.blueprint = blueprint;
    }

    public MultiblockBlueprint blueprint() { return blueprint; }
    @Override public CategoryIdentifier<OilRigReiDisplay> getCategoryIdentifier() { return CATEGORY; }
    @Override public @Nullable DisplaySerializer<? extends OilRigReiDisplay> getSerializer() { return null; }
}
