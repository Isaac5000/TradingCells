package com.cosmocraft.trading_cells.platform.neoforge.bootstrap;

import com.cosmocraft.trading_cells.feature.breeders.adapters.bootstrap.BreedersPlugin;
import com.cosmocraft.trading_cells.feature.captures.adapters.bootstrap.CapturesPlugin;
import com.cosmocraft.trading_cells.feature.combat.adapters.bootstrap.CombatPlugin;
import com.cosmocraft.trading_cells.feature.converter.adapters.bootstrap.ConverterPlugin;
import com.cosmocraft.trading_cells.feature.electronics.adapters.bootstrap.ElectronicsPlugin;
import com.cosmocraft.trading_cells.feature.energy.adapters.bootstrap.EnergyPlugin;
import com.cosmocraft.trading_cells.feature.experience.adapters.bootstrap.ExperiencePlugin;
import com.cosmocraft.trading_cells.feature.farmer.adapters.bootstrap.FarmerPlugin;
import com.cosmocraft.trading_cells.feature.incubators.adapters.bootstrap.IncubatorsPlugin;
import com.cosmocraft.trading_cells.feature.infusion.adapters.bootstrap.InfusionPlugin;
import com.cosmocraft.trading_cells.feature.ironfarm.adapters.bootstrap.IronfarmPlugin;
import com.cosmocraft.trading_cells.feature.logistics.adapters.bootstrap.LogisticsPlugin;
import com.cosmocraft.trading_cells.feature.mobfarm.adapters.bootstrap.MobfarmPlugin;
import com.cosmocraft.trading_cells.feature.quarry.adapters.bootstrap.QuarryPlugin;
import com.cosmocraft.trading_cells.feature.silktouch.adapters.bootstrap.SilktouchPlugin;
import com.cosmocraft.trading_cells.feature.trader.adapters.bootstrap.TraderPlugin;
import com.cosmocraft.trading_cells.kernel.PluginDescriptor;
import com.cosmocraft.trading_cells.kernel.PluginPlan;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/** Composition root. All bundled plugins stay registered to preserve world IDs. */
public final class PluginCatalog {
    private static final List<NeoForgePlugin> BUNDLED = List.of(
            new EnergyPlugin(),
            new ElectronicsPlugin(),
            new CombatPlugin(),
            new CapturesPlugin(),
            new TraderPlugin(),
            new ConverterPlugin(),
            new BreedersPlugin(),
            new IncubatorsPlugin(),
            new InfusionPlugin(),
            new ExperiencePlugin(),
            new LogisticsPlugin(),
            new FarmerPlugin(),
            new IronfarmPlugin(),
            new MobfarmPlugin(),
            new SilktouchPlugin(),
            new QuarryPlugin());
    private static final List<NeoForgePlugin> ORDERED;
    private static final List<String> ORDER;

    static {
        Map<String, NeoForgePlugin> index = new LinkedHashMap<>();
        List<PluginDescriptor> descriptors = new ArrayList<>(BUNDLED.size());
        for (NeoForgePlugin plugin : BUNDLED) {
            PluginDescriptor descriptor = plugin.descriptor();
            descriptors.add(descriptor);
            index.putIfAbsent(descriptor.id(), plugin);
        }
        ORDER = PluginPlan.resolve(descriptors);
        ORDERED = ORDER.stream().map(index::get).toList();
    }

    private PluginCatalog() {
    }

    public static List<String> order() {
        return ORDER;
    }

    public static void registerContent(IEventBus bus) {
        for (NeoForgePlugin plugin : ORDERED) {
            plugin.registerContent(bus);
        }
    }

    public static void registerListeners(IEventBus bus) {
        // Stable sort preserves the existing tooltip order.
        ORDERED.stream()
                .sorted(Comparator.comparingInt(NeoForgePlugin::listenerPriority))
                .forEach(plugin -> plugin.registerListeners(bus));
    }

    public static void registerGameEvents() {
        for (NeoForgePlugin plugin : ORDERED) {
            plugin.registerGameEvents();
        }
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        for (NeoForgePlugin plugin : ORDERED) {
            plugin.registerCapabilities(event);
        }
    }
}
