package com.cosmocraft.trading_cells.feature.electronics.adapters.output.client;

import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.Direction;

/** Generated native lithography meshes; UVs are assigned once at construction. */
final class LithographyMovingGeometry {
    private static final Set<Direction> FACES = Set.of(Direction.values());
    static final ModelPart STAGE = new ModelPart(List.of(
            new ModelPart.Cube(0, 0, 4, 4, 4, 8, 1, 8, 0, 0, 0, false, 256, 256, FACES) // alignment stage
    ), Map.of());
    static final ModelPart WAFER = new ModelPart(List.of(
            remapTop(new ModelPart.Cube(32, 0, 6, 5, 5, 4, 1, 6, 0, 0, 0, false, 256, 256, FACES), 128, 0, 5, 5, 64F / 6), // wafer center
            remapTop(new ModelPart.Cube(52, 0, 5, 5, 6, 1, 1, 4, 0, 0, 0, false, 256, 256, FACES), 128, 0, 5, 5, 64F / 6), // wafer left
            remapTop(new ModelPart.Cube(62, 0, 10, 5, 6, 1, 1, 4, 0, 0, 0, false, 256, 256, FACES), 128, 0, 5, 5, 64F / 6) // wafer right
    ), Map.of());
    static final ModelPart PATTERN_1 = new ModelPart(List.of(
            remapTop(new ModelPart.Cube(32, 16, 6, 5, 5, 4, 1, 6, 0, 0, 0, false, 256, 256, FACES), 192, 0, 5, 5, 64F / 6), // wafer center
            remapTop(new ModelPart.Cube(52, 16, 5, 5, 6, 1, 1, 4, 0, 0, 0, false, 256, 256, FACES), 192, 0, 5, 5, 64F / 6), // wafer left
            remapTop(new ModelPart.Cube(62, 16, 10, 5, 6, 1, 1, 4, 0, 0, 0, false, 256, 256, FACES), 192, 0, 5, 5, 64F / 6) // wafer right
    ), Map.of());
    static final ModelPart PATTERN_2 = new ModelPart(List.of(
            remapTop(new ModelPart.Cube(32, 32, 6, 5, 5, 4, 1, 6, 0, 0, 0, false, 256, 256, FACES), 128, 64, 5, 5, 64F / 6), // wafer center
            remapTop(new ModelPart.Cube(52, 32, 5, 5, 6, 1, 1, 4, 0, 0, 0, false, 256, 256, FACES), 128, 64, 5, 5, 64F / 6), // wafer left
            remapTop(new ModelPart.Cube(62, 32, 10, 5, 6, 1, 1, 4, 0, 0, 0, false, 256, 256, FACES), 128, 64, 5, 5, 64F / 6) // wafer right
    ), Map.of());
    static final ModelPart PATTERN_3 = new ModelPart(List.of(
            remapTop(new ModelPart.Cube(32, 48, 6, 5, 5, 4, 1, 6, 0, 0, 0, false, 256, 256, FACES), 192, 64, 5, 5, 64F / 6), // wafer center
            remapTop(new ModelPart.Cube(52, 48, 5, 5, 6, 1, 1, 4, 0, 0, 0, false, 256, 256, FACES), 192, 64, 5, 5, 64F / 6), // wafer left
            remapTop(new ModelPart.Cube(62, 48, 10, 5, 6, 1, 1, 4, 0, 0, 0, false, 256, 256, FACES), 192, 64, 5, 5, 64F / 6) // wafer right
    ), Map.of());
    static final ModelPart PATTERN_4 = new ModelPart(List.of(
            remapTop(new ModelPart.Cube(32, 64, 6, 5, 5, 4, 1, 6, 0, 0, 0, false, 256, 256, FACES), 128, 128, 5, 5, 64F / 6), // wafer center
            remapTop(new ModelPart.Cube(52, 64, 5, 5, 6, 1, 1, 4, 0, 0, 0, false, 256, 256, FACES), 128, 128, 5, 5, 64F / 6), // wafer left
            remapTop(new ModelPart.Cube(62, 64, 10, 5, 6, 1, 1, 4, 0, 0, 0, false, 256, 256, FACES), 128, 128, 5, 5, 64F / 6) // wafer right
    ), Map.of());
    static final ModelPart INDICATOR = new ModelPart(List.of(
            new ModelPart.Cube(0, 16, 6, 2, 0, 4, 1, 1, 0, 0, 0, false, 256, 256, FACES) // lithography status
    ), Map.of());
    static final ModelPart BEAM = new ModelPart(List.of(
            new ModelPart.Cube(16, 16, 7.5F, 6, 7.5F, 1.0F, 4, 1.0F, 0, 0, 0, false, 256, 256, FACES) // exposure beam
    ), Map.of());
    static final ModelPart SPOT = new ModelPart(List.of(
            remapTop(new ModelPart.Cube(16, 16, 7.625F, 5.015625F, 7.625F, 0.75F, 1, 0.75F,
                    0, 0, 0, false, 256, 256, Set.of(Direction.UP)), 96, 96, 7.625F, 7.625F, 8F / 0.75F)
    ), Map.of());
    static final ModelPart APERTURE = new ModelPart(List.of(
            new ModelPart.Cube(16, 16, 7.5F, 9.984375F, 7.5F, 1, 1, 1,
                    0, 0, 0, false, 256, 256, Set.of(Direction.DOWN))
    ), Map.of());

    private static ModelPart.Cube remapTop(ModelPart.Cube cube, float u, float v,
                                           float xOrigin, float zOrigin, float density) {
        for (var polygon : cube.polygons) {
            if (polygon.normal().y() <= 0) {
                continue;
            }
            var vertices = polygon.vertices();
            for (int i = 0; i < vertices.length; i++) {
                var vertex = vertices[i];
                vertices[i] = vertex.remap((u + (vertex.x() - xOrigin) * density) / 256,
                        (v + (vertex.z() - zOrigin) * density) / 256);
            }
        }
        return cube;
    }

    private LithographyMovingGeometry() {}
}
