package com.cosmocraft.trading_cells.feature.quarry.adapters.output.client;

import net.neoforged.bus.api.IEventBus;

/** Client-only registration of the quarry feature. */
public final class QuarryClientPlugin {
    private QuarryClientPlugin() {
    }

    public static void register(IEventBus bus) {
        bus.addListener(QuarryClientRegistrationAdapter::onRegisterMenuScreens);
        bus.addListener(QuarryClientRegistrationAdapter::onRegisterRenderers);
    }
}
