package com.cosmocraft.trading_cells.feature.quarry.adapters.bootstrap;

import com.cosmocraft.trading_cells.feature.quarry.application.port.input.QuarryUseCase;
import com.cosmocraft.trading_cells.feature.quarry.application.service.QuarryService;

/** Local composition root; exposes typed input ports, not concrete services. */
public final class QuarryComposition {
    private QuarryComposition() {
    }

    public static QuarryUseCase quarry() {
        return new QuarryService();
    }
}
