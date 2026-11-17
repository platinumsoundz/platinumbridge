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
    HARDCORE,
    PRISON,
    SKYBLOCK,
    CREATIVE,
    CUSTOM;

    public static ServerSetupProfile fromInput(String raw) {
        if (!isRecognizedInput(raw)) return CUSTOM;
        return switch (normalize(raw)) {
            case "SURVIVAL", "SMP" -> SURVIVAL;
            case "RPG" -> RPG;
            case "TOWN", "COMMUNITY", "TOWN_COMMUNITY", "TOWN_AND_COMMUNITY" -> TOWN_COMMUNITY;
            case "MINIGAME", "MINIGAMES", "MINI_GAME", "MINI_GAMES" -> MINIGAMES;
            case "HARDCORE" -> HARDCORE;
            case "PRISON" -> PRISON;
            case "SKYBLOCK", "SKY_BLOCK", "ONEBLOCK", "ONE_BLOCK", "SKYBLOCK_ONEBLOCK" -> SKYBLOCK;
            case "CREATIVE" -> CREATIVE;
            case "CUSTOM" -> CUSTOM;
            default -> CUSTOM;
        };
    }

    /** Distinguishes a deliberate CUSTOM choice from a typo or unsupported profile. */
    public static boolean isRecognizedInput(String raw) {
        if (raw == null || raw.isBlank()) return false;
        return switch (normalize(raw)) {
            case "SURVIVAL", "SMP", "RPG", "TOWN", "COMMUNITY", "TOWN_COMMUNITY",
                    "TOWN_AND_COMMUNITY", "MINIGAME", "MINIGAMES", "MINI_GAME",
                    "MINI_GAMES", "HARDCORE", "PRISON", "SKYBLOCK", "SKY_BLOCK",
                    "ONEBLOCK", "ONE_BLOCK", "SKYBLOCK_ONEBLOCK", "CREATIVE", "CUSTOM" -> true;
            default -> false;
        };
    }

    private static String normalize(String raw) {
        return raw.trim().toUpperCase(Locale.ROOT)
                .replace("&", " AND ")
                .replace('-', '_')
                .replaceAll("[^A-Z0-9_]+", "_")
                .replaceAll("_+", "_")
                .replaceAll("^_|_$", "");
    }

    public String displayName() {
        return switch (this) {
            case SURVIVAL -> "Survival";
            case RPG -> "RPG";
            case TOWN_COMMUNITY -> "Town & Community";
            case MINIGAMES -> "Minigames";
            case HARDCORE -> "Hardcore";
            case PRISON -> "Prison";
            case SKYBLOCK -> "Skyblock / OneBlock";
            case CREATIVE -> "Creative";
            case CUSTOM -> "Custom";
        };
    }

    /** Profiles are descriptive only until a separately reviewed plan is applied. */
    public boolean isPreviewOnly() {
        return true;
    }
}
