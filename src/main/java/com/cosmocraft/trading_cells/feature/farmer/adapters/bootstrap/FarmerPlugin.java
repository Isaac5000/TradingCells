package com.cosmocraft.trading_cells.feature.farmer.adapters.bootstrap;

import com.cosmocraft.trading_cells.feature.farmer.adapters.input.FarmerTooltipEventAdapter;
import com.cosmocraft.trading_cells.feature.farmer.adapters.output.FarmerRegistrationAdapter;
import com.cosmocraft.trading_cells.kernel.PluginDescriptor;
import com.cosmocraft.trading_cells.platform.neoforge.bootstrap.NeoForgePlugin;
import com.cosmocraft.trading_cells.platform.neoforge.machine.PortableMachineItemHandler;
import java.util.List;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/** Owns the farmer feature's common registration boundary. */
public final class FarmerPlugin implements NeoForgePlugin {
    @Override
    public PluginDescriptor descriptor() {
        return new PluginDescriptor("farmer", List.of("captures"), List.of());
    }

    @Override
    public void registerContent(IEventBus bus) {
        FarmerRegistrationAdapter.load();
    }

    @Override
    public int listenerPriority() { return 0; }

    @Override
    public void registerListeners(IEventBus bus) {
        FarmerTooltipEventAdapter.register(bus);
    }

    @Override
    public void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.Item.BLOCK,
                FarmerRegistrationAdapter.FARMER_BLOCK_ENTITY.get(), PortableMachineItemHandler::new);
        event.registerBlockEntity(Capabilities.Item.BLOCK,
                FarmerRegistrationAdapter.PIGLIN_FARMER_BLOCK_ENTITY.get(), PortableMachineItemHandler::new);
    }
}
