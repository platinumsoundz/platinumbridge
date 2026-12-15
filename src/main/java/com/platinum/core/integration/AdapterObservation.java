package com.platinum.core.integration;

import java.util.Objects;

/** Immutable result of inspecting one optional legacy plugin. */
public record AdapterObservation(
        String adapterId,
        String pluginName,
        AdapterStatus status,
        String detectedVersion,
        boolean enabled,
        String detail) {
    public AdapterObservation {
        adapterId = Objects.requireNonNull(adapterId, "adapterId");
        pluginName = Objects.requireNonNull(pluginName, "pluginName");
        status = Objects.requireNonNull(status, "status");
        detectedVersion = Objects.requireNonNullElse(detectedVersion, "unknown");
        detail = Objects.requireNonNullElse(detail, "");
    }
}
