package com.platinum.core.announcement;

import org.bukkit.Material;

import java.util.Collection;

/** Validation and bounded delay rules for configured unclaimed-drop watches. */
public final class ImportantDropRules {
    public static final long DEFAULT_DELAY_SECONDS = 90L;
    public static final long MIN_DELAY_SECONDS = 15L;
    public static final long MAX_DELAY_SECONDS = 600L;

    private ImportantDropRules() { }

    public static boolean isConfigured(Material material, Collection<String> configuredMaterials) {
        if (material == null || configuredMaterials == null) return false;
        return configuredMaterials.stream().anyMatch(value ->
                value != null && value.trim().equalsIgnoreCase(material.name()));
    }

    public static long delayTicks(long configuredSeconds) {
        long seconds = configuredSeconds < MIN_DELAY_SECONDS || configuredSeconds > MAX_DELAY_SECONDS
                ? DEFAULT_DELAY_SECONDS : configuredSeconds;
        return seconds * 20L;
    }
}
