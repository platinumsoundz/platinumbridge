package com.platinum.core.spawn;

import java.util.Locale;

/**
 * Selects where a player should arrive when using Platinum's spawn routing.
 * WORLD_SPAWN preserves ordinary vanilla survival starts; CUSTOM and VILLAGE_HUB
 * use the separately configured safe Platinum arrival point.
 */
public enum SpawnMode {
    WORLD_SPAWN,
    CUSTOM,
    VILLAGE_HUB;

    public static SpawnMode fromConfig(String raw) {
        if (raw == null || raw.isBlank()) return WORLD_SPAWN;
        try {
            return valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException invalid) {
            return WORLD_SPAWN;
        }
    }

    public boolean usesConfiguredLocation() {
        return this == CUSTOM || this == VILLAGE_HUB;
    }

    public boolean shouldRouteFirstJoin(boolean hasPlayedBefore) {
        return !hasPlayedBefore && usesConfiguredLocation();
    }

    public boolean shouldOverrideRespawn() {
        return usesConfiguredLocation();
    }
}
