package com.cosmocraft.trading_cells.feature.energy.adapters.output.client;

import com.cosmocraft.trading_cells.feature.energy.adapters.minecraft.LavaSwimming;
import net.minecraft.client.Camera;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.material.FogType;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForgeMod;

final class LavaClientEffects {
    private LavaClientEffects() {}

    static void movement(MovementInputUpdateEvent event) {
        var player = event.getEntity();
        // Mirror LocalPlayer's water descent without changing its cached water state.
        if (event.getInput().keyPresses.shift() && player.isInLava() && !player.isInWater()
                && player.isAffectedByFluids() && LavaSwimming.isProtected(player)) {
            player.sinkInFluid(NeoForgeMod.WATER_TYPE.value());
        }
    }

    static void fog(ViewportEvent.RenderFog event) {
        Camera camera = event.getCamera();
        if (event.getType() != FogType.LAVA || !LavaSwimming.isProtected(camera.entity())) {
            return;
        }
        var data = event.getFogData();
        float partialTick = event.getPartialTick();
        // Use the biome/dimension water fog distances, without changing lava's color or fluid tags.
        data.environmentalStart = camera.attributeProbe().getValue(EnvironmentAttributes.WATER_FOG_START_DISTANCE, partialTick);
        data.environmentalEnd = camera.attributeProbe().getValue(EnvironmentAttributes.WATER_FOG_END_DISTANCE, partialTick);
        data.skyEnd = data.environmentalEnd;
        data.cloudEnd = data.environmentalEnd;
    }
}
