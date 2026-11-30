package com.cosmocraft.trading_cells.feature.logistics.adapters.bootstrap;

import com.cosmocraft.trading_cells.feature.logistics.adapters.output.LogisticsRegistrationAdapter;
import com.cosmocraft.trading_cells.kernel.PluginDescriptor;
import com.cosmocraft.trading_cells.platform.neoforge.bootstrap.NeoForgePlugin;
import java.util.List;
import net.neoforged.bus.api.IEventBus;

/** Owns the logistics feature's common registration boundary. */
public final class LogisticsPlugin implements NeoForgePlugin {
    @Override
    public PluginDescriptor descriptor() {
        return new PluginDescriptor("logistics", List.of(), List.of());
    }

    @Override
    public void registerContent(IEventBus bus) {
        LogisticsRegistrationAdapter.load(bus);
    }
}
