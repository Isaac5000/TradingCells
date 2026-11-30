package com.cosmocraft.trading_cells.feature.electronics.adapters.output.client;

import com.cosmocraft.trading_cells.feature.electronics.adapters.output.ElectronicsRegistrationAdapter;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

public final class ElectronicsClientPlugin {
    private ElectronicsClientPlugin() {}

    public static void register(IEventBus bus) {
        bus.addListener(ElectronicsClientPlugin::registerScreens);
        bus.addListener(ElectronicsClientPlugin::registerRenderers);
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ElectronicsRegistrationAdapter.ENTITY.get(), IndustrialMachineRenderer::new);
    }

    private static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ElectronicsRegistrationAdapter.MENU.get(), IndustrialMachineScreen::new);
        event.register(ElectronicsRegistrationAdapter.COMPACT_MENU.get(), IndustrialMachineScreen::new);
    }
}
