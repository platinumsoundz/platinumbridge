package com.platinum.core.world;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Read-only feature-provider registry.
 *
 * Resolution is most-specific-first: WORLD, PLAYER/EVENT, PROFILE, then SERVER.
 * If no assignment exists, the result is empty; callers must not guess a provider.
 */
public final class FeatureOwnershipRegistry {

    private final Map<String, FeatureOwnership> ownership;

    public FeatureOwnershipRegistry(Collection<FeatureOwnership> assignments) {
        Objects.requireNonNull(assignments, "assignments");
        Map<String, FeatureOwnership> index = new LinkedHashMap<>();
        for (FeatureOwnership assignment : assignments) {
            FeatureOwnership value = Objects.requireNonNull(assignment, "assignment");
            if (index.putIfAbsent(value.key(), value) != null) {
                throw new IllegalArgumentException("Duplicate feature ownership rule: " + value.key());
            }
        }
        this.ownership = Collections.unmodifiableMap(index);
    }

    public Optional<FeatureOwnership> resolve(String featureId, String worldId, String profileId) {
        return resolveScoped(featureId, worldId, null, null, profileId);
    }

    public Optional<FeatureOwnership> resolveForPlayer(String featureId, String worldId,
                                                       String playerId, String profileId) {
        String player = WorldProfile.normalizePlayerId(playerId);
        return resolveScoped(featureId, worldId, FeatureScope.PLAYER, player, profileId);
    }

    public Optional<FeatureOwnership> resolveForEvent(String featureId, String worldId,
                                                      String eventId, String profileId) {
        String event = WorldProfile.normalizeId(eventId, "event scope id");
        return resolveScoped(featureId, worldId, FeatureScope.EVENT, event, profileId);
    }

    private Optional<FeatureOwnership> resolveScoped(String featureId, String worldId,
                                                     FeatureScope specialScope, String specialId,
                                                     String profileId) {
        String feature = WorldProfile.normalizeId(featureId, "feature id");
        String world = WorldProfileRegistry.normalizeWorldId(worldId);
        String profile = WorldProfile.normalizeId(profileId, "profile id");

        FeatureOwnership exactWorld = ownership.get(key(feature, FeatureScope.WORLD, world));
        if (exactWorld != null) return Optional.of(exactWorld);
        if (specialScope != null) {
            FeatureOwnership scoped = ownership.get(key(feature, specialScope, specialId));
            if (scoped != null) return Optional.of(scoped);
        }
        return resolveForProfile(feature, profile);
    }

    /** Resolves profile/server ownership when no concrete world is available. */
    public Optional<FeatureOwnership> resolveForProfile(String featureId, String profileId) {
        String feature = WorldProfile.normalizeId(featureId, "feature id");
        String profile = WorldProfile.normalizeId(profileId, "profile id");
        FeatureOwnership profileRule = ownership.get(key(feature, FeatureScope.PROFILE, profile));
        if (profileRule != null) return Optional.of(profileRule);
        return Optional.ofNullable(ownership.get(key(feature, FeatureScope.SERVER, null)));
    }

    public Optional<FeatureOwnership> find(String featureId, FeatureScope scope, String scopeId) {
        FeatureOwnership probe = new FeatureOwnership(featureId, scope, scopeId, FeatureProvider.DISABLED);
        return Optional.ofNullable(ownership.get(probe.key()));
    }

    public Map<String, FeatureOwnership> assignments() {
        return ownership;
    }

    private static String key(String featureId, FeatureScope scope, String scopeId) {
        return featureId + "|" + scope.name() + "|" + (scopeId == null ? "" : scopeId);
    }
}
