package com.cosmocraft.trading_cells.feature.converter.adapters.bootstrap;

import com.cosmocraft.trading_cells.feature.converter.application.port.input.ConverterUseCase;
import com.cosmocraft.trading_cells.feature.converter.application.service.ConverterService;
import com.cosmocraft.trading_cells.platform.neoforge.config.FeatureSettingsProvider;

/** Local composition root; exposes typed input ports, not concrete services. */
public final class ConverterComposition {
    private ConverterComposition() {
    }

    public static ConverterUseCase converter() {
        return new ConverterService(FeatureSettingsProvider.values());
    }
}
