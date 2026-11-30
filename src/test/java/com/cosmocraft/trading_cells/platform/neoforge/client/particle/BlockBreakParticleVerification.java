package com.cosmocraft.trading_cells.platform.neoforge.client.particle;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

/** Independent box fixtures for the sampler, without Minecraft client dependencies. */
public final class BlockBreakParticleVerification {
    private BlockBreakParticleVerification() {}

    public static void main(String[] args) {
        var points = new ArrayList<Point>();
        BlockBreakParticleSampler.ParticleSink sink = (x, y, z, vx, vy, vz) -> {
            require(Math.abs(vx) <= .5 && Math.abs(vy) <= .5 && Math.abs(vz) <= .5, "Vanilla velocity range");
            points.add(new Point(x, y, z));
        };
        require(!sample(List.of(new Box(0, 0, 0, 1, 1, 1)), sink), "Full cube uses vanilla");
        require(!sample(List.of(), sink), "Empty shape uses vanilla");
        require(!sample(List.of(new Box(0, 0, 0, .125, .125, .125)), sink), "Small shape uses vanilla");
        require(!sample(List.of(new Box(0, 0, 0, .125, .125, .125),
                new Box(.75, .75, .75, .875, .875, .875)), sink), "Small compound shape uses vanilla");
        require(points.isEmpty(), "No duplicate vanilla particles");

        var slats = new ArrayList<Box>();
        for (int i = 0; i < 16; i++) {
            slats.add(new Box(i / 16.0, 0, 0, i / 16.0 + 1.0 / 32, 1, 1));
        }
        require(sample(slats, sink), "Large compound burst handled");
        require(points.size() == 64, "512 vanilla candidates reduced to 64");
        require(new HashSet<>(points).size() == 64, "Distinct candidate positions");
        for (var point : points) {
            require(slats.stream().anyMatch(box -> box.contains(point)), "No particles in empty space");
        }
        for (var box : slats) {
            require(points.stream().filter(box::contains).count() == 4, "Uniform distribution across equal boxes");
        }
        var first = List.copyOf(points);
        points.clear();
        require(sample(slats, sink) && points.equals(first), "Deterministic sampling");

        points.clear();
        var uneven = List.of(new Box(0, 0, 0, .5, 1, 1),
                new Box(.75, 0, 0, 1, 1, 1), new Box(.625, 0, 0, .6875, .25, .25));
        require(sample(uneven, sink), "Unequal boxes sampled");
        require(points.size() == 64, "Unequal box burst capped");
        require(points.stream().allMatch(point -> uneven.stream().anyMatch(box -> box.contains(point))),
                "Unequal boxes preserve geometry");
        System.out.println("Block break particle verification passed: 7 cases, 512 -> 64 candidates.");
    }

    private static boolean sample(List<Box> boxes, BlockBreakParticleSampler.ParticleSink sink) {
        return BlockBreakParticleSampler.sample(consumer -> {
            for (var box : boxes) {
                consumer.accept(box.x1, box.y1, box.z1, box.x2, box.y2, box.z2);
            }
        }, sink);
    }

    private record Point(double x, double y, double z) {}

    private record Box(double x1, double y1, double z1, double x2, double y2, double z2) {
        boolean contains(Point p) {
            return p.x >= x1 && p.x < x2 && p.y >= y1 && p.y < y2 && p.z >= z1 && p.z < z2;
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
