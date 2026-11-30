package com.cosmocraft.trading_cells.feature.electronics.adapters.output.client;

import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.Direction;

/** Generated from the refinery model; shared native cuboids. */
final class RefineryMovingGeometry {
    private static final Set<Direction> FACES = Set.of(Direction.values());
    static final ModelPart ROD = new ModelPart(List.of(
            new ModelPart.Cube(0, 0, 7, 11, 7, 2, 1, 2, 0, 0, 0, false, 64, 32, FACES) // extractor rod
    ), Map.of());
    static final ModelPart SEED = new ModelPart(List.of(
            new ModelPart.Cube(12, 0, 7, 10, 7, 2, 1, 2, 0, 0, 0, false, 64, 32, FACES) // seed holder
    ), Map.of());
    static final ModelPart MELT = new ModelPart(List.of(
            new ModelPart.Cube(24, 0, 5, 5, 6, 6, 1, 4, 0, 0, 0, false, 64, 32, FACES) // molten silicon
    ), Map.of());
    static final ModelPart CRYSTAL = new ModelPart(List.of(
            new ModelPart.Cube(12, 16, 7, 0, 6, 2, 1, 4, 0, 0, 0, false, 64, 32, FACES), // crystal center
            new ModelPart.Cube(28, 16, 6, 0, 7, 1, 1, 2, 0, 0, 0, false, 64, 32, FACES), // crystal left facet
            new ModelPart.Cube(36, 16, 9, 0, 7, 1, 1, 2, 0, 0, 0, false, 64, 32, FACES) // crystal right facet
    ), Map.of());
    static final ModelPart INDICATOR = new ModelPart(List.of(
            new ModelPart.Cube(0, 16, 6, 2, 0, 4, 1, 1, 0, 0, 0, false, 64, 32, FACES) // status lamp
    ), Map.of());
    static final ModelPart HEATERS = new ModelPart(List.of(
            new ModelPart.Cube(48, 0, 4, 6, 7, 1, 4, 3, 0, 0, 0, false, 64, 32, FACES), // left heater
            new ModelPart.Cube(48, 8, 11, 6, 7, 1, 4, 3, 0, 0, 0, false, 64, 32, FACES) // right heater
    ), Map.of());
    static final ModelPart TEMPERATURE = new ModelPart(List.of(
            new ModelPart.Cube(48, 16, 6, 13, 0, 4, 1, 1, 0, 0, 0, false, 64, 32, FACES) // temperature display
    ), Map.of());

    private RefineryMovingGeometry() {}
}
