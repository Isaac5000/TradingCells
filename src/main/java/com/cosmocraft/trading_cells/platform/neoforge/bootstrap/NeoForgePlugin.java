package com.cosmocraft.trading_cells.platform.neoforge.bootstrap;

import com.cosmocraft.trading_cells.kernel.PluginDescriptor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/** Common-side lifecycle. Each descriptor is stable and contains no game objects. */
public interface NeoForgePlugin {
    /** Describes the plugin before any registration takes place. */
    PluginDescriptor descriptor();

    /** Declares deferred content; do not resolve registry holders at this stage. */
    void registerContent(IEventBus bus);

    /** Lower values run first for ordered listener registration, not content loading. */
    default int listenerPriority() {
        return Integer.MAX_VALUE;
    }

    /** Installs mod-bus listeners after all content declarations. */
    default void registerListeners(IEventBus bus) {
    }

    /** Installs common game-bus listeners after registry wiring. */
    default void registerGameEvents() {
    }

    /** Exposes the owner's capabilities when NeoForge emits its capability event. */
    default void registerCapabilities(RegisterCapabilitiesEvent event) {
    }
}
