package com.cosmocraft.trading_cells.feature.experience.adapters.bootstrap;

import com.cosmocraft.trading_cells.feature.experience.application.port.input.ExperienceStorageUseCase;
import com.cosmocraft.trading_cells.feature.experience.application.service.ExperienceStorageService;

/** Local composition root; exposes typed input ports, not concrete services. */
public final class ExperienceComposition {
    private ExperienceComposition() {
    }
    private static final ExperienceStorageUseCase EXPERIENCE_STORAGE = new ExperienceStorageService();

    public static ExperienceStorageUseCase experienceStorage() {
        return EXPERIENCE_STORAGE;
    }
}
