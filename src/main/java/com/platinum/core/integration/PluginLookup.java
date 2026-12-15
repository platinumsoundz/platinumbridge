package com.platinum.core.integration;

import java.util.Optional;

/** Read-only lookup boundary; adapters cannot register listeners or mutate providers. */
@FunctionalInterface
public interface PluginLookup {
    Optional<PluginMetadata> find(String pluginName);
}
