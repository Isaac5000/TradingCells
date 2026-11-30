package com.cosmocraft.trading_cells.feature.converter.adapters.bootstrap;

import com.cosmocraft.trading_cells.feature.converter.adapters.output.ConverterRegistrationAdapter;
import com.cosmocraft.trading_cells.kernel.PluginDescriptor;
import com.cosmocraft.trading_cells.platform.neoforge.bootstrap.NeoForgePlugin;
import com.cosmocraft.trading_cells.platform.neoforge.machine.PortableMachineItemHandler;
import java.util.List;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/** Owns the converter feature's common registration boundary. */
public final class ConverterPlugin implements NeoForgePlugin {
    @Override
    public PluginDescriptor descriptor() {
        return new PluginDescriptor("converter", List.of("captures"), List.of());
    }

    @Override
    public void registerContent(IEventBus bus) {
        ConverterRegistrationAdapter.load();
    }

    @Override
    public void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.Item.BLOCK,
                ConverterRegistrationAdapter.CONVERTER_BLOCK_ENTITY.get(), PortableMachineItemHandler::new);
    }
}
