package com.cosmocraft.trading_cells.feature.logistics.domain.model;

/** Non-negative quantities used when aggregating resources across inventories. */
public final class NetworkAmounts {
    private NetworkAmounts() {
    }

    public static long saturatedAdd(long left, long right) {
        long first = Math.max(0, left);
        long second = Math.max(0, right);
        return Long.MAX_VALUE - first < second ? Long.MAX_VALUE : first + second;
    }
}
