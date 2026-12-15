package com.platinum.core.integration;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Runs isolated, read-only adapter inspections without allowing one failure to stop others. */
public final class LegacyIntegrationRegistry {
    private LegacyIntegrationRegistry() {
    }

    public static List<AdapterObservation> inspectAll(
            PluginLookup lookup, List<? extends LegacyPluginAdapter> adapters) {
        Objects.requireNonNull(lookup, "lookup");
        Objects.requireNonNull(adapters, "adapters");
        List<AdapterObservation> results = new ArrayList<>();
        for (LegacyPluginAdapter adapter : adapters) {
            Objects.requireNonNull(adapter, "adapter");
            try {
                results.add(adapter.inspect(lookup));
            } catch (RuntimeException | LinkageError failure) {
                results.add(new AdapterObservation(adapter.id(), adapter.pluginName(),
                        AdapterStatus.FAILED, "unknown", false,
                        failure.getClass().getSimpleName()));
            }
        }
        return List.copyOf(results);
    }
}
