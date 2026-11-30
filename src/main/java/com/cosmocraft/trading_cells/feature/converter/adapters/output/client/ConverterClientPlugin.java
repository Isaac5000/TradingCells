package com.cosmocraft.trading_cells.feature.converter.adapters.output.client;

import net.neoforged.bus.api.IEventBus;

/** Client-only registration of the converter feature. */
public final class ConverterClientPlugin {
    private ConverterClientPlugin() {
    }

    public static void register(IEventBus bus) {
        bus.addListener(ConverterClientRegistrationAdapter::onRegisterMenuScreens);
        bus.addListener(ConverterClientRegistrationAdapter::onRegisterRenderers);
    }
}
