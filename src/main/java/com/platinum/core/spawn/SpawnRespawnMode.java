package com.platinum.core.spawn;

import java.util.Locale;

/** Controls whether configured server arrival points replace vanilla bed/anchor respawns. */
public enum SpawnRespawnMode {
    WORLD_DEFAULT,
    SERVER_SPAWN;

    public static SpawnRespawnMode fromConfig(String raw) {
        if (raw == null || raw.isBlank()) return WORLD_DEFAULT;
        try {
            return valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException invalid) {
            return WORLD_DEFAULT;
        }
    }

    public boolean usesConfiguredLocation() {
        return this == SERVER_SPAWN;
    }
}
