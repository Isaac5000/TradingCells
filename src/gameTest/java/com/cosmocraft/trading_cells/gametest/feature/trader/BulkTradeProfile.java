package com.cosmocraft.trading_cells.gametest.feature.trader;

import com.cosmocraft.trading_cells.platform.neoforge.bootstrap.TradingCells;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.function.LongSupplier;
import jdk.jfr.Recording;

/** Optional JFR capture of the real menu operation, excluded from unprofiled timings. */
final class BulkTradeProfile {
    private BulkTradeProfile() {
    }

    /** Repeats fully verified, freshly initialized fixtures only in an explicit benchmark run. */
    static void runRounds(String kind, LongSupplier operation) {
        if (!"1".equals(System.getenv("TRADING_CELLS_TRADE_WARMED"))) {
            operation.getAsLong();
            return;
        }
        if (System.getenv("TRADING_CELLS_TRADE_PROFILE") != null) {
            throw new IllegalStateException("Warmed timings and focused JFR must be separate runs");
        }
        final int warmup = 12;
        final int measured = 15;
        for (int round = 1; round <= warmup + measured; round++) {
            long elapsed = operation.getAsLong();
            TradingCells.LOGGER.info("TRADE_WARMED_PROBE kind={} phase={} round={} elapsed_ns={}",
                    kind, round <= warmup ? "warmup" : "measure",
                    round <= warmup ? round : round - warmup, elapsed);
        }
    }

    static long measure(Runnable trade) {
        String destination = System.getenv("TRADING_CELLS_TRADE_PROFILE");
        if (destination == null || destination.isBlank()) {
            return elapsedNanos(trade);
        }
        try (Recording recording = new Recording()) {
            recording.enable("jdk.ExecutionSample").withPeriod(Duration.ofMillis(1));
            recording.enable("jdk.ObjectAllocationSample").withStackTrace();
            recording.start();
            long elapsed = elapsedNanos(trade);
            recording.stop();
            recording.dump(Path.of(destination));
            return elapsed;
        } catch (IOException failure) {
            throw new UncheckedIOException("Could not write bulk trade profile", failure);
        }
    }

    private static long elapsedNanos(Runnable trade) {
        long started = System.nanoTime();
        trade.run();
        return System.nanoTime() - started;
    }
}
