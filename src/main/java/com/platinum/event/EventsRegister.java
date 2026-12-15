package com.platinum.events;

import com.platinum.Platinum;

/**
 * Compatibility registration entry point. Native gameplay listeners are now
 * owned and lifecycle-managed by their respective Platinum modules.
 */
public final class EventsRegister {

    private final Platinum plugin;

    public EventsRegister(Platinum plugin) {
        this.plugin = plugin;
    }

    public void registerAll() {
        plugin.getLogger().info("[Platinum] Native gameplay listeners are registered by their modules.");
    }
}
