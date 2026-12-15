package com.platinum.core.world;

import java.util.Objects;
import java.util.Optional;

/**
 * Read-only policy service for deciding which provider, if any, owns a feature
 * in a particular world. Absence of a rule never enables Platinum behaviour.
 */
public final class FeatureOwnershipService {

    private final WorldProfileRegistry profiles;
    private final FeatureOwnershipRegistry ownership;

    public FeatureOwnershipService(WorldProfileRegistry profiles, FeatureOwnershipRegistry ownership) {
        this.profiles = Objects.requireNonNull(profiles, "profiles");
        this.ownership = Objects.requireNonNull(ownership, "ownership");
    }

    public Optional<FeatureOwnership> resolve(String featureId, String worldName) {
        WorldProfile profile = profiles.profileForWorld(worldName);
        return ownership.resolve(featureId, worldName, profile.id());
    }

    public Optional<FeatureOwnership> resolveForPlayer(String featureId, String worldName, String playerId) {
        WorldProfile profile = profiles.profileForWorld(worldName);
        return ownership.resolveForPlayer(featureId, worldName, playerId, profile.id());
    }

    public Optional<FeatureOwnership> resolveForEvent(String featureId, String worldName, String eventId) {
        WorldProfile profile = profiles.profileForWorld(worldName);
        return ownership.resolveForEvent(featureId, worldName, eventId, profile.id());
    }

    public boolean isOwnedBy(String featureId, String worldName, FeatureProvider provider) {
        Objects.requireNonNull(provider, "provider");
        return resolve(featureId, worldName).map(rule -> rule.provider() == provider).orElse(false);
    }

    /** Convenience guard: native behaviour is off unless explicitly assigned PLATINUM. */
    public boolean isPlatinumEnabled(String featureId, String worldName) {
        return isOwnedBy(featureId, worldName, FeatureProvider.PLATINUM);
    }
}
