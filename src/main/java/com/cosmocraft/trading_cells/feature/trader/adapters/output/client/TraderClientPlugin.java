package com.cosmocraft.trading_cells.feature.trader.adapters.output.client;

import com.cosmocraft.trading_cells.feature.trader.adapters.output.TraderRegistrationAdapter;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Client-only registration of the trader feature. */
public final class TraderClientPlugin {
    private TraderClientPlugin() {
    }

    public static void register(IEventBus bus) {
        bus.addListener(AutotraderClientRegistrationAdapter::onRegisterMenuScreens);
        bus.addListener(VillagerTradingCellClientRegistrationAdapter::onRegisterMenuScreens);
        bus.addListener(NetheritePiglinBarteringCellClientRegistrationAdapter::onRegisterMenuScreens);
        bus.addListener(NetheritePiglinBarteringCellClientRegistrationAdapter::onRegisterRenderers);
        bus.addListener(AutotraderClientRegistrationAdapter::onRegisterRenderers);
        bus.addListener(TraderClientPlugin::registerBlockEntityRenderers);
    }
    private static void registerBlockEntityRenderers(net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(
                TraderRegistrationAdapter.VILLAGER_TRADING_CELL_BLOCK_ENTITY.get(),
                TradingCellBlockEntityRenderer::new
        );
        event.registerBlockEntityRenderer(
                TraderRegistrationAdapter.PIGLIN_BARTERING_CELL_BLOCK_ENTITY.get(),
                PiglinBarteringCellBlockEntityRenderer::new
        );
    }
}
