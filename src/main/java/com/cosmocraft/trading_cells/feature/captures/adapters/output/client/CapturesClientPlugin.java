package com.cosmocraft.trading_cells.feature.captures.adapters.output.client;

import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterSpecialModelRendererEvent;

/** Client-only registration of the captures feature. */
public final class CapturesClientPlugin {
    private CapturesClientPlugin() {
    }

    public static void register(IEventBus bus) {
        bus.addListener(CapturesClientPlugin::registerSpecialModels);
    }
    private static void registerSpecialModels(net.neoforged.neoforge.client.event.RegisterSpecialModelRendererEvent event) {
        event.register(net.minecraft.resources.Identifier.fromNamespaceAndPath("trading_cells", "villager_capturer"), VillagerCapturerItemRenderSupport.Default.Unbaked.MAP_CODEC);
        event.register(net.minecraft.resources.Identifier.fromNamespaceAndPath("trading_cells", "villager_capturer_gui"), VillagerCapturerItemRenderSupport.Gui.Unbaked.MAP_CODEC);
        event.register(net.minecraft.resources.Identifier.fromNamespaceAndPath("trading_cells", "villager_capturer_fixed"), VillagerCapturerItemRenderSupport.Fixed.Unbaked.MAP_CODEC);
        event.register(net.minecraft.resources.Identifier.fromNamespaceAndPath("trading_cells", "villager_capturer_on_shelf"), VillagerCapturerItemRenderSupport.OnShelf.Unbaked.MAP_CODEC);
        event.register(net.minecraft.resources.Identifier.fromNamespaceAndPath("trading_cells", "villager_capturer_third_person"), VillagerCapturerItemRenderSupport.ThirdPerson.Unbaked.MAP_CODEC);
        event.register(net.minecraft.resources.Identifier.fromNamespaceAndPath("trading_cells", "villager_capturer_first_person"), VillagerCapturerItemRenderSupport.FirstPerson.Unbaked.MAP_CODEC);
        event.register(net.minecraft.resources.Identifier.fromNamespaceAndPath("trading_cells", "piglin_capturer"), PiglinCapturerItemRenderSupport.Default.Unbaked.MAP_CODEC);
        event.register(net.minecraft.resources.Identifier.fromNamespaceAndPath("trading_cells", "piglin_capturer_gui"), PiglinCapturerItemRenderSupport.Gui.Unbaked.MAP_CODEC);
        event.register(net.minecraft.resources.Identifier.fromNamespaceAndPath("trading_cells", "piglin_capturer_fixed"), PiglinCapturerItemRenderSupport.Fixed.Unbaked.MAP_CODEC);
        event.register(net.minecraft.resources.Identifier.fromNamespaceAndPath("trading_cells", "piglin_capturer_on_shelf"), PiglinCapturerItemRenderSupport.OnShelf.Unbaked.MAP_CODEC);
        event.register(net.minecraft.resources.Identifier.fromNamespaceAndPath("trading_cells", "piglin_capturer_third_person"), PiglinCapturerItemRenderSupport.ThirdPerson.Unbaked.MAP_CODEC);
        event.register(net.minecraft.resources.Identifier.fromNamespaceAndPath("trading_cells", "piglin_capturer_first_person"), PiglinCapturerItemRenderSupport.FirstPerson.Unbaked.MAP_CODEC);
    }
}
