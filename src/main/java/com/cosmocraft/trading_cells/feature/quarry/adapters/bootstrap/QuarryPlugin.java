package com.cosmocraft.trading_cells.feature.quarry.adapters.bootstrap;

import com.cosmocraft.trading_cells.feature.quarry.adapters.input.QuarryTooltipEventAdapter;
import com.cosmocraft.trading_cells.feature.quarry.adapters.output.QuarryRegistrationAdapter;
import com.cosmocraft.trading_cells.kernel.PluginDescriptor;
import com.cosmocraft.trading_cells.platform.neoforge.bootstrap.NeoForgePlugin;
import java.util.List;
import net.neoforged.bus.api.IEventBus;

/** Owns the quarry feature's common registration boundary. */
public final class QuarryPlugin implements NeoForgePlugin {
    @Override
    public PluginDescriptor descriptor() {
        return new PluginDescriptor("quarry", List.of("captures"), List.of());
    }

    @Override
    public void registerContent(IEventBus bus) {
        QuarryRegistrationAdapter.load(bus);
    }

    @Override
    public int listenerPriority() { return 2; }

    @Override
    public void registerListeners(IEventBus bus) {
        QuarryTooltipEventAdapter.register(bus);
    }
}
