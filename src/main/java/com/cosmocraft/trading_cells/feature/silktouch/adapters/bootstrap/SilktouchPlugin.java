package com.cosmocraft.trading_cells.feature.silktouch.adapters.bootstrap;

import com.cosmocraft.trading_cells.feature.silktouch.adapters.output.SilkTouchTwoRegistrationAdapter;
import com.cosmocraft.trading_cells.kernel.PluginDescriptor;
import com.cosmocraft.trading_cells.platform.neoforge.bootstrap.NeoForgePlugin;
import java.util.List;
import net.neoforged.bus.api.IEventBus;

/** Owns the silktouch feature's common registration boundary. */
public final class SilktouchPlugin implements NeoForgePlugin {
    @Override
    public PluginDescriptor descriptor() {
        return new PluginDescriptor("silktouch", List.of(), List.of());
    }

    @Override
    public void registerContent(IEventBus bus) {
        SilkTouchTwoRegistrationAdapter.load();
    }
}
