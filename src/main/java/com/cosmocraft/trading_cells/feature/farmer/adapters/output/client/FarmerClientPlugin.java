package com.cosmocraft.trading_cells.feature.farmer.adapters.output.client;

import net.neoforged.bus.api.IEventBus;

/** Client-only registration of the farmer feature. */
public final class FarmerClientPlugin {
    private FarmerClientPlugin() {
    }

    public static void register(IEventBus bus) {
        bus.addListener(FarmerClientRegistrationAdapter::onRegisterMenuScreens);
        bus.addListener(FarmerClientRegistrationAdapter::onRegisterRenderers);
    }
}
