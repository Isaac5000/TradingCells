package com.cosmocraft.trading_cells.feature.logistics.adapters.input;

import com.cosmocraft.trading_cells.feature.logistics.domain.model.LogisticsResourceType;
import com.cosmocraft.trading_cells.feature.logistics.domain.model.NetworkWorkBudget;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;

/** Owns per-world route revisions, search leases and incremental scan scheduling. */
final class LogisticsRouteCache {
    private final Map<RouteKey, LogisticsRouteScan> routes = new HashMap<>();
    private long revision;
    private int scanCursor;

    long revision() {
        return revision;
    }

    void invalidate() {
        revision++;
        routes.clear();
    }

    LogisticsRouteScan getOrCreate(BlockPos origin, LogisticsResourceType type) {
        return routes.computeIfAbsent(key(origin, type), ignored -> new LogisticsRouteScan(revision, origin));
    }

    LogisticsRouteScan acquireSearch(BlockPos origin, LogisticsResourceType type) {
        var scan = getOrCreate(origin, type);
        scan.acquireSearch();
        return scan;
    }

    void releaseSearch(BlockPos origin, LogisticsResourceType type, LogisticsRouteScan scan) {
        if (scan.releaseSearch()) {
            routes.remove(key(origin, type), scan);
        }
    }

    void advancePending(ServerLevel level, NetworkWorkBudget budget,
                        BiConsumer<LogisticsRouteScan, LogisticsResourceType> onComplete) {
        // Preserve the shared visit budget and rotating selection of pending scans.
        List<Map.Entry<RouteKey, LogisticsRouteScan>> pending = routes.entrySet().stream()
                .filter(entry -> !entry.getValue().complete()).toList();
        int total = pending.size();
        for (int count = 0; total > 0 && budget.topologyRemaining() > 0 && count < total; count++) {
            var entry = pending.get(Math.floorMod(scanCursor++, total));
            int share = Math.max(1, budget.topologyRemaining() / Math.max(1, total - count));
            var scan = entry.getValue();
            var type = entry.getKey().type();
            int visits = scan.advance(level, type, share);
            if (scan.complete()) {
                onComplete.accept(scan, type);
            }
            budget.consumeTopology(visits);
        }
    }

    private static RouteKey key(BlockPos origin, LogisticsResourceType type) {
        return new RouteKey(origin.asLong(), Direction.DOWN, type, null);
    }

    // Preserve the existing route-key shape and hash ordering.
    private record RouteKey(long pipePos, Direction face, LogisticsResourceType type, Identifier adapterId) {
    }
}
