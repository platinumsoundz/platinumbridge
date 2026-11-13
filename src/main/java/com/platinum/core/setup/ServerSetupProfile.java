package com.platinum.core.setup;

import java.util.Locale;

/**
 * A preview-only server archetype. Selecting an archetype never changes live
 * configuration; a future setup wizard must present and confirm a separate plan.
 */
public enum ServerSetupProfile {
    SURVIVAL,
    RPG,
    TOWN_COMMUNITY,
    MINIGAMES,
    CUSTOM;

    public static ServerSetupProfile fromInput(String raw) {
        if (raw == null || raw.isBlank()) return CUSTOM;
        String normalized = raw.trim().toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
        return switch (normalized) {
            case "SURVIVAL" -> SURVIVAL;
            case "RPG" -> RPG;
            case "TOWN", "COMMUNITY", "TOWN_COMMUNITY" -> TOWN_COMMUNITY;
            case "MINIGAME", "MINIGAMES" -> MINIGAMES;
            case "CUSTOM" -> CUSTOM;
            default -> CUSTOM;
        };
    }

    public String displayName() {
        return switch (this) {
            case SURVIVAL -> "Survival";
            case RPG -> "RPG";
            case TOWN_COMMUNITY -> "Town & Community";
            case MINIGAMES -> "Minigames";
            case CUSTOM -> "Custom";
        };
    }

    /** Profiles are descriptive only until a separately reviewed plan is applied. */
    public boolean isPreviewOnly() {
        return true;
    }
}
