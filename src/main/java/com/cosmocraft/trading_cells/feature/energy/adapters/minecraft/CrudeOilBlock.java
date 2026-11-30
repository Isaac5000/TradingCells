package com.cosmocraft.trading_cells.feature.energy.adapters.minecraft;

import com.cosmocraft.trading_cells.feature.energy.adapters.output.OilRegistration;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.redstone.Orientation;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;
import org.jspecify.annotations.Nullable;

/** Oil ignition is local and event-driven; the burning block owns propagation. */
public final class CrudeOilBlock extends LiquidBlock {
    private static final Direction[] FACES = Direction.values();

    public CrudeOilBlock(FlowingFluid fluid, Properties properties) {
        super(fluid, properties);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moved) {
        super.onPlace(state, level, pos, oldState, moved);
        checkIgnition(level, pos);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block,
            @Nullable Orientation orientation, boolean moved) {
        super.neighborChanged(state, level, pos, block, orientation, moved);
        checkIgnition(level, pos);
    }

    private void checkIgnition(Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        for (Direction face : FACES) {
            BlockPos neighbor = pos.relative(face);
            if (server.hasChunkAt(neighbor) && server.getBlockState(neighbor).is(BlockTags.FIRE)) {
                server.scheduleTick(pos, this, 1);
                return;
            }
        }
    }

    /**
     * A pool's surface can be one block lower than fire on its bank.
     * Ordinary neighbor updates do not reach diagonally downward cells.
     */
    public static void igniteFromFire(ServerLevel level, BlockPos firePos) {
        if (!(level.getBlockState(firePos).getBlock() instanceof BaseFireBlock)) {
            return;
        }
        for (Direction face : FACES) {
            BurningOilBlock.ignite(level, firePos.relative(face));
            if (face.getAxis().isHorizontal()) {
                BlockPos exposed = firePos.relative(face);
                if (level.hasChunkAt(exposed) && level.getBlockState(exposed).isAir()) {
                    BurningOilBlock.ignite(level, exposed.below());
                }
            }
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        BurningOilBlock.ignite(level, pos);
    }

    @Override
    public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction face) {
        return 30; // Allows ordinary fire to be placed next to oil.
    }

    @Override
    public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction face) {
        return 0; // Vanilla random burn-out must not replace our scheduled propagation.
    }

    @Override
    public @Nullable BlockState getToolModifiedState(BlockState state, UseOnContext context,
            ItemAbility ability, boolean simulate) {
        if (ability == ItemAbilities.FIRESTARTER_LIGHT && context.getItemInHand().canPerformAction(ability)) {
            return OilRegistration.BURNING_OIL.get().defaultBlockState();
        }
        return super.getToolModifiedState(state, context, ability, simulate);
    }

    @Override
    public boolean onCaughtFire(BlockState state, Level level, BlockPos pos, @Nullable Direction face,
            @Nullable LivingEntity igniter, ItemStack item) {
        if (level instanceof ServerLevel server) {
            BurningOilBlock.ignite(server, pos);
        }
        return true;
    }
}
