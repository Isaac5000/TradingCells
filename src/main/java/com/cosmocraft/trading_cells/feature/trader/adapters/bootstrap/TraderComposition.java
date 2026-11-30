package com.cosmocraft.trading_cells.feature.trader.adapters.bootstrap;

import com.cosmocraft.trading_cells.feature.trader.application.port.input.AutotraderUseCase;
import com.cosmocraft.trading_cells.feature.trader.application.port.input.PiglinBarterUseCase;
import com.cosmocraft.trading_cells.feature.trader.application.port.input.VillagerTraderUseCase;
import com.cosmocraft.trading_cells.feature.trader.application.service.AutotraderService;
import com.cosmocraft.trading_cells.feature.trader.application.service.PiglinBarterService;
import com.cosmocraft.trading_cells.feature.trader.application.service.VillagerTraderService;
import com.cosmocraft.trading_cells.platform.neoforge.config.FeatureSettingsProvider;

/** Local composition root; exposes typed input ports, not concrete services. */
public final class TraderComposition {
    private TraderComposition() {
    }

    public static AutotraderUseCase autotrader() {
        return new AutotraderService(FeatureSettingsProvider.values());
    }

    public static VillagerTraderUseCase villagerTrader() {
        return new VillagerTraderService(FeatureSettingsProvider.values());
    }

    public static PiglinBarterUseCase piglinBarter() {
        return new PiglinBarterService(FeatureSettingsProvider.values());
    }
}
