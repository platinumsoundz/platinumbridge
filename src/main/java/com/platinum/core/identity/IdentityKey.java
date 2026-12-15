package com.platinum.core.identity;

import com.platinum.core.content.ContentId;

import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Stable, typed identity key for cross-module references and audit/transaction
 * metadata. Existing persisted domain IDs remain unchanged; this is an additive
 * canonical representation that prevents a player UUID, item ID and content ID
 * from being confused merely because their text happens to match.
 */
public record IdentityKey(Kind kind, String value) {

    private static final Pattern SIMPLE_ID = Pattern.compile("[a-z0-9][a-z0-9._-]*");

    public enum Kind {
        PLAYER("player"),
        CONTENT("content"),
        ITEM("item"),
        CONTENT_INSTANCE("content-instance"),
        WORLD("world"),
        SERVER("server"),
        NETWORK_PLAYER("network-player");

        private final String wireName;

        Kind(String wireName) {
            this.wireName = wireName;
        }

        public String wireName() {
            return wireName;
        }

        static Kind fromWireName(String value) {
            for (Kind kind : values()) {
                if (kind.wireName.equals(value)) return kind;
            }
            throw new IllegalArgumentException("Unknown identity kind: " + value);
        }
    }

    public IdentityKey {
        Objects.requireNonNull(kind, "kind");
        value = canonicalValue(kind, value);
    }

    public static IdentityKey player(UUID playerId) {
        return new IdentityKey(Kind.PLAYER, Objects.requireNonNull(playerId, "playerId").toString());
    }

    public static IdentityKey content(ContentId contentId) {
        return new IdentityKey(Kind.CONTENT, Objects.requireNonNull(contentId, "contentId").toString());
    }

    public static IdentityKey item(String itemId) {
        return new IdentityKey(Kind.ITEM, itemId);
    }

    public static IdentityKey contentInstance(UUID instanceId) {
        return new IdentityKey(Kind.CONTENT_INSTANCE,
                Objects.requireNonNull(instanceId, "instanceId").toString());
    }

    public static IdentityKey world(String worldKey) {
        return new IdentityKey(Kind.WORLD, worldKey);
    }

    public static IdentityKey server(String serverId) {
        return new IdentityKey(Kind.SERVER, serverId);
    }

    public static IdentityKey networkPlayer(String serverId, UUID playerId) {
        String server = canonicalSimpleId(serverId, "server ID");
        UUID player = Objects.requireNonNull(playerId, "playerId");
        return new IdentityKey(Kind.NETWORK_PLAYER, server + "/" + player);
    }

    /** Parses kind:value; the value may itself contain colons (content/world IDs). */
    public static IdentityKey parse(String key) {
        Objects.requireNonNull(key, "key");
        int separator = key.indexOf(':');
        if (separator <= 0 || separator == key.length() - 1) {
            throw new IllegalArgumentException("Identity key must use kind:value format.");
        }
        Kind kind = Kind.fromWireName(key.substring(0, separator));
        return new IdentityKey(kind, key.substring(separator + 1));
    }

    @Override
    public String toString() {
        return kind.wireName() + ":" + value;
    }

    private static String canonicalValue(Kind kind, String raw) {
        Objects.requireNonNull(raw, "identity value");
        return switch (kind) {
            case PLAYER, CONTENT_INSTANCE -> UUID.fromString(raw.trim()).toString();
            case CONTENT -> ContentId.parse(raw.trim()).toString();
            case ITEM -> canonicalSimpleId(raw, "item ID");
            case WORLD -> canonicalWorldId(raw);
            case SERVER -> canonicalSimpleId(raw, "server ID");
            case NETWORK_PLAYER -> canonicalNetworkPlayer(raw);
        };
    }

    private static String canonicalNetworkPlayer(String raw) {
        String value = raw.trim();
        int separator = value.indexOf('/');
        if (separator <= 0 || separator != value.lastIndexOf('/') || separator == value.length() - 1) {
            throw new IllegalArgumentException("Network player identity must use server-id/player-uuid format.");
        }
        String server = canonicalSimpleId(value.substring(0, separator), "server ID");
        UUID player = UUID.fromString(value.substring(separator + 1));
        return server + "/" + player;
    }

    private static String canonicalSimpleId(String raw, String label) {
        String value = Objects.requireNonNull(raw, label).trim().toLowerCase(Locale.ROOT);
        if (!SIMPLE_ID.matcher(value).matches()) {
            throw new IllegalArgumentException("Invalid " + label + ": " + raw);
        }
        return value;
    }

    private static String canonicalWorldId(String raw) {
        String value = Objects.requireNonNull(raw, "worldKey").trim().toLowerCase(Locale.ROOT);
        if (value.isEmpty() || value.length() > 128 || value.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("World identity must contain 1-128 non-control characters.");
        }
        return value;
    }
}
