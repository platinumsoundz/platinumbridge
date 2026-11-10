package com.platinum.core.world;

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

    /** Returns an explicit provider rule; an empty result means no provider was selected. */
    public Optional<FeatureOwnership> ownershipFor(String featureId) {
        return ownershipRegistry.resolveForPlayer(featureId, worldName, playerId.toString(), profile.id());
    }
}
