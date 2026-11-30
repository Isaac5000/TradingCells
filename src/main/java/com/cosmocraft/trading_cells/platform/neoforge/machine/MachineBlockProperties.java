package com.cosmocraft.trading_cells.platform.neoforge.machine;

import com.cosmocraft.trading_cells.platform.neoforge.bootstrap.TradingCells;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;

public final class MachineBlockProperties {
    private MachineBlockProperties() {
    }

    public static BlockBehaviour.Properties villager(String id) {
        return configure(BlockBehaviour.Properties.of(), id, SoundType.METAL);
    }

    /**
     * Non-full-block copper machinery with a real per-shape light-occlusion
     * outline. Unlike generic noOcclusion() machines, this enables
     * BlockState.getOcclusionShape() for shadowing the actual solid frame.
     */
    public static BlockBehaviour.Properties villagerShadowed(String id) {
        return configure(BlockBehaviour.Properties.of(), id, SoundType.METAL,
                1.5F, 6.0F, true);
    }

    public static BlockBehaviour.Properties piglin(String id) {
        return configure(BlockBehaviour.Properties.of(), id, SoundType.STONE);
    }

    public static BlockBehaviour.Properties netherite(String id) {
        return configure(
                BlockBehaviour.Properties.of(),
                id,
                SoundType.NETHERITE_BLOCK,
                5.0F,
                1200.0F
        );
    }

    public static BlockBehaviour.Properties villagerCopyOf(String id, Block source) {
        return configure(BlockBehaviour.Properties.ofFullCopy(source), id, SoundType.METAL);
    }

    public static BlockBehaviour.Properties piglinCopyOf(String id, Block source) {
        return configure(BlockBehaviour.Properties.ofFullCopy(source), id, SoundType.STONE);
    }

    private static BlockBehaviour.Properties configure(
            BlockBehaviour.Properties properties,
            String id,
            SoundType soundType
    ) {
        return configure(properties, id, soundType, 1.5F, 6.0F);
    }

    private static BlockBehaviour.Properties configure(
            BlockBehaviour.Properties properties,
            String id,
            SoundType soundType,
            float destroyTime,
            float explosionResistance
    ) {
        return configure(properties, id, soundType, destroyTime, explosionResistance, false);
    }

    private static BlockBehaviour.Properties configure(
            BlockBehaviour.Properties properties,
            String id,
            SoundType soundType,
            float destroyTime,
            float explosionResistance,
            boolean useDetailedOcclusion
    ) {
        var configured = properties
                .setId(ResourceKey.create(
                        Registries.BLOCK,
                        Identifier.fromNamespaceAndPath(TradingCells.MOD_ID, id)
                ))
                .strength(destroyTime, explosionResistance)
                .sound(soundType)
                .isRedstoneConductor((state, getter, pos) -> false)
                .isSuffocating((state, getter, pos) -> false)
                .isViewBlocking((state, getter, pos, bounds) -> false);
        // The detailed charger supplies its own selective occlusion shape.
        // Keep all other machines unchanged: light travels through their cages.
        return useDetailedOcclusion ? configured : configured.noOcclusion();
    }
}
