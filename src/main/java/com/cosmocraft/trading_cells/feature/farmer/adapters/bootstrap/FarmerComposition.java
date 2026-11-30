package com.cosmocraft.trading_cells.feature.farmer.adapters.bootstrap;

import com.cosmocraft.trading_cells.feature.farmer.application.port.input.FarmerUseCase;
import com.cosmocraft.trading_cells.feature.farmer.application.service.FarmerService;
import com.cosmocraft.trading_cells.platform.neoforge.config.FeatureSettingsProvider;

/** Local composition root; exposes typed input ports, not concrete services. */
public final class FarmerComposition {
    private FarmerComposition() {
    }

    public static FarmerUseCase farmer() {
        return new FarmerService(FeatureSettingsProvider.values());
    }
}
