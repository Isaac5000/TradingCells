package com.cosmocraft.trading_cells.feature.incubators.adapters.bootstrap;

import com.cosmocraft.trading_cells.feature.incubators.application.port.input.IncubatorUseCase;
import com.cosmocraft.trading_cells.feature.incubators.application.service.IncubatorService;
import com.cosmocraft.trading_cells.platform.neoforge.config.FeatureSettingsProvider;

/** Local composition root; exposes typed input ports, not concrete services. */
public final class IncubatorsComposition {
    private IncubatorsComposition() {
    }

    public static IncubatorUseCase incubator() {
        return new IncubatorService(FeatureSettingsProvider.values());
    }
}
