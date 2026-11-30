package com.cosmocraft.trading_cells.feature.energy.adapters.mixin;

import com.cosmocraft.trading_cells.feature.energy.adapters.minecraft.CrudeOilBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds only local contact with exposed oil below a fire's horizontal edges. */
@Mixin(FireBlock.class)
abstract class OilFireSpreadMixin {
    @Inject(method = "onPlace", at = @At("TAIL"))
    private void tradingCells$igniteOilOnPlacement(BlockState state, Level level, BlockPos pos,
            BlockState oldState, boolean moved, CallbackInfo ci) {
        if (level instanceof ServerLevel server) {
            CrudeOilBlock.igniteFromFire(server, pos);
        }
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void tradingCells$igniteOilOnTick(BlockState state, ServerLevel level,
            BlockPos pos, RandomSource random, CallbackInfo ci) {
        CrudeOilBlock.igniteFromFire(level, pos);
    }
}
