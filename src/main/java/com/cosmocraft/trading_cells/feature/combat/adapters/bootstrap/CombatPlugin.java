package com.cosmocraft.trading_cells.feature.combat.adapters.bootstrap;

import com.cosmocraft.trading_cells.feature.combat.adapters.input.CombatTooltipEventAdapter;
import com.cosmocraft.trading_cells.feature.combat.adapters.output.CombatRegistrationAdapter;
import com.cosmocraft.trading_cells.kernel.PluginDescriptor;
import com.cosmocraft.trading_cells.platform.neoforge.bootstrap.NeoForgePlugin;
import java.util.List;
import net.neoforged.bus.api.IEventBus;

/** Owns the combat feature's common registration boundary. */
public final class CombatPlugin implements NeoForgePlugin {
    @Override
    public PluginDescriptor descriptor() {
        return new PluginDescriptor("combat", List.of("energy"), List.of());
    }

    @Override
    public void registerContent(IEventBus bus) {
        CombatRegistrationAdapter.load();
    }

    @Override
    public int listenerPriority() { return 4; }

    @Override
    public void registerListeners(IEventBus bus) {
        CombatTooltipEventAdapter.register(bus);
    }

    @Override
    public void registerGameEvents() {
        com.cosmocraft.trading_cells.feature.combat.adapters.input.DecapitationLootAdapter.register();
    }

}
