package com.cosmocraft.trading_cells.feature.ironfarm.adapters.bootstrap;

import com.cosmocraft.trading_cells.feature.ironfarm.adapters.output.IronFarmRegistrationAdapter;
import com.cosmocraft.trading_cells.kernel.PluginDescriptor;
import com.cosmocraft.trading_cells.platform.neoforge.bootstrap.NeoForgePlugin;
import com.cosmocraft.trading_cells.platform.neoforge.machine.PortableMachineItemHandler;
import java.util.List;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/** Owns the ironfarm feature's common registration boundary. */
public final class IronfarmPlugin implements NeoForgePlugin {
    @Override
    public PluginDescriptor descriptor() {
        return new PluginDescriptor("ironfarm", List.of("captures"), List.of());
    }

    @Override
    public void registerContent(IEventBus bus) {
        IronFarmRegistrationAdapter.load();
    }

    @Override
    public void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.Item.BLOCK,
                IronFarmRegistrationAdapter.IRON_FARM_BLOCK_ENTITY.get(), PortableMachineItemHandler::new);
    }
}
