package com.platinum.core.integration;

import java.util.Objects;

/** Minimal server-owned metadata exposed to read-only legacy adapters. */
public record PluginMetadata(String version, boolean enabled) {
    public PluginMetadata {
        version = Objects.requireNonNullElse(version, "unknown");
    }
}
