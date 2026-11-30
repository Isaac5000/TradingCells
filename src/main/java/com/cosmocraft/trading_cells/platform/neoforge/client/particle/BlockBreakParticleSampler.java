package com.cosmocraft.trading_cells.platform.neoforge.client.particle;

/** Samples the vanilla candidate grid without constructing excess particles. */
final class BlockBreakParticleSampler {
    static final int MAX_PARTICLES = 64;

    private long total;
    private long visited;
    private int emitted;

    private BlockBreakParticleSampler() {}

    /** Leaves vanilla-sized bursts unchanged; larger bursts use evenly spaced candidate ranks. */
    static boolean sample(BoxSource shape, ParticleSink sink) {
        var sampler = new BlockBreakParticleSampler();
        shape.forAllBoxes((x1, y1, z1, x2, y2, z2) ->
                sampler.total += count(x2 - x1) * count(y2 - y1) * count(z2 - z1));
        if (sampler.total <= MAX_PARTICLES) {
            return false;
        }
        shape.forAllBoxes((x1, y1, z1, x2, y2, z2) ->
                sampler.emitBox(x1, y1, z1, x2, y2, z2, sink));
        return true;
    }

    private static int count(double size) {
        return Math.max(2, (int) Math.ceil(Math.min(1.0, size) / 0.25));
    }

    private void emitBox(double x1, double y1, double z1, double x2, double y2, double z2,
            ParticleSink sink) {
        int nx = count(x2 - x1);
        int ny = count(y2 - y1);
        int nz = count(z2 - z1);
        long end = visited + nx * ny * nz;
        while (emitted < MAX_PARTICLES) {
            long rank = (2L * emitted + 1) * total / (2 * MAX_PARTICLES);
            if (rank >= end) {
                break;
            }
            int local = (int) (rank - visited);
            double rx = (local / (ny * nz) + 0.5) / nx;
            double ry = (local / nz % ny + 0.5) / ny;
            double rz = (local % nz + 0.5) / nz;
            sink.add(x1 + rx * Math.min(1.0, x2 - x1),
                    y1 + ry * Math.min(1.0, y2 - y1),
                    z1 + rz * Math.min(1.0, z2 - z1),
                    rx - 0.5, ry - 0.5, rz - 0.5);
            emitted++;
        }
        visited = end;
    }

    @FunctionalInterface
    interface BoxSource {
        void forAllBoxes(BoxConsumer consumer);
    }

    @FunctionalInterface
    interface BoxConsumer {
        void accept(double x1, double y1, double z1, double x2, double y2, double z2);
    }

    @FunctionalInterface
    interface ParticleSink {
        void add(double x, double y, double z, double vx, double vy, double vz);
    }
}
