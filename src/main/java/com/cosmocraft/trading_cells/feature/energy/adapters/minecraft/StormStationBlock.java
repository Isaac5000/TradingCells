package com.cosmocraft.trading_cells.feature.energy.adapters.minecraft;

import com.cosmocraft.trading_cells.feature.energy.adapters.output.EnergyRegistrationAdapter;
import com.cosmocraft.trading_cells.platform.neoforge.machine.AbstractPortableMachineBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.NonNull;

/**
 * Charging station has a DETAILED 20-part selection outline matching the
 * visible non-glass model, but uses a separate FULL-BLOCK collision volume.
 * That prevents all entities and players from walking through the open
 * center while retaining alloy-frame targeting and directional shadows.
 * All four selection/shading rotations are precomputed, never tick-built.
 */
public final class StormStationBlock extends AbstractPortableMachineBlock<StormStationBlockEntity> {
    // Selection matches every solid part of the cyberpunk model.
    private static final double[][] HITBOX_PART_BOXES = {
            {0D, 0D, 0D, 16D, 3D, 16D}, // one piece graphite chassis
            {4.4D, 3D, 2.5D, 11.6D, 3.35D, 9.5D}, // central battery charging pad
            {3.6D, 3D, 1.8D, 4.4D, 4.2D, 9.6D}, // left dock graphite guide
            {11.6D, 3D, 1.8D, 12.4D, 4.2D, 9.6D}, // right dock graphite guide
            {5.1D, 3.35D, 8.5D, 5.55D, 4.8D, 8.95D}, // left battery electrode
            {10.45D, 3.35D, 8.5D, 10.9D, 4.8D, 8.95D}, // right battery electrode
            {1D, 3D, 11.8D, 15D, 13.2D, 16D}, // rear analyzer housing
            {1D, 13.2D, 11.8D, 15D, 14.25D, 16D}, // upper rear alloy crown
            {1.0D, 3D, 11.25D, 1.8D, 13.2D, 11.8D}, // left rear conductor
            {14.2D, 3D, 11.25D, 15.0D, 13.2D, 11.8D}, // right rear conductor
            {0.1D, 4D, 1.1D, 1.5D, 13D, 1.9D}, // left forward alloy column
            {0.1D, 3D, 0.9D, 1.5D, 4D, 2.1D}, // left lower alloy foot
            {0.1D, 13D, 0.9D, 1.5D, 14.1D, 2.1D}, // left upper alloy cap
            {14.5D, 4D, 1.1D, 15.9D, 13D, 1.9D}, // right forward alloy column
            {14.5D, 3D, 0.9D, 15.9D, 4D, 2.1D}, // right lower alloy foot
            {14.5D, 13D, 0.9D, 15.9D, 14.1D, 2.1D}, // right upper alloy cap
            {1.5D, 13.5D, 1.0D, 14.5D, 14.1D, 1.5D}, // upper front gantry beam
            {0.5D, 13.5D, 2.1D, 1.5D, 14.1D, 11.8D}, // left upper gantry rail
            {14.5D, 13.5D, 2.1D, 15.5D, 14.1D, 11.8D}, // right upper gantry rail
            {1.5D, 13.5D, 1.5D, 14.5D, 14.1D, 11.8D}, // solid graphite roof
    };

    // One native full-cube collision object (rather than 20 collision
    // boxes). The detailed open frame is retained ONLY for selection.
    private static final VoxelShape FULL_COLLISION = Shapes.block();

