package com.platinum.core.ability;

import java.util.Locale;
import java.util.Objects;

/** Maps registered ability IDs to the stable kebab-case Character-tree entitlement IDs. */
public final class AbilityEntitlementRules {
    private AbilityEntitlementRules() { }

    public static String characterBuildEntitlementId(String abilityId) {
        Objects.requireNonNull(abilityId, "abilityId");
        String normalized = abilityId.trim().toLowerCase(Locale.ROOT);
        if (!normalized.matches("[a-z0-9][a-z0-9._-]*")) {
            throw new IllegalArgumentException("Invalid ability ID: " + abilityId);
        }
        return "ability:" + normalized.replace('_', '-');
    }
}
