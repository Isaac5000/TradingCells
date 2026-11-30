package com.cosmocraft.trading_cells.feature.electronics.adapters.output.client;

import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.Direction;

/** Generated from the press model; immutable shared geometry in model units. */
final class PressMovingGeometry {
    static final int ATLAS_WIDTH = 64;
    static final int ATLAS_HEIGHT = 32;
    private static final Set<Direction> FACES = Set.of(Direction.values());
    static final ModelPart HEAD = new ModelPart(List.of(
            new ModelPart.Cube(0, 0, 4, 7, 3, 8, 2, 8, 0, 0, 0, false, ATLAS_WIDTH, ATLAS_HEIGHT, FACES), // pressing die
            new ModelPart.Cube(0, 12, 6, 9, 6, 4, 1, 4, 0, 0, 0, false, ATLAS_WIDTH, ATLAS_HEIGHT, FACES), // moving collar
            new ModelPart.Cube(20, 12, 7, 10, 7, 2, 4, 2, 0, 0, 0, false, ATLAS_WIDTH, ATLAS_HEIGHT, FACES) // piston
    ), Map.of());

    private PressMovingGeometry() {}
}
