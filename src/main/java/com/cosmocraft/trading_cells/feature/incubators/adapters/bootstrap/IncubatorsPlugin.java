package com.cosmocraft.trading_cells.feature.incubators.adapters.bootstrap;

import com.cosmocraft.trading_cells.feature.incubators.adapters.output.IncubatorRegistrationAdapter;
import com.cosmocraft.trading_cells.kernel.PluginDescriptor;
import com.cosmocraft.trading_cells.platform.neoforge.bootstrap.NeoForgePlugin;
import com.cosmocraft.trading_cells.platform.neoforge.machine.PortableMachineItemHandler;
import java.util.List;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/** Owns the incubators feature's common registration boundary. */
public final class IncubatorsPlugin implements NeoForgePlugin {
    @Override
    public PluginDescriptor descriptor() {
        return new PluginDescriptor("incubators", List.of("captures"), List.of());
    }

    @Override
    public void registerContent(IEventBus bus) {
        IncubatorRegistrationAdapter.load();
    }

    @Override
    public void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.Item.BLOCK,
                IncubatorRegistrationAdapter.VILLAGER_INCUBATOR_BLOCK_ENTITY.get(), PortableMachineItemHandler::new);
        event.registerBlockEntity(Capabilities.Item.BLOCK,
                IncubatorRegistrationAdapter.PIGLIN_INCUBATOR_BLOCK_ENTITY.get(), PortableMachineItemHandler::new);
    }
}
