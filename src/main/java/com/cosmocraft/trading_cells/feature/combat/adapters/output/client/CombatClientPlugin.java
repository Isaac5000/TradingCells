package com.cosmocraft.trading_cells.feature.combat.adapters.output.client;

import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterSpecialModelRendererEvent;

/** Client-only registration of the combat feature. */
public final class CombatClientPlugin {
    private CombatClientPlugin() {
    }

    public static void register(IEventBus bus) {
        bus.addListener((net.neoforged.neoforge.client.event.RegisterSpecialModelRendererEvent event) ->
                    event.register(net.minecraft.resources.Identifier.fromNamespaceAndPath("trading_cells", "storm_shard_charge"),
                            com.cosmocraft.trading_cells.feature.combat.adapters.output.client.StormShardItemRenderSupport.Unbaked.MAP_CODEC));
        bus.addListener((net.neoforged.neoforge.client.event.RegisterItemModelsEvent event) ->
                    event.register(net.minecraft.resources.Identifier.fromNamespaceAndPath("trading_cells", "storm_shard_animated"),
                            com.cosmocraft.trading_cells.feature.combat.adapters.output.client.StormShardItemModel.Unbaked.CODEC));
    }
}
