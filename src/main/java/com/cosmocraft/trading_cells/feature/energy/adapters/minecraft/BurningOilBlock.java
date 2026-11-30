package com.cosmocraft.trading_cells.feature.energy.adapters.minecraft;

import com.cosmocraft.trading_cells.feature.energy.adapters.output.OilRegistration;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** A finite burning cell. Vanilla scheduled block ticks persist with the chunk. */
public final class BurningOilBlock extends BaseFireBlock {
    private static final BooleanProperty SPREAD = BooleanProperty.create("spread");
    private static final Direction[] FACES = Direction.values();
    private static final int SPREAD_DELAY = 8;
    private static final int BURN_DELAY = 24;

    public BurningOilBlock(Properties properties) {
        super(properties, 1);
        registerDefaultState(stateDefinition.any().setValue(SPREAD, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SPREAD);
    }

    static void ignite(ServerLevel level, BlockPos pos) {
        if (level.hasChunkAt(pos) && level.getBlockState(pos).is(OilRegistration.OIL.get())) {
            level.setBlockAndUpdate(pos, OilRegistration.BURNING_OIL.get().defaultBlockState());
        }
    }

    @Override
    protected boolean canBurn(BlockState state) {
        return state.is(OilRegistration.OIL.get());
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moved) {
        // Do not run vanilla portal creation or require solid support.
        if (!level.isClientSide() && !oldState.is(this)) {
            level.scheduleTick(pos, this, SPREAD_DELAY);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        boolean pendingBoundary = false;
        for (Direction face : FACES) {
            BlockPos neighbor = pos.relative(face);
            if (level.isOutsideBuildHeight(neighbor)) {
                continue;
            }
            if (!level.hasChunkAt(neighbor)) {
                pendingBoundary = true;
                continue;
            }
            ignite(level, neighbor);
        }
        if (pendingBoundary) {
            // Preserve the front across unloaded chunk boundaries without loading chunks.
            level.scheduleTick(pos, this, BURN_DELAY);
        } else if (!state.getValue(SPREAD)) {
            level.setBlock(pos, state.setValue(SPREAD, true), Block.UPDATE_CLIENTS);
            level.scheduleTick(pos, this, BURN_DELAY);
        } else {
            level.removeBlock(pos, false);
        }
    }
}
