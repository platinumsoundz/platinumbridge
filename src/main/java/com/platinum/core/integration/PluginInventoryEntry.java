package com.platinum.core.integration;

import java.util.List;
import java.util.Objects;

/**
 * Immutable, read-only description of one Bukkit plugin.
 * Metadata is observational only: it never implies compatibility or permission
 * to replace, disable, or take ownership of that plugin.
 */
public record PluginInventoryEntry(
        String name,
        String version,
        boolean enabled,
        String mainClass,
        List<String> hardDependencies,
        List<String> softDependencies,
        List<String> loadBefore,
        List<String> commands,
        List<String> permissions,
        List<String> providedServices,
        String inspectionError) {

    public PluginInventoryEntry {
        name = requireText(name, "name");
        version = safeText(version);
        mainClass = safeText(mainClass);
        hardDependencies = immutable(hardDependencies);
        softDependencies = immutable(softDependencies);
        loadBefore = immutable(loadBefore);
        commands = immutable(commands);
        permissions = immutable(permissions);
        providedServices = immutable(providedServices);
        inspectionError = safeText(inspectionError);
    }

    private static String requireText(String value, String label) {
        String result = safeText(value);
        if (result.isBlank()) throw new IllegalArgumentException(label + " must not be blank.");
        return result;
    }

    private static String safeText(String value) {
        return value == null ? "" : value.trim();
    }

    private static List<String> immutable(List<String> values) {
        Objects.requireNonNull(values, "metadata list");
        return values.stream().filter(Objects::nonNull).map(String::trim)
                .filter(value -> !value.isEmpty()).distinct().sorted().toList();
    }
}
