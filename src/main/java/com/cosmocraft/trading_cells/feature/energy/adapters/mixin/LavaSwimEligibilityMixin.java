package com.cosmocraft.trading_cells.feature.energy.adapters.mixin;

import com.cosmocraft.trading_cells.feature.energy.adapters.minecraft.LavaSwimming;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.fluids.FluidType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FluidType.class)
abstract class LavaSwimEligibilityMixin {
    @Inject(method = "canSwim", at = @At("HEAD"), cancellable = true, remap = false)
    private void tradingCells$protectedLavaSwimming(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this == NeoForgeMod.LAVA_TYPE.value() && LavaSwimming.isProtected(entity)) {
            cir.setReturnValue(true);
        }
    }
}
