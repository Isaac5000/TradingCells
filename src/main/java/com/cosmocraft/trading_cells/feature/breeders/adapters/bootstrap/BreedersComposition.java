package com.cosmocraft.trading_cells.feature.breeders.adapters.bootstrap;

import com.cosmocraft.trading_cells.feature.breeders.application.port.input.BreederUseCase;
import com.cosmocraft.trading_cells.feature.breeders.application.service.BreederService;
import com.cosmocraft.trading_cells.platform.neoforge.config.FeatureSettingsProvider;

/** Local composition root; exposes typed input ports, not concrete services. */
public final class BreedersComposition {
    private BreedersComposition() {
    }

    public static BreederUseCase breeder() {
        return new BreederService(FeatureSettingsProvider.values());
    }
}
