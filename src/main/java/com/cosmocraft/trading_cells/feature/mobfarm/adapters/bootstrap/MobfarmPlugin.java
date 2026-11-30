package com.cosmocraft.trading_cells.feature.mobfarm.adapters.bootstrap;

import com.cosmocraft.trading_cells.feature.mobfarm.adapters.output.MobFarmRegistrationAdapter;
import com.cosmocraft.trading_cells.kernel.PluginDescriptor;
import com.cosmocraft.trading_cells.platform.neoforge.bootstrap.NeoForgePlugin;
import java.util.List;
import net.neoforged.bus.api.IEventBus;

/** Owns the mobfarm feature's common registration boundary. */
public final class MobfarmPlugin implements NeoForgePlugin {
    @Override
    public PluginDescriptor descriptor() {
        return new PluginDescriptor("mobfarm", List.of("captures", "combat"), List.of());
    }

    @Override
    public void registerContent(IEventBus bus) {
        MobFarmRegistrationAdapter.load(bus);
    }
}
