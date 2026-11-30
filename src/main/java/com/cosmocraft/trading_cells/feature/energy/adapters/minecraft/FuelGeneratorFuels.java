package com.cosmocraft.trading_cells.feature.energy.adapters.minecraft;

import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Deterministic solid-fuel burn values. Deliberately excludes lava buckets
 * (container remainders) and other non-solid fuels to avoid item loss.
 * Additional fuels can be registered later without changing the FE machine.
 */
public final class FuelGeneratorFuels {
    private FuelGeneratorFuels() { }

    public static int burnTicks(ItemStack fuel) {
        if (fuel.isEmpty()) { return 0; }
        if (fuel.is(Items.COAL_BLOCK)) { return 16_000; }
        if (fuel.is(Items.COAL) || fuel.is(Items.CHARCOAL)) { return 1_600; }
        if (fuel.is(Items.BLAZE_ROD)) { return 2_400; }
        // Minecraft 26.3 normal furnace context values: 4001 for kelp,
        // 50 for bamboo (stick is 100). Preserve vanilla fuel ordering.
        if (fuel.is(Items.DRIED_KELP_BLOCK)) { return 4_001; }
        if (fuel.is(ItemTags.LOGS) || fuel.is(ItemTags.PLANKS)) { return 300; }
        if (fuel.is(Items.BAMBOO)) { return 50; }
        if (fuel.is(Items.STICK)) { return 100; }
        return 0;
    }
}
