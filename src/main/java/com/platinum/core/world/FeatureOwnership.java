package com.platinum.core.world;

import java.util.Objects;

/**
 * One explicit provider assignment for a feature at a declared scope.
 * A server-scoped rule has no scope ID; every other scope requires one.
 */
public record FeatureOwnership(String featureId, FeatureScope scope,
                               String scopeId, FeatureProvider provider) {

    public FeatureOwnership {
        featureId = WorldProfile.normalizeId(featureId, "feature id");
        scope = Objects.requireNonNull(scope, "scope");
        provider = Objects.requireNonNull(provider, "provider");

        if (scope == FeatureScope.SERVER) {
            if (scopeId != null && !scopeId.isBlank()) {
                throw new IllegalArgumentException("Server-scoped ownership must not have a scope ID.");
            }
            scopeId = null;
        } else if (scope == FeatureScope.WORLD) {
            scopeId = WorldProfileRegistry.normalizeWorldId(scopeId);
        } else if (scope == FeatureScope.PLAYER) {
            scopeId = WorldProfile.normalizePlayerId(scopeId);
        } else {
            scopeId = WorldProfile.normalizeId(scopeId, "scope id");
        }
    }

    public static FeatureOwnership server(String featureId, FeatureProvider provider) {
        return new FeatureOwnership(featureId, FeatureScope.SERVER, null, provider);
    }

    public static FeatureOwnership profile(String featureId, String profileId, FeatureProvider provider) {
        return new FeatureOwnership(featureId, FeatureScope.PROFILE, profileId, provider);
    }

    public static FeatureOwnership world(String featureId, String worldId, FeatureProvider provider) {
        return new FeatureOwnership(featureId, FeatureScope.WORLD, worldId, provider);
    }

    String key() {
        return featureId + "|" + scope.name() + "|" + (scopeId == null ? "" : scopeId);
    }
}
