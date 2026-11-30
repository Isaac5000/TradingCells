package com.cosmocraft.trading_cells.feature.captures.adapters.bootstrap;

import com.cosmocraft.trading_cells.feature.captures.adapters.output.CaptureRegistrationAdapter;
import com.cosmocraft.trading_cells.kernel.PluginDescriptor;
import com.cosmocraft.trading_cells.platform.neoforge.bootstrap.NeoForgePlugin;
import java.util.List;
import net.neoforged.bus.api.IEventBus;

/** Owns the captures feature's common registration boundary. */
public final class CapturesPlugin implements NeoForgePlugin {
    @Override
    public PluginDescriptor descriptor() {
        return new PluginDescriptor("captures", List.of(), List.of());
    }

    @Override
    public void registerContent(IEventBus bus) {
        CaptureRegistrationAdapter.load();
    }
}
