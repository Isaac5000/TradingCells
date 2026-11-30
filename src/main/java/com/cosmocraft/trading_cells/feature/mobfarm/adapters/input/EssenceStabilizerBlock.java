package com.cosmocraft.trading_cells.feature.mobfarm.adapters.input;

import com.cosmocraft.trading_cells.feature.mobfarm.adapters.output.MobFarmRegistrationAdapter;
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

/** Laboratory stabilizer, with selection and collision matching its eight model cuboids. */
public final class EssenceStabilizerBlock extends AbstractPortableMachineBlock<EssenceStabilizerBlockEntity> {
    // NORTH-facing model coordinates in 1/16 block units. Keep in sync with
    // tools/generate_essence_stabilizer_model.py (tested automatically).
    // chassis; three input sockets; forward output tray; rear analyzer; support; sensor.
    private static final double[][] LAB_PART_BOXES = {
            {0.0D, 0.0D, 0.0D, 16.0D, 3.5D, 16.0D},
            {2.4D, 3.5D, 4.65D, 5.6D, 3.9D, 7.85D},
            {6.4D, 3.5D, 7.05D, 9.6D, 3.9D, 10.25D},
            {10.4D, 3.5D, 4.65D, 13.6D, 3.9D, 7.85D},
            {6.4D, 3.5D, 2.25D, 9.6D, 3.9D, 5.45D},
            {1.1D, 3.5D, 10.5D, 14.9D, 11.8D, 16.0D},
            {7.55D, 11.8D, 10.5D, 8.45D, 13.6D, 11.4D},
            {6.9D, 13.05D, 7.7D, 9.1D, 13.6D, 10.5D},
    };

    // Precompute once; never reconstruct the union on each ray trace or collision.
    private static final VoxelShape SHAPE_NORTH = buildShape(Direction.NORTH);
    private static final VoxelShape SHAPE_EAST = buildShape(Direction.EAST);
    private static final VoxelShape SHAPE_SOUTH = buildShape(Direction.SOUTH);
    private static final VoxelShape SHAPE_WEST = buildShape(Direction.WEST);

    public EssenceStabilizerBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected @NonNull VoxelShape getShape(@NonNull BlockState state, @NonNull BlockGetter level,
                                           @NonNull BlockPos pos, @NonNull CollisionContext context) {
        return shapeFor(state);
    }

    @Override
    protected @NonNull VoxelShape getCollisionShape(@NonNull BlockState state, @NonNull BlockGetter level,
                                                    @NonNull BlockPos pos, @NonNull CollisionContext context) {
        return shapeFor(state);
    }

    private static VoxelShape shapeFor(BlockState state) {
        return switch (state.getValue(FACING)) {
            case EAST -> SHAPE_EAST;
            case SOUTH -> SHAPE_SOUTH;
            case WEST -> SHAPE_WEST;
            default -> SHAPE_NORTH;
        };
    }

    private static VoxelShape buildShape(Direction facing) {
        VoxelShape[] parts = new VoxelShape[LAB_PART_BOXES.length];
        for (int i = 0; i < LAB_PART_BOXES.length; i++) {
            double[] box = LAB_PART_BOXES[i];
            double x0 = box[0], y0 = box[1], z0 = box[2];
            double x1 = box[3], y1 = box[4], z1 = box[5];
            parts[i] = switch (facing) {
                case EAST -> Block.box(16.0D - z1, y0, x0, 16.0D - z0, y1, x1);
                case SOUTH -> Block.box(16.0D - x1, y0, 16.0D - z1,
                        16.0D - x0, y1, 16.0D - z0);
                case WEST -> Block.box(z0, y0, 16.0D - x1, z1, y1, 16.0D - x0);
                default -> Block.box(x0, y0, z0, x1, y1, z1);
            };
        }
        return Shapes.or(parts[0], java.util.Arrays.copyOfRange(parts, 1, parts.length)).optimize();
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new EssenceStabilizerBlockEntity(pos, state);
    }

    @Override
    protected BlockEntityType<EssenceStabilizerBlockEntity> machineType() {
        return MobFarmRegistrationAdapter.STABILIZER_BLOCK_ENTITY.get();
    }
}
