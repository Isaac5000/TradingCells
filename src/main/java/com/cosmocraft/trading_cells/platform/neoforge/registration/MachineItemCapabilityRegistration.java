package com.cosmocraft.trading_cells.platform.neoforge.registration;

import com.cosmocraft.trading_cells.platform.neoforge.bootstrap.PluginCatalog;
import net.neoforged.bus.api.IEventBus;

/** Single event listener; each feature owns its capability registrations. */
public final class MachineItemCapabilityRegistration {
    private MachineItemCapabilityRegistration() {}
    public static void register(IEventBus bus) {
        bus.addListener(PluginCatalog::registerCapabilities);
    }
}
