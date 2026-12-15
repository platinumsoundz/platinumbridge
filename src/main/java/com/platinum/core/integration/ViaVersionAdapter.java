package com.platinum.core.integration;

import java.util.Objects;
import java.util.Optional;

/**
 * Observes ViaVersion presence and enabled state through Bukkit metadata only.
 * It does not call ViaVersion APIs, register events, alter protocol settings,
 * or become an owner of any gameplay feature.
 */
public final class ViaVersionAdapter implements LegacyPluginAdapter {
    public static final String PLUGIN_NAME = "ViaVersion";

    @Override
    public String id() {
        return "viaversion-detection";
    }

    @Override
    public String pluginName() {
        return PLUGIN_NAME;
    }

    @Override
    public AdapterObservation inspect(PluginLookup lookup) {
        Objects.requireNonNull(lookup, "lookup");
        Optional<PluginMetadata> found = lookup.find(PLUGIN_NAME);
        if (found.isEmpty()) {
            return new AdapterObservation(id(), PLUGIN_NAME, AdapterStatus.ABSENT,
                    "unknown", false, "Plugin is not installed or not visible to Bukkit.");
        }
        PluginMetadata metadata = found.get();
        return new AdapterObservation(id(), PLUGIN_NAME, AdapterStatus.OBSERVED,
                metadata.version(), metadata.enabled(),
                metadata.enabled() ? "Detected; observation only."
                        : "Detected but disabled; observation only.");
    }
}
