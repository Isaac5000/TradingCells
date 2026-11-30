package com.cosmocraft.trading_cells.feature.experience.adapters.bootstrap;

import com.cosmocraft.trading_cells.feature.experience.adapters.input.ExperienceStorageTooltipEventAdapter;
import com.cosmocraft.trading_cells.feature.experience.adapters.output.ExperienceStorageRegistrationAdapter;
import com.cosmocraft.trading_cells.kernel.PluginDescriptor;
import com.cosmocraft.trading_cells.platform.neoforge.bootstrap.NeoForgePlugin;
import java.util.List;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/** Owns the experience feature's common registration boundary. */
public final class ExperiencePlugin implements NeoForgePlugin {
    @Override
    public PluginDescriptor descriptor() {
        return new PluginDescriptor("experience", List.of(), List.of());
    }

    @Override
    public void registerContent(IEventBus bus) {
        ExperienceStorageRegistrationAdapter.load();
    }

    @Override
    public int listenerPriority() { return 1; }

    @Override
    public void registerListeners(IEventBus bus) {
        ExperienceStorageTooltipEventAdapter.register(bus);
    }

    @Override
    public void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                Capabilities.Fluid.BLOCK,
                ExperienceStorageRegistrationAdapter.BLOCK_ENTITY.get(),
                (storage, side) -> storage.fluidHandler()
        );
    }
}
