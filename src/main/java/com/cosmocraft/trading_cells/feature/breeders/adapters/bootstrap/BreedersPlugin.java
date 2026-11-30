package com.cosmocraft.trading_cells.feature.breeders.adapters.bootstrap;

import com.cosmocraft.trading_cells.feature.breeders.adapters.output.BreederRegistrationAdapter;
import com.cosmocraft.trading_cells.kernel.PluginDescriptor;
import com.cosmocraft.trading_cells.platform.neoforge.bootstrap.NeoForgePlugin;
import com.cosmocraft.trading_cells.platform.neoforge.machine.PortableMachineItemHandler;
import java.util.List;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/** Owns the breeders feature's common registration boundary. */
public final class BreedersPlugin implements NeoForgePlugin {
    @Override
    public PluginDescriptor descriptor() {
        return new PluginDescriptor("breeders", List.of("captures"), List.of());
    }

    @Override
    public void registerContent(IEventBus bus) {
        BreederRegistrationAdapter.load();
    }

    @Override
    public void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.Item.BLOCK,
                BreederRegistrationAdapter.VILLAGER_BREEDER_BLOCK_ENTITY.get(), PortableMachineItemHandler::new);
        event.registerBlockEntity(Capabilities.Item.BLOCK,
                BreederRegistrationAdapter.PIGLIN_BREEDER_BLOCK_ENTITY.get(), PortableMachineItemHandler::new);
    }
}
