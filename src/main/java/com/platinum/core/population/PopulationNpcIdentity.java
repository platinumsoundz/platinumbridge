package com.platinum.core.population;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Stable, server-side identity for a Platinum Living Population inhabitant.
 *
 * <p>This value contains only durable identity and home-location data. Runtime
 * Bukkit entities are replaceable representations and must never become the
 * source of truth for an NPC's identity.</p>
 */
public record PopulationNpcIdentity(
        UUID npcId,
        Role role,
        String factionId,
        String displayName,
        Home home
) {
    public static final int CURRENT_SCHEMA_VERSION = 1;
    private static final Pattern NAMESPACED_KEY =
            Pattern.compile("[a-z0-9._-]+:[a-z0-9/._-]+");
    private static final Pattern FACTION_ID =
            Pattern.compile("[a-z0-9][a-z0-9._:/-]{0,63}");

    public PopulationNpcIdentity {
        Objects.requireNonNull(npcId, "npcId");
        Objects.requireNonNull(role, "role");
        Objects.requireNonNull(home, "home");
        factionId = validateFactionId(factionId);
        displayName = validateDisplayName(displayName);
    }

    public enum Role {
        FRIENDLY,
        NEUTRAL,
        HOSTILE
    }

    /** A home anchor, not a loaded chunk or a chunk-loading instruction. */
    public record Home(String worldKey, int x, int y, int z) {
        public Home {
            if (worldKey == null || !NAMESPACED_KEY.matcher(worldKey).matches()) {
                throw new IllegalArgumentException("Home world must be a valid namespaced world key.");
            }
        }
    }

    public Map<String, String> toStorage() {
        Map<String, String> values = new LinkedHashMap<>();
        values.put("schema-version", Integer.toString(CURRENT_SCHEMA_VERSION));
        values.put("npc-id", npcId.toString());
        values.put("role", role.name().toLowerCase(java.util.Locale.ROOT));
        values.put("faction-id", factionId);
        values.put("display-name", displayName);
        values.put("home-world", home.worldKey());
        values.put("home-x", Integer.toString(home.x()));
        values.put("home-y", Integer.toString(home.y()));
        values.put("home-z", Integer.toString(home.z()));
        return Map.copyOf(values);
    }

    public static PopulationNpcIdentity fromStorage(Map<String, String> values) {
        Objects.requireNonNull(values, "values");
        int version = parseInteger(required(values, "schema-version"), "schema-version");
        if (version != CURRENT_SCHEMA_VERSION) {
            throw new IllegalArgumentException("Unsupported population NPC schema version: " + version);
        }
        UUID id;
        Role role;
        try {
            id = UUID.fromString(required(values, "npc-id"));
            role = Role.valueOf(required(values, "role").toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException failure) {
            throw new IllegalArgumentException("Stored NPC identity or role is invalid.", failure);
        }
        Home home = new Home(required(values, "home-world"),
                parseInteger(required(values, "home-x"), "home-x"),
                parseInteger(required(values, "home-y"), "home-y"),
                parseInteger(required(values, "home-z"), "home-z"));
        return new PopulationNpcIdentity(id, role, required(values, "faction-id"),
                required(values, "display-name"), home);
    }

    static String validateFactionId(String value) {
        if (value == null || !FACTION_ID.matcher(value).matches()
                || value.contains("..") || value.endsWith("/") || value.contains("//")
                || value.indexOf(':') == value.length() - 1
                || (value.indexOf(':') >= 0 && value.indexOf(':') != value.lastIndexOf(':'))) {
            throw new IllegalArgumentException("Faction ID must be a stable lowercase identifier.");
        }
        return value;
    }

    private static String validateDisplayName(String value) {
        if (value == null) throw new IllegalArgumentException("Display name is required.");
        String clean = value.trim();
        if (clean.isBlank() || clean.length() > 32
                || clean.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("NPC display names must contain 1–32 printable characters.");
        }
        return clean;
    }

    private static String required(Map<String, String> values, String key) {
        String value = values.get(key);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Missing required NPC identity field: " + key);
        }
        return value;
    }

    private static int parseInteger(String value, String field) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException failure) {
            throw new IllegalArgumentException("Invalid integer in NPC identity field: " + field, failure);
        }
    }
}
