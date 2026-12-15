package com.platinum.core.world;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FeatureOwnershipServiceTest {

    @Test
    void nativeFeatureIsOffUntilExplicitlyAssigned() {
        WorldProfileRegistry profiles = new WorldProfileRegistry(
                List.of(
                        new WorldProfile("legacy", WorldProfile.Kind.LEGACY),
                        new WorldProfile("platinum", WorldProfile.Kind.PLATINUM)),
                java.util.Map.of("old_world", "legacy", "new_world", "platinum"),
                "legacy");
        FeatureOwnershipService service = new FeatureOwnershipService(
                profiles, new FeatureOwnershipRegistry(List.of(
                        FeatureOwnership.profile("skills", "legacy", FeatureProvider.LEGACY))));

        assertFalse(service.isPlatinumEnabled("skills", "old_world"));
        assertFalse(service.isPlatinumEnabled("skills", "new_world"));
        assertTrue(service.isOwnedBy("skills", "old_world", FeatureProvider.LEGACY));
        assertTrue(service.resolve("economy", "new_world").isEmpty());
    }

    @Test
    void explicitNativeOwnershipIsRestrictedToItsConfiguredScope() {
        WorldProfileRegistry profiles = new WorldProfileRegistry(
                List.of(
                        new WorldProfile("legacy", WorldProfile.Kind.LEGACY),
                        new WorldProfile("platinum", WorldProfile.Kind.PLATINUM)),
                java.util.Map.of("old_world", "legacy", "new_world", "platinum"),
                "legacy");
        FeatureOwnershipService service = new FeatureOwnershipService(
                profiles, new FeatureOwnershipRegistry(List.of(
                        FeatureOwnership.profile("skills", "platinum", FeatureProvider.PLATINUM))));

        assertFalse(service.isPlatinumEnabled("skills", "old_world"));
        assertTrue(service.isPlatinumEnabled("skills", "new_world"));
        assertFalse(service.isPlatinumEnabled("skills", "unlisted_world"));
    }

    @Test
    void disabledAndExternalProvidersNeverEnableNativeFeatures() {
        WorldProfileRegistry profiles = new WorldProfileRegistry(
                List.of(new WorldProfile("legacy", WorldProfile.Kind.LEGACY)),
                java.util.Map.of(), "legacy");
        FeatureOwnershipService service = new FeatureOwnershipService(
                profiles, new FeatureOwnershipRegistry(List.of(
                        FeatureOwnership.server("atlas", FeatureProvider.DISABLED),
                        FeatureOwnership.server("permissions", FeatureProvider.EXTERNAL))));

        assertFalse(service.isPlatinumEnabled("atlas", "world"));
        assertFalse(service.isPlatinumEnabled("permissions", "world"));
    }
}
