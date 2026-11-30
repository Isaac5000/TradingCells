package com.cosmocraft.trading_cells.feature.energy.adapters.mixin;

import com.cosmocraft.trading_cells.feature.energy.adapters.minecraft.LavaSwimming;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
abstract class LavaIgnitionMixin {
    @Inject(method = "lavaIgnite", at = @At("HEAD"), cancellable = true)
    private void tradingCells$protectedLavaDoesNotIgnite(CallbackInfo ci) {
        Entity entity = (Entity) (Object) this;
        if (LavaSwimming.isProtected(entity)) {
            entity.clearFire();
            entity.setSharedFlagOnFire(false);
            ci.cancel();
        }
    }
}
