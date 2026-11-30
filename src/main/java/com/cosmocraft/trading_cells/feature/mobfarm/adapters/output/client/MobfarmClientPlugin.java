package com.cosmocraft.trading_cells.feature.mobfarm.adapters.output.client;

import net.neoforged.bus.api.IEventBus;

/** Client-only registration of the mobfarm feature. */
public final class MobfarmClientPlugin {
    private MobfarmClientPlugin() {
    }

    public static void register(IEventBus bus) {
        bus.addListener(MobFarmClientRegistrationAdapter::onRegisterMenuScreens);
        bus.addListener(MobFarmClientRegistrationAdapter::onRegisterRenderers);
        bus.addListener(MobFarmClientRegistrationAdapter::onRegisterRenderStateModifiers);
        bus.addListener(MobFarmClientRegistrationAdapter::onRegisterSpecialModelRenderers);
        bus.addListener(MobFarmClientRegistrationAdapter::onRegisterModelProperties);
    }
}
