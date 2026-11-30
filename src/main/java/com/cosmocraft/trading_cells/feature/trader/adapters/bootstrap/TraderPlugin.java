package com.cosmocraft.trading_cells.feature.trader.adapters.bootstrap;

import com.cosmocraft.trading_cells.feature.trader.adapters.input.TraderTooltipEventAdapter;
import com.cosmocraft.trading_cells.feature.trader.adapters.output.AutotraderRegistrationAdapter;
import com.cosmocraft.trading_cells.feature.trader.adapters.output.TraderRegistrationAdapter;
import com.cosmocraft.trading_cells.kernel.PluginDescriptor;
import com.cosmocraft.trading_cells.platform.neoforge.bootstrap.NeoForgePlugin;
import com.cosmocraft.trading_cells.platform.neoforge.machine.PortableMachineItemHandler;
import java.util.List;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/** Owns the trader feature's common registration boundary. */
public final class TraderPlugin implements NeoForgePlugin {
    @Override
    public PluginDescriptor descriptor() {
        return new PluginDescriptor("trader", List.of("captures"), List.of());
    }

    @Override
    public void registerContent(IEventBus bus) {
        TraderRegistrationAdapter.load();
        AutotraderRegistrationAdapter.load();
    }

    @Override
    public int listenerPriority() { return 3; }

    @Override
    public void registerListeners(IEventBus bus) {
        TraderTooltipEventAdapter.register(bus);
    }

    @Override
    public void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                Capabilities.Fluid.BLOCK,
                TraderRegistrationAdapter.VILLAGER_TRADING_CELL_BLOCK_ENTITY.get(),
                (trader, side) -> trader.experienceFluidHandler()
        );
        event.registerBlockEntity(
                Capabilities.Fluid.BLOCK,
                AutotraderRegistrationAdapter.AUTOTRADER_BLOCK_ENTITY.get(),
                (autotrader, side) -> autotrader.experienceFluidHandler()
        );
        event.registerBlockEntity(Capabilities.Item.BLOCK,
                AutotraderRegistrationAdapter.AUTOTRADER_BLOCK_ENTITY.get(), PortableMachineItemHandler::new);
        event.registerBlockEntity(Capabilities.Item.BLOCK,
                TraderRegistrationAdapter.PIGLIN_BARTERING_CELL_BLOCK_ENTITY.get(), PortableMachineItemHandler::new);
        event.registerBlockEntity(Capabilities.Item.BLOCK,
                TraderRegistrationAdapter.NETHERITE_PIGLIN_BARTERING_CELL_BLOCK_ENTITY.get(), PortableMachineItemHandler::new);
    }
}
