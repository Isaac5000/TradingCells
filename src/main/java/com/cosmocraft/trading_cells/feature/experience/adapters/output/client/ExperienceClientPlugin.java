package com.cosmocraft.trading_cells.feature.experience.adapters.output.client;

import net.neoforged.bus.api.IEventBus;

/** Client-only registration of the experience feature. */
public final class ExperienceClientPlugin {
    private ExperienceClientPlugin() {
    }

    public static void register(IEventBus bus) {
        bus.addListener(ExperienceStorageClientRegistrationAdapter::onRegisterMenuScreens);
        bus.addListener(ExperienceStorageClientRegistrationAdapter::onRegisterRenderers);
    }
}