    // Eight static shadow volumes; glass does not occlude light.
    private static final double[][] LIGHT_PART_BOXES = {
            {0D, 0D, 0D, 16D, 3D, 16D}, // one piece graphite chassis
            {0.1D, 4D, 1.1D, 1.5D, 13D, 1.9D}, // left forward alloy column
            {14.5D, 4D, 1.1D, 15.9D, 13D, 1.9D}, // right forward alloy column
            {1.5D, 13.5D, 1.0D, 14.5D, 14.1D, 1.5D}, // upper front gantry beam
            {0.5D, 13.5D, 2.1D, 1.5D, 14.1D, 11.8D}, // left upper gantry rail
            {14.5D, 13.5D, 2.1D, 15.5D, 14.1D, 11.8D}, // right upper gantry rail
            {1.5D, 13.5D, 1.5D, 14.5D, 14.1D, 11.8D}, // solid graphite roof
            {1D, 3D, 11.8D, 15D, 14.25D, 16D}, // rear housing and crown
    };

    private static final VoxelShape SHAPE_NORTH = buildShape(Direction.NORTH, HITBOX_PART_BOXES);
    private static final VoxelShape SHAPE_EAST = buildShape(Direction.EAST, HITBOX_PART_BOXES);
    private static final VoxelShape SHAPE_SOUTH = buildShape(Direction.SOUTH, HITBOX_PART_BOXES);
    private static final VoxelShape SHAPE_WEST = buildShape(Direction.WEST, HITBOX_PART_BOXES);

    private static final VoxelShape LIGHT_NORTH = buildShape(Direction.NORTH, LIGHT_PART_BOXES);
    private static final VoxelShape LIGHT_EAST = buildShape(Direction.EAST, LIGHT_PART_BOXES);
    private static final VoxelShape LIGHT_SOUTH = buildShape(Direction.SOUTH, LIGHT_PART_BOXES);
    private static final VoxelShape LIGHT_WEST = buildShape(Direction.WEST, LIGHT_PART_BOXES);

    public StormStationBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new StormStationBlockEntity(pos, state);
    }

    @Override
    protected BlockEntityType<StormStationBlockEntity> machineType() {
        return EnergyRegistrationAdapter.STATION_ENTITY.get();
    }

    @Override
    protected @NonNull VoxelShape getShape(@NonNull BlockState state,
                                            @NonNull BlockGetter level,
                                            @NonNull BlockPos pos,
                                            @NonNull CollisionContext context) {
        return shapeFor(state);
    }

    @Override
    protected @NonNull VoxelShape getCollisionShape(@NonNull BlockState state,
                                                     @NonNull BlockGetter level,
                                                     @NonNull BlockPos pos,
                                                     @NonNull CollisionContext context) {
        return FULL_COLLISION;
    }

    @Override
    protected @NonNull VoxelShape getOcclusionShape(@NonNull BlockState state) {
        return switch (state.getValue(FACING)) {
            case EAST -> LIGHT_EAST;
            case SOUTH -> LIGHT_SOUTH;
            case WEST -> LIGHT_WEST;
            default -> LIGHT_NORTH;
        };
    }

    private static VoxelShape shapeFor(BlockState state) {
        return switch (state.getValue(FACING)) {
            case EAST -> SHAPE_EAST;
            case SOUTH -> SHAPE_SOUTH;
            case WEST -> SHAPE_WEST;
            default -> SHAPE_NORTH;
        };
    }

    private static VoxelShape buildShape(Direction facing, double[][] boxes) {
        VoxelShape[] parts = new VoxelShape[boxes.length];
        for (int i = 0; i < boxes.length; i++) {
            double[] b = boxes[i];
            double x0 = b[0], y0 = b[1], z0 = b[2];
            double x1 = b[3], y1 = b[4], z1 = b[5];
            parts[i] = switch (facing) {
                case EAST -> Block.box(16D - z1, y0, x0, 16D - z0, y1, x1);
                case SOUTH -> Block.box(16D - x1, y0, 16D - z1,
                        16D - x0, y1, 16D - z0);
                case WEST -> Block.box(z0, y0, 16D - x1, z1, y1, 16D - x0);
                default -> Block.box(x0, y0, z0, x1, y1, z1);
            };
        }
        return Shapes.or(parts[0], java.util.Arrays.copyOfRange(parts, 1, parts.length)).optimize();
    }
}
