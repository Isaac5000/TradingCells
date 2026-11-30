package com.cosmocraft.trading_cells.platform.neoforge.diagnostics;

import com.cosmocraft.trading_cells.platform.neoforge.bootstrap.TradingCells;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/** Per-owner failure-only diagnostics; retains at most capacity distinct keys for the JVM lifetime. */
public final class BoundedFailureLog<K> {
    private final int capacity;
    private final Set<K> reported = new HashSet<>();

    public BoundedFailureLog(int capacity) {
        if (capacity < 1) {
            throw new IllegalArgumentException("Diagnostic capacity must be positive");
        }
        this.capacity = capacity;
    }

    /** Reports the first failure for a key. Returns false when deduplicated or at capacity. */
    public boolean report(K key, String message, Throwable failure) {
        Objects.requireNonNull(key);
        Objects.requireNonNull(message);
        Objects.requireNonNull(failure);
        synchronized (reported) {
            if (reported.size() >= capacity || !reported.add(key)) {
                return false;
            }
        }
        TradingCells.LOGGER.warn(message, failure);
        return true;
    }
}
