package com.cosmocraft.trading_cells.feature.breeders.adapters.output.client;

import com.cosmocraft.trading_cells.feature.breeders.adapters.output.BreederRegistrationAdapter;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Client-only registration of the breeders feature. */
public final class BreedersClientPlugin {
    private BreedersClientPlugin() {
    }

    public static void register(IEventBus bus) {
        bus.addListener(BreederClientRegistrationAdapter::onRegisterMenuScreens);
        bus.addListener(BreedersClientPlugin::registerBlockEntityRenderers);
    }
    private static void registerBlockEntityRenderers(net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(
                BreederRegistrationAdapter.VILLAGER_BREEDER_BLOCK_ENTITY.get(),
                BreederBlockEntityRenderer::new
        );
        event.registerBlockEntityRenderer(
                BreederRegistrationAdapter.PIGLIN_BREEDER_BLOCK_ENTITY.get(),
                BreederBlockEntityRenderer::new
        );
    }
}
