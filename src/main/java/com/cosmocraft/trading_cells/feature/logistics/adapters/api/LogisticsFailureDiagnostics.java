package com.cosmocraft.trading_cells.feature.logistics.adapters.api;

import com.cosmocraft.trading_cells.platform.neoforge.diagnostics.BoundedFailureLog;

/** Bounded, failure-only diagnostics for unreliable external transport implementations. */
public final class LogisticsFailureDiagnostics {
    private static final int MAX_REPORTED_FAILURES = 128;
    private static final BoundedFailureLog<FailureKey> REPORTED = new BoundedFailureLog<>(MAX_REPORTED_FAILURES);

    public enum Operation {
        FIND, LISTING, CONTENTS, SLOT_COUNT, SLOT_READ, ENERGY_READ, SIMULATE, COMMIT, TRANSFER,
        RECIPE_DISPLAY, CRAFT_TRANSACTION, CLIPBOARD_REGISTRY
    }

    private LogisticsFailureDiagnostics() {
    }

    /** At most one warning per adapter class and operation, and 128 distinct warnings per JVM. */
    public static void report(LogisticsResourceAdapter<?, ?> adapter, Operation operation, RuntimeException failure) {
        report(adapter.getClass(), operation, failure);
    }

    public static void report(Class<?> implementationClass, Operation operation, RuntimeException failure) {
        String implementation = implementationClass.getName();
        REPORTED.report(new FailureKey(implementation, operation),
                "Logistics implementation " + implementation + " failed during " + operation
                        + "; operation rejected or partial result retained.", failure);
    }

    private record FailureKey(String implementation, Operation operation) {
    }
}
