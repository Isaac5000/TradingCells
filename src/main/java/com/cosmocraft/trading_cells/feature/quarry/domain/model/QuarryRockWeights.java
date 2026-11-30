package com.cosmocraft.trading_cells.feature.quarry.domain.model;

/** Keeps the 80:20 deep-rock split within the catalog's integer entry weights. */
public record QuarryRockWeights(int deepslate, int tuff) {
    public static QuarryRockWeights split(long total) {
        // Largest total whose 80-percent entry still fits the existing int weight.
        long safeTotal = Math.clamp(total, 0L, (Integer.MAX_VALUE * 5L + 4L) / 4L);
        int deepslate = (int) (safeTotal * 4L / 5L);
        return new QuarryRockWeights(deepslate, (int) (safeTotal - deepslate));
    }
}
