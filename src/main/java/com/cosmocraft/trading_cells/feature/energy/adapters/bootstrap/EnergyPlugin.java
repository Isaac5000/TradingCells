package com.cosmocraft.trading_cells.feature.energy.adapters.bootstrap;

import com.cosmocraft.trading_cells.feature.energy.adapters.minecraft.VoltaicEnergyHandler;
import com.cosmocraft.trading_cells.feature.energy.adapters.output.EnergyRegistrationAdapter;
import com.cosmocraft.trading_cells.feature.energy.adapters.output.OilRegistration;
import net.minecraft.core.Direction;
import com.cosmocraft.trading_cells.feature.energy.adapters.minecraft.OilRigPortAccess;
import com.cosmocraft.trading_cells.kernel.PluginDescriptor;
import com.cosmocraft.trading_cells.platform.neoforge.bootstrap.NeoForgePlugin;
import com.cosmocraft.trading_cells.platform.neoforge.machine.PortableMachineItemHandler;
import java.util.List;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/** Standalone energy provider; no dependency on combat or logistics. */
public final class EnergyPlugin implements NeoForgePlugin {
    @Override
    public PluginDescriptor descriptor() {
        return new PluginDescriptor("energy", List.of(), List.of());
    }

    @Override
    public void registerContent(IEventBus bus) {
        EnergyRegistrationAdapter.load();
        OilRegistration.load();
    }

    @Override
    public void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlock(Capabilities.Energy.BLOCK, (level, pos, state, entity, side) ->
                side == Direction.DOWN ? null : OilRigPortAccess.energy(level, pos), OilRegistration.ENERGY_PORT.get());
        event.registerBlock(Capabilities.Fluid.BLOCK, (level, pos, state, entity, side) ->
                side == Direction.DOWN ? null : OilRigPortAccess.fluid(level, pos), OilRegistration.OUTPUT_PORT.get());
        event.registerItem(Capabilities.Energy.ITEM,
                (stack, access) -> new VoltaicEnergyHandler(access),
                EnergyRegistrationAdapter.CAPACITOR.get());
        event.registerBlockEntity(Capabilities.Item.BLOCK,
                EnergyRegistrationAdapter.GENERATOR_ENTITY.get(),
                PortableMachineItemHandler::new);
        event.registerBlockEntity(Capabilities.Energy.BLOCK,
                EnergyRegistrationAdapter.GENERATOR_ENTITY.get(),
                (generator, side) -> generator.energyHandler());
        event.registerBlockEntity(Capabilities.Item.BLOCK,
                EnergyRegistrationAdapter.STATION_ENTITY.get(),
                PortableMachineItemHandler::new);
        event.registerBlockEntity(Capabilities.Energy.BLOCK,
                EnergyRegistrationAdapter.STATION_ENTITY.get(),
                (station, side) -> station.energyHandler());
    }
}
