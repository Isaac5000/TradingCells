package com.cosmocraft.trading_cells.platform.neoforge.bootstrap;

import com.cosmocraft.trading_cells.feature.breeders.adapters.output.client.BreedersClientPlugin;
import com.cosmocraft.trading_cells.feature.captures.adapters.output.client.CapturesClientPlugin;
import com.cosmocraft.trading_cells.feature.combat.adapters.output.client.CombatClientPlugin;
import com.cosmocraft.trading_cells.feature.converter.adapters.output.client.ConverterClientPlugin;
import com.cosmocraft.trading_cells.feature.electronics.adapters.output.client.ElectronicsClientPlugin;
import com.cosmocraft.trading_cells.feature.energy.adapters.output.client.EnergyClientRegistration;
import com.cosmocraft.trading_cells.feature.experience.adapters.output.client.ExperienceClientPlugin;
import com.cosmocraft.trading_cells.feature.farmer.adapters.output.client.FarmerClientPlugin;
import com.cosmocraft.trading_cells.feature.incubators.adapters.output.client.IncubatorsClientPlugin;
import com.cosmocraft.trading_cells.feature.infusion.adapters.output.client.InfusionClientPlugin;
import com.cosmocraft.trading_cells.feature.ironfarm.adapters.output.client.IronfarmClientPlugin;
import com.cosmocraft.trading_cells.feature.logistics.adapters.output.client.LogisticsClientPlugin;
import com.cosmocraft.trading_cells.feature.mobfarm.adapters.output.client.MobfarmClientPlugin;
import com.cosmocraft.trading_cells.feature.quarry.adapters.output.client.QuarryClientPlugin;
import com.cosmocraft.trading_cells.feature.silktouch.adapters.output.client.SilktouchClientPlugin;
import com.cosmocraft.trading_cells.feature.trader.adapters.output.client.TraderClientPlugin;
import java.util.Map;
import java.util.function.Consumer;
import net.neoforged.bus.api.IEventBus;

/** Client-only hooks for the common plugin graph. */
public final class ClientPluginCatalog {
    private static final Map<String, Consumer<IEventBus>> HOOKS = Map.ofEntries(
            Map.entry("logistics", LogisticsClientPlugin::register),
            Map.entry("breeders", BreedersClientPlugin::register),
            Map.entry("incubators", IncubatorsClientPlugin::register),
            Map.entry("farmer", FarmerClientPlugin::register),
            Map.entry("experience", ExperienceClientPlugin::register),
            Map.entry("infusion", InfusionClientPlugin::register),
            Map.entry("trader", TraderClientPlugin::register),
            Map.entry("ironfarm", IronfarmClientPlugin::register),
            Map.entry("converter", ConverterClientPlugin::register),
            Map.entry("quarry", QuarryClientPlugin::register),
            Map.entry("mobfarm", MobfarmClientPlugin::register),
            Map.entry("combat", CombatClientPlugin::register),
            Map.entry("energy", EnergyClientRegistration::register),
            Map.entry("electronics", ElectronicsClientPlugin::register),
            Map.entry("captures", CapturesClientPlugin::register),
            Map.entry("silktouch", SilktouchClientPlugin::register));
    private ClientPluginCatalog() {
    }
    public static void register(IEventBus bus) {
        if (!PluginCatalog.order().containsAll(HOOKS.keySet())) {
            throw new IllegalStateException("Client hook without a common plugin");
        }
        for (String id : PluginCatalog.order()) {
            var hook = HOOKS.get(id);
            if (hook != null) hook.accept(bus);
        }
    }
}
