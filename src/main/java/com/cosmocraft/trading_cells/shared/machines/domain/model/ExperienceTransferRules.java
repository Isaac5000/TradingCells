package com.cosmocraft.trading_cells.shared.machines.domain.model;

/** Shared pure XP transfer policy; independent of storage, infusion and machine adapters. */
public final class ExperienceTransferRules {
    private ExperienceTransferRules() {}

    public static int depositLevels(
            int playerLevel,
            float playerProgress,
            int storedPoints,
            int capacity,
            int requestedLevels
    ) {
        if (requestedLevels <= 0) {
            return 0;
        }
        int currentPoints = MinecraftExperience.totalPoints(playerLevel, playerProgress);
        int targetPoints = requestedLevels >= playerLevel
                ? 0
                : MinecraftExperience.pointsAtLevelWithProgress(playerLevel - requestedLevels, playerProgress);
        return transferable(
                (long) currentPoints - targetPoints,
                (long) Math.max(0, capacity) - Math.max(0, storedPoints)
        );
    }

    public static int depositAll(int playerLevel, float playerProgress, int storedPoints, int capacity) {
        return transferable(
                MinecraftExperience.totalPoints(playerLevel, playerProgress),
                (long) Math.max(0, capacity) - Math.max(0, storedPoints)
        );
    }

    public static int withdrawLevels(
            int playerLevel,
            float playerProgress,
            int storedPoints,
            int requestedLevels
    ) {
        if (requestedLevels <= 0 || storedPoints <= 0) {
            return 0;
        }
        int currentPoints = MinecraftExperience.totalPoints(playerLevel, playerProgress);
        long requestedTargetLevel = (long) Math.max(0, playerLevel) + requestedLevels;
        int targetLevel = requestedTargetLevel >= Integer.MAX_VALUE
                ? Integer.MAX_VALUE
                : (int) requestedTargetLevel;
        int targetPoints = MinecraftExperience.pointsAtLevelWithProgress(targetLevel, playerProgress);
        return transferable((long) targetPoints - currentPoints, storedPoints);
    }

    public static int withdrawAll(int playerLevel, float playerProgress, int storedPoints) {
        int playerPoints = MinecraftExperience.totalPoints(playerLevel, playerProgress);
        return transferable(storedPoints, (long) Integer.MAX_VALUE - playerPoints);
    }

    private static int transferable(long requestedPoints, long availablePoints) {
        if (requestedPoints <= 0 || availablePoints <= 0) {
            return 0;
        }
        return (int) Math.min(Integer.MAX_VALUE, Math.min(requestedPoints, availablePoints));
    }
}
