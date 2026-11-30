package com.cosmocraft.trading_cells.feature.energy.adapters.minecraft;

import com.cosmocraft.trading_cells.feature.energy.adapters.output.OilRegistration;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/** Bounded local generation: sealed ten-source pockets or one bedrock reservoir. */
public record OilDepositFeature(boolean deep) implements Feature {
    public static final MapCodec<OilDepositFeature> CODEC =
            Codec.BOOL.fieldOf("deep").xmap(OilDepositFeature::new, OilDepositFeature::deep);

    @Override public MapCodec<OilDepositFeature> codec() { return CODEC; }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        return deep ? placeDeep(level, origin) : placePocket(level, origin);
    }

    private static boolean placeDeep(WorldGenLevel level, BlockPos origin) {
        int bottom = level.getMinY();
        // Never replace the bottommost bedrock layer or create an opening to the void.
        for (int y = bottom + 4; y > bottom; y--) {
            BlockPos pos = new BlockPos(origin.getX(), y, origin.getZ());
            if (level.getBlockState(pos).is(Blocks.BEDROCK)
                    && !level.getBlockState(pos.above()).is(Blocks.BEDROCK)
                    && level.getFluidState(pos.above()).isEmpty()
                    && level.ensureCanWrite(pos)) {
                return level.setBlock(pos, OilRegistration.DEPOSIT.get().defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        return false;
    }

    private static boolean placePocket(WorldGenLevel level, BlockPos origin) {
        int localX = Math.floorMod(origin.getX(), 16);
        int localZ = Math.floorMod(origin.getZ(), 16);
        if (localX < 2 || localX > 13 || localZ < 2 || localZ > 13
                || origin.getY() <= level.getMinY() + 5 || origin.getY() + 2 >= level.getMaxY()) {
            return false;
        }
        // Check the entire shell before any writes. Never overwrite ores, caves,
        // other fluids, structures or a neighboring chunk.
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -1; dy <= 2; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    BlockPos pos = origin.offset(dx, dy, dz);
                    if (!level.ensureCanWrite(pos) || !level.getBlockState(pos).is(BlockTags.BASE_STONE_OVERWORLD)
                            || !level.getFluidState(pos).isEmpty()) {
                        return false;
                    }
                }
            }
        }
        for (int dy = 0; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (Math.abs(dx) + Math.abs(dz) <= 1) {
                        level.setBlock(origin.offset(dx, dy, dz), OilRegistration.OIL.get().defaultBlockState(),
                                Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
        return true;
    }
}
