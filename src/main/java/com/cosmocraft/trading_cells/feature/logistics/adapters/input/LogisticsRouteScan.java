package com.cosmocraft.trading_cells.feature.logistics.adapters.input;

import com.cosmocraft.trading_cells.feature.logistics.domain.model.LogisticsResourceType;
import com.cosmocraft.trading_cells.feature.logistics.domain.model.PipeRoutingMode;
import com.cosmocraft.trading_cells.feature.logistics.domain.model.PipeSideMode;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jspecify.annotations.Nullable;

/** Incremental breadth-first traversal of loaded pipes, owned by the server thread. */
final class LogisticsRouteScan {
    private static final Comparator<Destination> DESTINATION_ORDER = Comparator
            .comparingInt(Destination::priority).reversed()
            .thenComparingInt(Destination::distance)
            .thenComparingLong(destination -> destination.targetPos().asLong())
            .thenComparingInt(destination -> destination.targetSide().ordinal());

    private final long revision;
    private final long origin;
    private final ArrayDeque<Node> pending = new ArrayDeque<>();
    private final Set<Long> visited = new HashSet<>();
    private final Set<Long> pendingPipeNeighbors = new HashSet<>();
    private final List<Destination> destinations = new ArrayList<>();
    private final List<Destination> destinationView = Collections.unmodifiableList(destinations);
    private boolean complete;
    private boolean transportRequested;
    private int searchUsers;
    private @Nullable List<Destination> farthest;

    List<Destination> ordered(PipeRoutingMode mode) {
        if (mode != PipeRoutingMode.FARTHEST) { return destinationView; }
        if (farthest == null) {
            var ordered = new ArrayList<>(destinations);
            ordered.sort(Comparator.comparingInt(Destination::priority).reversed()
                    .thenComparing(Comparator.comparingInt(Destination::distance).reversed())
                    .thenComparingLong(destination -> destination.targetPos().asLong())
                    .thenComparingInt(destination -> destination.targetSide().ordinal()));
            farthest = List.copyOf(ordered);
        }
        return farthest;
    }

    LogisticsRouteScan(long revision, BlockPos origin) {
        this.revision = revision;
        this.origin = origin.asLong();
        visited.add(origin.asLong());
        pending.add(new Node(origin.immutable(), 0));
    }

    long revision() {
        return revision;
    }

    long origin() {
        return origin;
    }

    boolean complete() {
        return complete;
    }

    boolean hasRestoredNeighbor(ServerLevel level) {
        return complete && pendingPipeNeighbors.stream()
                .anyMatch(position -> loadedPipe(level, BlockPos.of(position)) != null);
    }

    void markTransportRequested() {
        transportRequested = true;
    }

    void acquireSearch() {
        searchUsers++;
    }

    boolean releaseSearch() {
        return --searchUsers == 0 && !transportRequested;
    }

    /** Borrow the completed traversal without copying its nodes. */
    Iterator<Long> visitedNodes() {
        return Collections.unmodifiableSet(visited).iterator();
    }

    List<Destination> destinations() {
        return destinationView;
    }

    int advance(ServerLevel level, LogisticsResourceType type, int maximumVisits) {
        int visits = 0;
        while (!pending.isEmpty() && visits < maximumVisits) {
            Node node = pending.removeFirst();
            visits++;
            LogisticsPipeBlockEntity pipe = loadedPipe(level, node.pos());
            if (pipe == null || !pipe.kind().supports(type)) {
                continue;
            }
            for (Direction direction : Direction.values()) {
                BlockPos neighborPos = node.pos().relative(direction);
                // Avoid completing a permanently truncated route while adjacent
                // chunks or their block entities are still being restored.
                var neighborChunk = level.getChunkSource().getChunkNow(
                        neighborPos.getX() >> 4, neighborPos.getZ() >> 4);
                if (neighborChunk == null) {
                    pendingPipeNeighbors.add(neighborPos.asLong());
                    continue;
                }
                LogisticsPipeBlockEntity neighborPipe = loadedPipe(level, neighborPos);
                if (neighborPipe == null
                        && neighborChunk.getBlockState(neighborPos).getBlock() instanceof LogisticsPipeBlock) {
                    pendingPipeNeighbors.add(neighborPos.asLong());
                    continue;
                }
                if (neighborPipe != null) {
                    if (connected(pipe, neighborPipe, direction, type)
                            && visited.add(neighborPos.asLong())) {
                        pending.addLast(new Node(neighborPos.immutable(), node.distance() + 1));
                    }
                    continue;
                }
                BlockEntity neighborEntity = loadedBlockEntity(level, neighborPos);
                if (neighborEntity instanceof LogisticsBridgeNode bridge
                        && bridge.supportsLogisticsResource(type)
                        && !pipe.faceForNetwork(direction).pipeDisconnected()) {
                    for (BlockPos bridged : bridge.bridgePipePositions(level, type)) {
                        if (visited.add(bridged.asLong())) {
                            pending.addLast(new Node(bridged.immutable(), node.distance() + 1));
                        }
                    }
                    continue;
                }
                PipeFaceConfiguration configuration = pipe.faceForNetwork(direction);
                if (configuration.mode() != PipeSideMode.NONE
                        && configuration.effectiveProfile(type).enabled()) {
                    destinations.add(new Destination(
                            node.pos(),
                            direction,
                            neighborPos.immutable(),
                            direction.getOpposite(),
                            node.distance(),
                            configuration.priority(),
                            configuration
                    ));
                }
            }
        }
        if (pending.isEmpty()) {
            complete = true;
            destinations.sort(DESTINATION_ORDER);
        }
        return visits;
    }

    private static boolean connected(
            LogisticsPipeBlockEntity from,
            LogisticsPipeBlockEntity to,
            Direction direction,
            LogisticsResourceType type
    ) {
        return from.kind().supports(type)
                && to.kind().supports(type)
                && from.kind().connectsTo(to.kind())
                && !from.faceForNetwork(direction).pipeDisconnected()
                && !to.faceForNetwork(direction.getOpposite()).pipeDisconnected();
    }

    static @Nullable LogisticsPipeBlockEntity loadedPipe(ServerLevel level, BlockPos pos) {
        BlockEntity blockEntity = loadedBlockEntity(level, pos);
        return blockEntity instanceof LogisticsPipeBlockEntity pipe ? pipe : null;
    }

    private static @Nullable BlockEntity loadedBlockEntity(ServerLevel level, BlockPos pos) {
        var chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        return chunk == null ? null : chunk.getBlockEntity(pos);
    }

    private record Node(BlockPos pos, int distance) {
    }

    record Destination(
            BlockPos pipePos,
            Direction face,
            BlockPos targetPos,
            Direction targetSide,
            int distance,
            int priority,
            PipeFaceConfiguration configuration
    ) {
    }

}
