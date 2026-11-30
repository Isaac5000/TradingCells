package com.cosmocraft.trading_cells.feature.energy.adapters.minecraft;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.transfer.fluid.FluidUtil;

public final class OilRigPortBlock extends Block {
    private final OilRigPattern.Role role;
    public OilRigPortBlock(Properties properties, OilRigPattern.Role role) {
        super(properties);
        this.role = role;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level,
            BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide()) { return InteractionResult.SUCCESS; }
        var drill = OilRigPattern.owner(level, pos, role);
        if (drill != null && drill.structureValid()) {
            if (role == OilRigPattern.Role.OUTPUT
                    && FluidUtil.interactWithFluidHandler(player, hand, pos, drill.fluidHandler(), null)) {
                return InteractionResult.SUCCESS_SERVER;
            }
        }
        return useWithoutItem(state, level, pos, player, hit);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
            Player player, BlockHitResult hit) {
        if (level.isClientSide()) { return InteractionResult.SUCCESS; }
        var drill = OilRigPattern.owner(level, pos, role);
        if (drill != null && player instanceof ServerPlayer server) {
            drill.showGuide(server);
            return InteractionResult.SUCCESS_SERVER;
        }
        return InteractionResult.PASS;
    }
}
