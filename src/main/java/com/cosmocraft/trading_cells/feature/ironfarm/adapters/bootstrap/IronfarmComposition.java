package com.cosmocraft.trading_cells.feature.ironfarm.adapters.bootstrap;

import com.cosmocraft.trading_cells.feature.ironfarm.application.port.input.IronFarmUseCase;
import com.cosmocraft.trading_cells.feature.ironfarm.application.service.IronFarmService;
import com.cosmocraft.trading_cells.platform.neoforge.config.FeatureSettingsProvider;

/** Local composition root; exposes typed input ports, not concrete services. */
public final class IronfarmComposition {
    private IronfarmComposition() {
    }

    public static IronFarmUseCase ironFarm() {
        return new IronFarmService(FeatureSettingsProvider.values());
    }
}
