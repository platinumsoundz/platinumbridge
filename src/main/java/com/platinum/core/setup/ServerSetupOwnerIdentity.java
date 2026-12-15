package com.platinum.core.setup;

import org.bukkit.entity.Player;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Server-authenticated player identity matched against the manually configured
 * setup owner UUID. A permission node or display name is not owner identity.
 */
public final class ServerSetupOwnerIdentity {
    private final UUID playerId;

    private ServerSetupOwnerIdentity(UUID playerId) {
        this.playerId = Objects.requireNonNull(playerId, "playerId");
    }

    /**
     * Resolves an owner only from an online Bukkit Player and an explicitly
     * configured UUID. Blank or malformed configuration fails closed.
     */
    public static Optional<ServerSetupOwnerIdentity> fromPlayer(
            Player player, String configuredOwnerId) {
        Objects.requireNonNull(player, "player");
        UUID configured = parseConfiguredOwner(configuredOwnerId);
        if (configured == null || !configured.equals(player.getUniqueId())) {
            return Optional.empty();
        }
        return Optional.of(new ServerSetupOwnerIdentity(player.getUniqueId()));
    }

    /** Pure UUID matcher for configuration validation and focused tests. */
    public static boolean matchesConfiguredOwner(UUID authenticatedPlayerId, String configuredOwnerId) {
        Objects.requireNonNull(authenticatedPlayerId, "authenticatedPlayerId");
        UUID configured = parseConfiguredOwner(configuredOwnerId);
        return configured != null && configured.equals(authenticatedPlayerId);
    }

    public UUID playerId() {
        return playerId;
    }

    public String ownerId() {
        return playerId.toString();
    }

    private static UUID parseConfiguredOwner(String configuredOwnerId) {
        if (configuredOwnerId == null || configuredOwnerId.isBlank()) {
            return null;
        }
        try {
            return UUID.fromString(configuredOwnerId.trim());
        } catch (IllegalArgumentException invalidUuid) {
            return null;
        }
    }
}
