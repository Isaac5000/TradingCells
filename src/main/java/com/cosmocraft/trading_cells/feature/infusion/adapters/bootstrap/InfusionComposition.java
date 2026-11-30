package com.cosmocraft.trading_cells.feature.infusion.adapters.bootstrap;

import com.cosmocraft.trading_cells.feature.infusion.application.port.input.ArcaneInfusionUseCase;
import com.cosmocraft.trading_cells.feature.infusion.application.service.ArcaneInfusionService;

/** Local composition root; exposes typed input ports, not concrete services. */
public final class InfusionComposition {
    private InfusionComposition() {
    }
    private static final ArcaneInfusionUseCase ARCANE_INFUSION = new ArcaneInfusionService();

    public static ArcaneInfusionUseCase arcaneInfusion() {
        return ARCANE_INFUSION;
    }
}
