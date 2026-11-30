package com.cosmocraft.trading_cells.feature.ironfarm.adapters.output.client;

import net.neoforged.bus.api.IEventBus;

/** Client-only registration of the ironfarm feature. */
public final class IronfarmClientPlugin {
    private IronfarmClientPlugin() {
    }

    public static void register(IEventBus bus) {
        bus.addListener(IronFarmClientRegistrationAdapter::onRegisterMenuScreens);
        bus.addListener(IronFarmClientRegistrationAdapter::onRegisterRenderers);
    }
}
