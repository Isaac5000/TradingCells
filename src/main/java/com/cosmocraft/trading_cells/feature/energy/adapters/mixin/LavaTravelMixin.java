package com.cosmocraft.trading_cells.feature.energy.adapters.mixin;

import com.cosmocraft.trading_cells.feature.energy.adapters.minecraft.LavaSwimming;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
abstract class LavaTravelMixin {
    @Shadow
    protected abstract void travelInWater(Vec3 input, double gravity, boolean falling, double oldY);

    @Inject(method = "travelInLava", at = @At("HEAD"), cancellable = true)
    private void tradingCells$protectedLavaTravel(Vec3 input, double gravity, boolean falling,
            double oldY, CallbackInfo ci) {
        if (LavaSwimming.isProtected((LivingEntity) (Object) this)) {
            travelInWater(input, gravity, falling, oldY);
            ci.cancel();
        }
    }
}
