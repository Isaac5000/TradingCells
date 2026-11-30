package com.cosmocraft.trading_cells.feature.energy.adapters.output.client;

import com.cosmocraft.trading_cells.feature.energy.adapters.api.StormChargeData;
import com.cosmocraft.trading_cells.feature.energy.adapters.output.EnergyRegistrationAdapter;
import com.cosmocraft.trading_cells.feature.energy.adapters.output.OilRegistration;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.event.RegisterFluidModelsEvent;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

public final class EnergyClientRegistration {
    private EnergyClientRegistration() {}

    public static void register(IEventBus bus) {
        bus.addListener(EnergyClientRegistration::renderers);
        bus.addListener(EnergyClientRegistration::screens);
        bus.addListener(EnergyClientRegistration::oilFluidModels);
        bus.addListener(EnergyClientRegistration::oilFluidExtensions);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(EnergyClientRegistration::tooltip);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(OilRigGuideInteraction::open);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(LavaClientEffects::fog);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(LavaClientEffects::movement);
    }

    public static void oilFluidExtensions(RegisterClientExtensionsEvent event) {
        event.registerFluidType(OilFluidClientEffects.INSTANCE, OilRegistration.TYPE.get());
    }

    public static void oilFluidModels(RegisterFluidModelsEvent event) {
        var still = new Material(Identifier.fromNamespaceAndPath("trading_cells", "block/oil/crude_oil_still"));
        var flowing = new Material(Identifier.fromNamespaceAndPath("trading_cells", "block/oil/crude_oil_flow"));
        event.register(new FluidModel.Unbaked(still, flowing, null, state -> 0xFFFFFFFF),
                OilRegistration.SOURCE, OilRegistration.FLOWING);
    }

    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(OilRegistration.DRILL_ENTITY.get(), OilRigRenderer::new);
        event.registerBlockEntityRenderer(EnergyRegistrationAdapter.STATION_ENTITY.get(),
                StormStationBlockEntityRenderer::new);
    }

    public static void screens(RegisterMenuScreensEvent event) {
        event.register(EnergyRegistrationAdapter.STATION_MENU.get(), StormStationScreen::new);
        event.register(EnergyRegistrationAdapter.GENERATOR_MENU.get(), FuelGeneratorScreen::new);
    }
    public static void tooltip(ItemTooltipEvent event) {
        var stack = event.getItemStack();
        if (stack.is(OilRegistration.DRILL_ITEM.get())) {
            event.getToolTip().add(Component.translatable("tooltip.trading_cells.oil_rig.guide")
                    .withStyle(ChatFormatting.GRAY));
        }
        if (StormChargeData.capacity(stack) == 0) return;
        event.getToolTip().add(Component.translatable("tooltip.trading_cells.storm.charge",
                StormChargeData.charge(stack), StormChargeData.capacity(stack)).withStyle(ChatFormatting.AQUA));
    }
}
