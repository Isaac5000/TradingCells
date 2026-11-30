package com.cosmocraft.trading_cells.feature.energy.adapters.minecraft;

import com.cosmocraft.trading_cells.feature.energy.adapters.output.OilRegistration;
import com.cosmocraft.trading_cells.platform.neoforge.machine.AbstractPortableMachineBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.NonNull;

public final class OilDrillBlock extends AbstractPortableMachineBlock<OilDrillBlockEntity> {
    public OilDrillBlock(Properties properties) { super(properties); }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new OilDrillBlockEntity(pos, state);
    }
    @Override protected BlockEntityType<OilDrillBlockEntity> machineType() { return OilRegistration.DRILL_ENTITY.get(); }
    @Override protected @NonNull VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return OilDrillGeometry.shape(state.getValue(FACING));
    }
    @Override protected @NonNull VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return OilDrillGeometry.shape(state.getValue(FACING));
    }
    @Override protected @NonNull VoxelShape getOcclusionShape(BlockState state) { return OilDrillGeometry.shape(state.getValue(FACING)); }
    @Override public float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) { return 0.8F; }

    @Override
    public <B extends BlockEntity> BlockEntityTicker<B> getTicker(
            Level level, BlockState state, BlockEntityType<B> type) {
        return level.isClientSide() ? null : createTickerHelper(type, machineType(),
                (world, pos, block, drill) -> drill.tickRig());
    }

    @Override protected @NonNull InteractionResult useItemOn(ItemStack stack, BlockState state, Level level,
            BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return InteractionResult.PASS;
    }

    @Override protected @NonNull InteractionResult useWithoutItem(BlockState state, Level level,
            BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) { return InteractionResult.SUCCESS; }
        if (level.getBlockEntity(pos) instanceof OilDrillBlockEntity drill
                && player instanceof ServerPlayer serverPlayer) {
            drill.showGuide(serverPlayer);
            return InteractionResult.SUCCESS_SERVER;
        }
        return InteractionResult.FAIL;
    }
}
