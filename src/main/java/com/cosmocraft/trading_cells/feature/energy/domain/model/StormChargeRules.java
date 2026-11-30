package com.cosmocraft.trading_cells.feature.energy.domain.model;

public final class StormChargeRules {
    // Four FE per powered operation: a 1,024 FE capacitor still provides
    // the original 256 operations, while coal now fills 6.25 capacitors.
    public static final int FE_PER_USE = 4;
    public static final int LEGACY_CAPACITY = 256;
    public static final int CAPACITY = LEGACY_CAPACITY * FE_PER_USE;
    public static final int SHARD_CHARGE = 16;
    public static final int TRANSFER_TICKS = 25;

    private StormChargeRules() { }

    public static int clamp(int charge, int capacity) { return Math.clamp(charge, 0, capacity); }
}
