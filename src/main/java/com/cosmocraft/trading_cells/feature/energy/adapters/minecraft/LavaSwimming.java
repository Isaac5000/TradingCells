package com.cosmocraft.trading_cells.feature.energy.adapters.minecraft;

import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/** The same eligibility rule on the server and the rendering client. */
public final class LavaSwimming {
    private LavaSwimming() {}

    public static boolean isProtected(Entity entity) {
        return entity instanceof Player player && (player.hasEffect(MobEffects.FIRE_RESISTANCE)
                || player.fireImmune());
    }
}
