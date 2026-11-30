package com.cosmocraft.trading_cells.feature.logistics.adapters.output.client;

import net.neoforged.bus.api.IEventBus;

/** Client-only registration of the logistics feature. */
public final class LogisticsClientPlugin {
    private LogisticsClientPlugin() {
    }

    public static void registerGameEvents() {
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(LogisticsPipeClientInteractionAdapter::onRightClickBlock);
    }

    public static void register(IEventBus bus) {
        bus.addListener(LogisticsClientRegistrationAdapter::onRegisterMenuScreens);
    }
}
