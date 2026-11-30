package com.cosmocraft.trading_cells.architecture;

import com.cosmocraft.trading_cells.feature.quarry.adapters.input.QuarryBlockEntity;
import com.cosmocraft.trading_cells.feature.quarry.domain.model.QuarryCycle;
import com.cosmocraft.trading_cells.feature.quarry.domain.model.QuarryFortune;
import com.cosmocraft.trading_cells.feature.quarry.domain.model.QuarryRockWeights;
import com.cosmocraft.trading_cells.feature.quarry.domain.model.QuarryUpgradeTier;
import com.cosmocraft.trading_cells.feature.quarry.domain.model.VanillaPickaxeTier;
import com.cosmocraft.trading_cells.shared.machines.domain.model.TimedProcess;

final class QuarryDomainVerification {
    private QuarryDomainVerification() {
    }

    static void verify() {
        verifyQuarryRules();
        require(QuarryRockWeights.split(100).equals(new QuarryRockWeights(80, 20)), "Preserve deep-rock ratio");
        require(QuarryRockWeights.split(7).equals(new QuarryRockWeights(5, 2)), "Preserve remainder");
        require(QuarryRockWeights.split(Integer.MAX_VALUE).equals(new QuarryRockWeights(1_717_986_917, 429_496_730)),
                "Large legal rock weights must not overflow");
        require(QuarryRockWeights.split(Long.MAX_VALUE).equals(new QuarryRockWeights(Integer.MAX_VALUE, 536_870_912)),
                "Unrepresentable totals saturate while preserving the ratio");
    }

    private static void verifyQuarryRules() {
        require(QuarryBlockEntity.OUTPUT_SLOT_COUNT == 27,
                "The unified quarry must always expose twenty-seven output slots");
        require(QuarryFortune.boostSelectionWeight(100, 0) == 100,
                "A quarry without Fortune must keep the base material weight");
        require(QuarryFortune.boostSelectionWeight(100, 3) == 220,
                "Fortune III must boost ore selection independently of Silk Touch");
        require(QuarryCycle.durationTicks(VanillaPickaxeTier.WOODEN.timingPosition(), 0) == 2_400,
                "A wooden pickaxe without speed upgrades must take exactly 120 seconds");
        require(QuarryCycle.durationTicks(VanillaPickaxeTier.NETHERITE.timingPosition(), 0) == 400,
                "A netherite pickaxe without speed upgrades must take exactly 20 seconds");
        require(QuarryCycle.durationTicks(VanillaPickaxeTier.NETHERITE.timingPosition(), 5) == 20,
                "Netherite speed and pickaxe reach the one-second minimum");
        require(QuarryCycle.durationSeconds(2.5D, 0) == 56
                        && QuarryCycle.durationTicks(2.5D, 0) == 1_120,
                "Fractional quarry seconds must be rounded down before conversion to ticks");
        require(QuarryCycle.durationTicks(VanillaPickaxeTier.WOODEN.timingPosition(), 0)
                        > QuarryCycle.durationTicks(VanillaPickaxeTier.GOLDEN.timingPosition(), 0)
                        && QuarryCycle.durationTicks(VanillaPickaxeTier.GOLDEN.timingPosition(), 0)
                        > QuarryCycle.durationTicks(VanillaPickaxeTier.STONE.timingPosition(), 0),
                "The golden pickaxe must keep its low harvest tier despite its high mining speed");
        require(QuarryCycle.durationTicks(VanillaPickaxeTier.IRON.timingPosition(), 5)
                        == QuarryCycle.durationTicks(VanillaPickaxeTier.IRON.timingPosition(), 7),
                "Quarry speed tiers above five must not reduce duration further");
        require(QuarryCycle.durationTicks(7.0D, 0) < QuarryCycle.durationTicks(6.0D, 0),
                "A tier above netherite must still reduce the quarry duration");
        require(QuarryCycle.durationTicks(6.0D, 0) - QuarryCycle.durationTicks(7.0D, 0)
                        > QuarryCycle.durationTicks(7.0D, 0) - QuarryCycle.durationTicks(8.0D, 0)
                        && QuarryCycle.durationTicks(7.0D, 0) - QuarryCycle.durationTicks(8.0D, 0)
                        > QuarryCycle.durationTicks(8.0D, 0) - QuarryCycle.durationTicks(9.0D, 0),
                "Tool tiers above netherite must provide diminishing time reductions");
        require(QuarryCycle.durationTicks(100.0D, 5) >= QuarryCycle.MINIMUM_DURATION_TICKS
                        && QuarryCycle.durationTicks(Double.MAX_VALUE, 5) >= QuarryCycle.MINIMUM_DURATION_TICKS,
                "The modded-pickaxe curve must never become faster than one second");
        for (double tierPosition : new double[] {0.0D, 2.5D, 6.0D, 7.0D, 100.0D}) {
            for (int speedTier = 0; speedTier <= 7; speedTier++) {
                require(QuarryCycle.durationTicks(tierPosition, speedTier) == Math.max(20,
                        (QuarryCycle.durationTicks(tierPosition, 0) + (1 << Math.min(5, speedTier)) - 1) / (1 << Math.min(5, speedTier))),
                        "Speed divides base ticks with ceiling and a minimum of twenty ticks");
            }
        }
        require(QuarryCycle.rescaleProgress(100, 200, 100) == 50,
                "A saved cycle must preserve proportional progress when duration rules change");
        require(QuarryUpgradeTier.DIAMOND.supportsDeepMining()
                        && QuarryUpgradeTier.NETHERITE.supportsDeepMining()
                        && !QuarryUpgradeTier.GOLD.supportsDeepMining(),
                "Deep Mining must only be available with diamond or netherite upgrades");
        require(QuarryCycle.advance(10, 200, false, true).transition()
                        == TimedProcess.Transition.PAUSED,
                "A quarry without valid inputs must pause its progress");
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
