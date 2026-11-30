package com.cosmocraft.trading_cells.feature.infusion.adapters.bootstrap;

import com.cosmocraft.trading_cells.feature.infusion.adapters.output.ArcaneInfuserRegistrationAdapter;
import com.cosmocraft.trading_cells.kernel.PluginDescriptor;
import com.cosmocraft.trading_cells.platform.neoforge.bootstrap.NeoForgePlugin;
import java.util.List;
import net.neoforged.bus.api.IEventBus;

/** Owns the infusion feature's common registration boundary. */
public final class InfusionPlugin implements NeoForgePlugin {
    @Override
    public PluginDescriptor descriptor() {
        return new PluginDescriptor("infusion", List.of("captures"), List.of());
    }

    @Override
    public void registerContent(IEventBus bus) {
        ArcaneInfuserRegistrationAdapter.load(bus);
    }
}
