package com.cosmocraft.trading_cells.feature.incubators.adapters.output.client;

import net.neoforged.bus.api.IEventBus;

/** Client-only registration of the incubators feature. */
public final class IncubatorsClientPlugin {
    private IncubatorsClientPlugin() {
    }

    public static void register(IEventBus bus) {
        bus.addListener(IncubatorClientRegistrationAdapter::onRegisterMenuScreens);
        bus.addListener(IncubatorClientRegistrationAdapter::onRegisterRenderers);
    }
}
