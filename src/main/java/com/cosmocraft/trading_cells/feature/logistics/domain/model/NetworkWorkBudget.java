package com.cosmocraft.trading_cells.feature.logistics.domain.model;

/** Per-world tick budgets, shared by routing, terminals and extraction. Server-thread owned. */
public final class NetworkWorkBudget {
    private long tick = Long.MIN_VALUE;
    private int operations;
    private int topology;
    private int terminalEndpoints;
    private int faceOperations = Integer.MAX_VALUE;

    public boolean isCurrent(long now) {
        return tick == now;
    }

    /** Repeated calls in the same tick never replenish consumed work. */
    public void beginTick(long now, int operations, int topology, int terminalEndpoints) {
        if (isCurrent(now)) {
            return;
        }
        tick = now;
        this.operations = operations;
        this.topology = topology;
        this.terminalEndpoints = terminalEndpoints;
    }

    public boolean hasOperations() {
        return operations > 0 && faceOperations > 0;
    }

    public boolean hasWorldOperations() {
        return operations > 0;
    }

    public boolean takeOperation() {
        if (!hasOperations()) {
            return false;
        }
        operations--;
        faceOperations--;
        return true;
    }

    public void limitFace(int limit) {
        faceOperations = limit;
    }

    public void clearFaceLimit() {
        faceOperations = Integer.MAX_VALUE;
    }

    public int topologyRemaining() {
        return topology;
    }

    public void consumeTopology(int visits) {
        topology -= visits;
    }

    public boolean takeTerminalEndpoint() {
        if (terminalEndpoints <= 0) {
            return false;
        }
        terminalEndpoints--;
        return true;
    }
}
