package com.cosmocraft.trading_cells.feature.silktouch.adapters.output.client;

import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterSpecialModelRendererEvent;

/** Client-only registration of the silktouch feature. */
public final class SilktouchClientPlugin {
    private SilktouchClientPlugin() {
    }

    public static void register(IEventBus bus) {
        bus.addListener(SilktouchClientPlugin::registerSpecialModels);
    }
    private static void registerSpecialModels(net.neoforged.neoforge.client.event.RegisterSpecialModelRendererEvent event) {
        event.register(net.minecraft.resources.Identifier.fromNamespaceAndPath("trading_cells", "preserved_spawner_entity"), PreservedSpawnerItemRenderSupport.Unbaked.MAP_CODEC);
    }
}
