package com.cosmocraft.trading_cells.feature.infusion.adapters.output.client;

import net.neoforged.bus.api.IEventBus;

/** Client-only registration of the infusion feature. */
public final class InfusionClientPlugin {
    private InfusionClientPlugin() {
    }

    public static void register(IEventBus bus) {
        bus.addListener(ArcaneInfuserClientRegistrationAdapter::onRegisterMenuScreens);
        bus.addListener(ArcaneInfuserClientRegistrationAdapter::onRegisterRenderers);
    }
}
