package com.cosmocraft.trading_cells.platform.neoforge.client.particle;

import com.cosmocraft.trading_cells.platform.neoforge.registration.Registration;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.TerrainParticle;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.extensions.common.IClientBlockExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/** Client-only cap for the mod's composite selection shapes. */
public final class BlockBreakParticleExtensions implements IClientBlockExtensions {
    private static final BlockBreakParticleExtensions INSTANCE = new BlockBreakParticleExtensions();

    private BlockBreakParticleExtensions() {}

    public static void register(RegisterClientExtensionsEvent event) {
        // Register once, leaving any explicit block-specific extensions in charge.
        for (var entry : Registration.BLOCKS.getEntries()) {
            var block = entry.get();
            if (!event.isBlockRegistered(block)) {
                event.registerBlock(INSTANCE, block);
            }
        }
    }

    @Override
    public boolean addDestroyEffects(BlockState state, Level level, BlockPos pos, ParticleEngine manager) {
        if (!state.shouldSpawnTerrainParticles()) {
            return true;
        }
        if (!(level instanceof ClientLevel client)) {
            return false;
        }
        var shape = state.getShape(client, pos);
        return BlockBreakParticleSampler.sample(consumer -> shape.forAllBoxes(consumer::accept), (x, y, z, vx, vy, vz) ->
                manager.add(new TerrainParticle(client, pos.getX() + x, pos.getY() + y, pos.getZ() + z,
                        vx, vy, vz, state, pos).updateSprite(state, pos)));
    }
}
