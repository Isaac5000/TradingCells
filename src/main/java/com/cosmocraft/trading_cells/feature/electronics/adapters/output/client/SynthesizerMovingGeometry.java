package com.cosmocraft.trading_cells.feature.electronics.adapters.output.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.Direction;

/** Generated immutable synthesizer meshes. */
final class SynthesizerMovingGeometry {
    private static final Set<Direction> FACES = Set.of(Direction.values());
    static final ModelPart CORE = new ModelPart(List.of(
            detailUvs(new ModelPart.Cube(0, 0, 6, 5, 6, 4, 4, 4, 0, 0, 0, false, 128, 64, FACES), 0, 96, 4) // quantum core
    ), Map.of());
    private static final List<ModelPart.Cube> FIELD_CUBES = List.of(
            detailUvs(new ModelPart.Cube(0, 16, 5, 4, 5, 6, 1, 6, 0, 0, 0, false, 128, 64, FACES), 1, 0, 6), // lower field ring
            detailUvs(new ModelPart.Cube(32, 16, 5, 11, 5, 6, 1, 6, 0, 0, 0, false, 128, 64, FACES), 1, 0, 6), // upper field ring
            detailUvs(new ModelPart.Cube(64, 16, 4, 7, 7, 1, 2, 2, 0, 0, 0, false, 128, 64, FACES), 2, 32, 2), // left field contact
            detailUvs(new ModelPart.Cube(96, 16, 11, 7, 7, 1, 2, 2, 0, 0, 0, false, 128, 64, FACES), 2, 32, 2) // right field contact
    );
    // No caps at emitter interfaces or horizontal arc joins.
    private static final Set<Direction> BEAM_SIDES = Set.of(Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST);
    private static final Set<Direction> ARC_SIDES = Set.of(Direction.NORTH, Direction.SOUTH, Direction.UP, Direction.DOWN);
    private static final ModelPart.Cube BEAM = energyUvs(new ModelPart.Cube(0, 0, 7.875F, 5, 7.875F, 0.25F, 6, 0.25F, 0, 0, 0, false, 128, 64, BEAM_SIDES), true);
    private static final List<ModelPart.Cube> ARCS = List.of(
            energyUvs(new ModelPart.Cube(0, 0, 5, 7.9375F, 7.9375F, 0.375F, 0.125F, 0.125F, 0, 0, 0, false, 128, 64, ARC_SIDES), false),
            energyUvs(new ModelPart.Cube(0, 0, 5.375F, 7.9375F, 7.9375F, 0.125F, 0.5F, 0.125F, 0, 0, 0, false, 128, 64, FACES), false),
            energyUvs(new ModelPart.Cube(0, 0, 5.5F, 8.3125F, 7.9375F, 1.0F, 0.125F, 0.125F, 0, 0, 0, false, 128, 64, ARC_SIDES), false),
            energyUvs(new ModelPart.Cube(0, 0, 10.625F, 7.9375F, 7.9375F, 0.375F, 0.125F, 0.125F, 0, 0, 0, false, 128, 64, ARC_SIDES), false),
            energyUvs(new ModelPart.Cube(0, 0, 10.5F, 7.9375F, 7.9375F, 0.125F, 0.5F, 0.125F, 0, 0, 0, false, 128, 64, FACES), false),
            energyUvs(new ModelPart.Cube(0, 0, 9.5F, 8.3125F, 7.9375F, 1.0F, 0.125F, 0.125F, 0, 0, 0, false, 128, 64, ARC_SIDES), false)
    );
    static final ModelPart FIELD = new ModelPart(FIELD_CUBES, Map.of());
    static final ModelPart FIELD_ACTIVE = fieldWithEnergy(false);
    static final ModelPart FIELD_SURGE = fieldWithEnergy(true);

    private static ModelPart fieldWithEnergy(boolean discharge) {
        var cubes = new ArrayList<>(FIELD_CUBES);
        cubes.add(BEAM);
        if (discharge) { cubes.addAll(ARCS); }
        return new ModelPart(List.copyOf(cubes), Map.of());
    }

    private static ModelPart.Cube energyUvs(ModelPart.Cube cube, boolean axial) {
        for (var polygon : cube.polygons) {
            var vertices = polygon.vertices();
            for (int i = 0; i < vertices.length; i++) {
                var vertex = vertices[i];
                float across = polygon.normal().x() == 0 ? vertex.x() : vertex.z();
                // Map the axial beam to the violet/white stripe; arcs sample its bright centre.
                float u = axial ? 64.5F + (across - 7.875F) * 28 : 67.5F;
                float v = axial ? 32.5F + (vertex.y() - 5) * (7F / 6) : 35.5F;
                vertices[i] = vertex.remap(u / 128, v / 64);
            }
        }
        return cube;
    }

    private static ModelPart.Cube detailUvs(ModelPart.Cube cube, int axis, int tileU, int faceSize) {
        for (var polygon : cube.polygons) {
            if ((axis == 1 && polygon.normal().y() == 0)
                    || (axis == 2 && polygon.normal().x() == 0)) {
                continue;
            }
            var vertices = polygon.vertices();
            float minU = Float.POSITIVE_INFINITY, minV = Float.POSITIVE_INFINITY;
            for (var vertex : vertices) {
                minU = Math.min(minU, vertex.u());
                minV = Math.min(minV, vertex.v());
            }
            for (int i = 0; i < vertices.length; i++) {
                var vertex = vertices[i];
                vertices[i] = vertex.remap(tileU / 128F + (vertex.u() - minU) * (16F / faceSize),
                        32F / 64 + (vertex.v() - minV) * (16F / faceSize));
            }
        }
        return cube;
    }

    private SynthesizerMovingGeometry() {}
}
