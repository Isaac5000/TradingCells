package com.cosmocraft.trading_cells.feature.captures.adapters.bootstrap;

import com.cosmocraft.trading_cells.feature.captures.application.port.input.CaptureUseCase;
import com.cosmocraft.trading_cells.feature.captures.application.service.CaptureService;
import com.cosmocraft.trading_cells.platform.neoforge.config.FeatureSettingsProvider;

/** Local composition root; exposes typed input ports, not concrete services. */
public final class CapturesComposition {
    private CapturesComposition() {
    }
    private static final CaptureUseCase CAPTURES = new CaptureService(
            () -> FeatureSettingsProvider.values().capturerDurability()
    );

    public static CaptureUseCase captures() {
        return CAPTURES;
    }
}
