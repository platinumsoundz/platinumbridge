package com.platinum.core.world;

import com.platinum.core.identity.IdentityKey;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Immutable, freshly resolved snapshot of a player's current world policy.
 * Callers should request a new snapshot after world changes rather than cache it.
 */
public record WorldProfileContext(UUID playerId, String worldName, WorldProfile profile,
                                  FeatureOwnershipRegistry ownershipRegistry) {

    public WorldProfileContext {
        Objects.requireNonNull(playerId, "playerId");
        worldName = WorldProfileRegistry.normalizeWorldId(worldName);
        Objects.requireNonNull(profile, "profile");
        Objects.requireNonNull(ownershipRegistry, "ownershipRegistry");
    }

    /** Stable typed identity for the namespaced world key carried by this snapshot. */
    public IdentityKey worldIdentityKey() {
        return IdentityKey.world(worldName);
    }

    /** Stable typed identity for the player whose current world this snapshot describes. */
    public IdentityKey playerIdentityKey() {
        return IdentityKey.player(playerId);
    }

    /** Returns an explicit provider rule; an empty result means no provider was selected. */
    public Optional<FeatureOwnership> ownershipFor(String featureId) {
        return ownershipRegistry.resolveForPlayer(featureId, worldName, playerId.toString(), profile.id());
    }
}
