package com.cosmocraft.trading_cells.feature.electronics.adapters.output.client;

import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.Direction;

/** Generated shared assembly meshes. */
final class AssemblerMovingGeometry {
    private static final Set<Direction> FACES = Set.of(Direction.values());
    static final ModelPart HEAD = new ModelPart(List.of(
            new ModelPart.Cube(0, 0, 6, 11, 7, 4, 2, 2, 0, 0, 0, false, 128, 128, FACES), // gantry carriage
            copyUvs(new ModelPart.Cube(32, 0, 7, 10, 7, 2, 1, 1, 0, 0, 0, false, 128, 128, FACES), new ModelPart.Cube(32, 0, 7, 10, 7, 2, 1, 2, 0, 0, 0, false, 128, 128, FACES)) // nozzle motor
    ), Map.of());
    static final ModelPart STEM = new ModelPart(List.of(
            copyUvs(new ModelPart.Cube(64, 0, 7.5F, 9, 7, 1.0F, 1, 1, 0, 0, 0, false, 128, 128, FACES), new ModelPart.Cube(64, 0, 7, 9, 7, 2, 1, 2, 0, 0, 0, false, 128, 128, FACES)) // nozzle stem
    ), Map.of());
    static final ModelPart TIP = new ModelPart(List.of(
            copyUvs(new ModelPart.Cube(96, 0, 7.75F, 7.5F, 7.25F, 0.5F, 1.5F, 0.5F, 0, 0, 0, false, 128, 128, FACES), new ModelPart.Cube(96, 0, 7, 8, 7, 2, 1, 2, 0, 0, 0, false, 128, 128, FACES)) // vacuum tip
    ), Map.of());
    static final ModelPart BOARD = new ModelPart(List.of(
            boardTop(copyUvs(new ModelPart.Cube(0, 16, 5, 5.5F, 5, 6, 0.5F, 6, 0, 0, 0, false, 128, 128, FACES), new ModelPart.Cube(0, 16, 5, 5, 5, 6, 1, 6, 0, 0, 0, false, 128, 128, FACES))) // assembly pcb
    ), Map.of());
    static final ModelPart CHIP = new ModelPart(List.of(
            chipTop(copyUvs(new ModelPart.Cube(32, 16, 6.125F, 6, 7, 0.75F, 0.5F, 1, 0, 0, 0, false, 128, 128, FACES), new ModelPart.Cube(32, 16, 6, 6, 7, 1, 1, 1, 0, 0, 0, false, 128, 128, FACES))) // sample chip
    ), Map.of());
    static final ModelPart INDICATOR = new ModelPart(List.of(
            new ModelPart.Cube(64, 16, 5, 2, 0, 6, 1, 1, 0, 0, 0, false, 128, 128, FACES) // assembly status
    ), Map.of());
    static final ModelPart HEAT = new ModelPart(List.of(
            new ModelPart.Cube(96, 16, 6, 6, 12, 4, 1, 1, 0, 0, 0, false, 128, 128, FACES) // reflow strip
    ), Map.of());

    // Construction only: actual thin cuboids retain the authored texel rectangles.
    private static ModelPart.Cube copyUvs(ModelPart.Cube target, ModelPart.Cube source) {
        for (int p = 0; p < target.polygons.length; p++) {
            var vertices = target.polygons[p].vertices();
            var original = source.polygons[p].vertices();
            for (int i = 0; i < vertices.length; i++) {
                vertices[i] = vertices[i].remap(original[i].u(), original[i].v());
            }
        }
        return target;
    }

    private static ModelPart.Cube chipTop(ModelPart.Cube cube) {
        for (var polygon : cube.polygons) {
            if (polygon.normal().y() <= 0) { continue; }
            var vertices = polygon.vertices();
            for (int i = 0; i < vertices.length; i++) {
                var vertex = vertices[i];
                vertices[i] = vertex.remap((vertex.x() - 6.125F) / 6, (64 + (vertex.z() - 7) * 16) / 128);
            }
        }
        return cube;
    }

    private static ModelPart.Cube boardTop(ModelPart.Cube cube) {
        for (var polygon : cube.polygons) {
            if (polygon.normal().y() <= 0) {
                continue;
            }
            var vertices = polygon.vertices();
            for (int i = 0; i < vertices.length; i++) {
                var vertex = vertices[i];
                vertices[i] = vertex.remap((64 + (vertex.x() - 5) * 8) / 128,
                        (64 + (vertex.z() - 5) * 8) / 128);
            }
        }
        return cube;
    }

    private AssemblerMovingGeometry() {}
}
