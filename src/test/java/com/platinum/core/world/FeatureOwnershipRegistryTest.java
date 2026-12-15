package com.platinum.core.world;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FeatureOwnershipRegistryTest {

    @Test
    void resolvesMostSpecificWorldThenProfileThenServerRule() {
        FeatureOwnership server = FeatureOwnership.server("economy", FeatureProvider.LEGACY);
        FeatureOwnership legacyProfile = FeatureOwnership.profile(
                "economy", "legacy", FeatureProvider.LEGACY);
        FeatureOwnership platinumProfile = FeatureOwnership.profile(
                "economy", "platinum", FeatureProvider.PLATINUM);
        FeatureOwnership oneWorld = FeatureOwnership.world(
                "economy", "special test world", FeatureProvider.DISABLED);

        FeatureOwnershipRegistry registry = new FeatureOwnershipRegistry(
                List.of(server, legacyProfile, platinumProfile, oneWorld));

        assertEquals(FeatureProvider.LEGACY,
                registry.resolve("economy", "old_world", "legacy").orElseThrow().provider());
        assertEquals(FeatureProvider.PLATINUM,
                registry.resolve("economy", "new_world", "platinum").orElseThrow().provider());
        assertEquals(FeatureProvider.DISABLED,
                registry.resolve("economy", "special test world", "platinum").orElseThrow().provider());
    }

    @Test
    void doesNotGuessProviderWhenNoOwnershipRuleExists() {
        FeatureOwnershipRegistry registry = new FeatureOwnershipRegistry(List.of());

        assertTrue(registry.resolve("skills", "world", "legacy").isEmpty());
    }

    @Test
    void rejectsDuplicateRulesAtTheSameScope() {
        assertThrows(IllegalArgumentException.class, () -> new FeatureOwnershipRegistry(List.of(
                FeatureOwnership.profile("skills", "legacy", FeatureProvider.LEGACY),
                FeatureOwnership.profile("SKILLS", "LEGACY", FeatureProvider.PLATINUM))));
    }

    @Test
    void requiresScopeIdsForNonServerRules() {
        assertThrows(NullPointerException.class, () ->
                new FeatureOwnership("skills", FeatureScope.PROFILE, null, FeatureProvider.LEGACY));
        assertThrows(IllegalArgumentException.class, () ->
                new FeatureOwnership("skills", FeatureScope.SERVER, "legacy", FeatureProvider.LEGACY));
    }

    @Test
    void allowsDirectLookupOfPlayerAndEventScopedRules() {
        FeatureOwnership playerRule = new FeatureOwnership(
                "cosmetics", FeatureScope.PLAYER, "uuid-key", FeatureProvider.PLATINUM);
        FeatureOwnership eventRule = new FeatureOwnership(
                "rewards", FeatureScope.EVENT, "blood_moon", FeatureProvider.PLATINUM);
        FeatureOwnershipRegistry registry = new FeatureOwnershipRegistry(List.of(playerRule, eventRule));

        assertEquals(FeatureProvider.PLATINUM,
                registry.find("cosmetics", FeatureScope.PLAYER, "UUID-KEY").orElseThrow().provider());
        assertEquals(FeatureProvider.PLATINUM,
                registry.find("rewards", FeatureScope.EVENT, "blood_moon").orElseThrow().provider());
    }

    @Test
    void ownershipAssignmentsAreReadOnly() {
        FeatureOwnershipRegistry registry = new FeatureOwnershipRegistry(List.of(
                FeatureOwnership.server("skills", FeatureProvider.LEGACY)));

        assertThrows(UnsupportedOperationException.class,
                () -> registry.assignments().clear());
    }
}
