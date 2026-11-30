package com.cosmocraft.trading_cells.feature.infusion.application.service;

import com.cosmocraft.trading_cells.feature.infusion.application.port.input.ArcaneInfusionUseCase;
import com.cosmocraft.trading_cells.feature.infusion.domain.model.ArcaneInfusionAttempt;
import com.cosmocraft.trading_cells.feature.infusion.domain.model.ArcaneInfusionDecision;
import com.cosmocraft.trading_cells.shared.machines.domain.model.ExperienceTransferRules;

public final class ArcaneInfusionService implements ArcaneInfusionUseCase {
    @Override
    public ArcaneInfusionDecision evaluate(ArcaneInfusionAttempt attempt) {
        return attempt.decision();
    }

    @Override
    public int depositLevels(int playerLevel, float playerProgress, int storedPoints,
                             int capacity, int requestedLevels) {
        return ExperienceTransferRules.depositLevels(playerLevel, playerProgress, storedPoints, capacity, requestedLevels);
    }

    @Override
    public int depositAll(int playerLevel, float playerProgress, int storedPoints, int capacity) {
        return ExperienceTransferRules.depositAll(playerLevel, playerProgress, storedPoints, capacity);
    }

    @Override
    public int withdrawLevels(int playerLevel, float playerProgress, int storedPoints, int requestedLevels) {
        return ExperienceTransferRules.withdrawLevels(playerLevel, playerProgress, storedPoints, requestedLevels);
    }

    @Override
    public int withdrawAll(int playerLevel, float playerProgress, int storedPoints) {
        return ExperienceTransferRules.withdrawAll(playerLevel, playerProgress, storedPoints);
    }
}
