package com.cosmocraft.trading_cells.feature.energy.adapters.minecraft;

import com.cosmocraft.trading_cells.feature.energy.adapters.output.OilRegistration;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class OilRigFrameBlock extends Block {
    private static final List<Direction> SIDES = List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST);
    private static final Map<Direction, BooleanProperty> CONNECTIONS = Map.of(
            Direction.NORTH, BooleanProperty.create("north"), Direction.EAST, BooleanProperty.create("east"),
            Direction.SOUTH, BooleanProperty.create("south"), Direction.WEST, BooleanProperty.create("west"));
    public static final BooleanProperty UP = BooleanProperty.create("up");
    private static final VoxelShape[] SHAPES = buildShapes();

    public OilRigFrameBlock(Properties properties) {
        super(properties);
        registerDefaultState(withConnections(stateDefinition.any(), side -> false).setValue(UP, false));
    }

    public static boolean connects(BlockState state) {
        return state.getBlock() instanceof OilRigFrameBlock || state.is(OilRegistration.DRILL.get())
                || state.is(OilRegistration.ENERGY_PORT.get()) || state.is(OilRegistration.OUTPUT_PORT.get())
                || state.is(OilRegistration.MOTOR.get());
    }

    public static BlockState withConnections(BlockState state, Predicate<Direction> connected) {
        for (Direction side : SIDES) {
            state = state.setValue(CONNECTIONS.get(side), connected.test(side));
        }
        return state;
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(CONNECTIONS.values().toArray(BooleanProperty[]::new));
        builder.add(UP);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return withConnections(defaultBlockState(), side ->
                connects(context.getLevel().getBlockState(context.getClickedPos().relative(side))))
                .setValue(UP, context.getLevel().getBlockState(context.getClickedPos().above()).getBlock() instanceof OilRigFrameBlock);
    }

    @Override protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks,
            BlockPos pos, Direction side, BlockPos neighborPos, BlockState neighbor, RandomSource random) {
        if (side == Direction.UP) {
            return state.setValue(UP, neighbor.getBlock() instanceof OilRigFrameBlock);
        }
        return side.getAxis().isHorizontal() ? state.setValue(CONNECTIONS.get(side), connects(neighbor))
                : super.updateShape(state, level, ticks, pos, side, neighborPos, neighbor, random);
    }

    @Override protected BlockState rotate(BlockState state, Rotation rotation) {
        return withConnections(state, side -> SIDES.stream().anyMatch(old ->
                rotation.rotate(old) == side && state.getValue(CONNECTIONS.get(old))));
    }

    @Override protected BlockState mirror(BlockState state, Mirror mirror) {
        return withConnections(state, side -> state.getValue(CONNECTIONS.get(mirror.mirror(side))));
    }

    private static VoxelShape[] buildShapes() {
        VoxelShape[] shapes = new VoxelShape[32];
        VoxelShape[] arms = {Block.box(6, 1, 0, 10, 5, 6), Block.box(10, 1, 6, 16, 5, 10),
                Block.box(6, 1, 10, 10, 5, 16), Block.box(0, 1, 6, 6, 5, 10)};
        for (int mask = 0; mask < shapes.length; mask++) {
            var shape = Block.box(6, 0, 6, 10, (mask & 16) != 0 ? 16 : 5, 10);
            for (int i = 0; i < arms.length; i++) {
                if ((mask & (1 << i)) != 0) { shape = Shapes.or(shape, arms[i]); }
            }
            shapes[mask] = shape.optimize();
        }
        return shapes;
    }

    private static VoxelShape shape(BlockState state) {
        int mask = 0;
        for (int i = 0; i < SIDES.size(); i++) {
            if (state.getValue(CONNECTIONS.get(SIDES.get(i)))) { mask |= 1 << i; }
        }
        return SHAPES[mask | (state.getValue(UP) ? 16 : 0)];
    }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shape(state);
    }
    @Override protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shape(state);
    }
    @Override protected VoxelShape getOcclusionShape(BlockState state) { return shape(state); }
}
