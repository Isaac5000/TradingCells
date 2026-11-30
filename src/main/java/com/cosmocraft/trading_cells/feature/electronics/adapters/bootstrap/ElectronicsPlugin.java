package com.cosmocraft.trading_cells.feature.electronics.adapters.bootstrap;

import com.cosmocraft.trading_cells.feature.electronics.adapters.output.ElectronicsRegistrationAdapter;
import com.cosmocraft.trading_cells.kernel.PluginDescriptor;
import com.cosmocraft.trading_cells.platform.neoforge.bootstrap.NeoForgePlugin;
import com.cosmocraft.trading_cells.platform.neoforge.machine.PortableMachineItemHandler;
import java.util.List;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

public final class ElectronicsPlugin implements NeoForgePlugin {
    @Override
    public PluginDescriptor descriptor() {
        return new PluginDescriptor("electronics", List.of(), List.of());
    }

    @Override
    public void registerContent(IEventBus bus) {
        ElectronicsRegistrationAdapter.load();
    }

    @Override
    public void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.Item.BLOCK, ElectronicsRegistrationAdapter.ENTITY.get(),
                PortableMachineItemHandler::new);
        event.registerBlockEntity(Capabilities.Energy.BLOCK, ElectronicsRegistrationAdapter.ENTITY.get(),
                (machine, side) -> machine.energyHandler());
        event.registerBlockEntity(Capabilities.Fluid.BLOCK, ElectronicsRegistrationAdapter.ENTITY.get(),
                (machine, side) -> machine.experienceHandler());
    }
}
