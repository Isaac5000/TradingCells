package com.cosmocraft.trading_cells.feature.energy.adapters.output.client;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.environment.FogEnvironment;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import org.joml.Vector4f;
import org.jspecify.annotations.Nullable;

/** Immersion effects scoped to the oil fluid type by NeoForge's camera-height check. */
final class OilFluidClientEffects implements IClientFluidTypeExtensions {
    static final OilFluidClientEffects INSTANCE = new OilFluidClientEffects();
    private static final float VISIBILITY = 2.8F;
    private static final float FOG_START = 0.30F;

    private OilFluidClientEffects() {}

    @Override
    public void modifyFogColor(Camera camera, float partialTick, ClientLevel level,
            int renderDistance, float darkenWorldAmount, Vector4f color) {
        color.set(0.075F, 0.055F, 0.045F, 1.0F);
    }

    @Override
    public void modifyFogRender(Camera camera, @Nullable FogEnvironment environment,
            float renderDistance, float partialTick, FogData fog) {
        // Respect stronger fog already applied by other environments.
        fog.environmentalEnd = Math.min(fog.environmentalEnd, VISIBILITY);
        fog.environmentalStart = Math.min(FOG_START, fog.environmentalEnd * 0.25F);
        fog.skyEnd = Math.min(fog.skyEnd, fog.environmentalEnd);
        fog.cloudEnd = Math.min(fog.cloudEnd, fog.environmentalEnd);
    }
}
