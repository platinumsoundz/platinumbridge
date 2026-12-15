package com.platinum.core.world;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class WorldProfileRegistryTest {

    private static List<WorldProfile> profiles() {
        return List.of(
                new WorldProfile("legacy", WorldProfile.Kind.LEGACY),
                new WorldProfile("platinum", WorldProfile.Kind.PLATINUM));
    }

    @Test
    void resolvesExplicitWorldAssignmentsAndUsesSafeLegacyFallback() {
        WorldProfileRegistry registry = new WorldProfileRegistry(
                profiles(), Map.of("old_world", "legacy", "platinum_world", "platinum"), "legacy");

        assertEquals(WorldProfile.Kind.LEGACY, registry.profileForWorld("old_world").kind());
        assertEquals(WorldProfile.Kind.PLATINUM, registry.profileForWorld("PLATINUM_WORLD").kind());
        assertEquals(WorldProfile.Kind.LEGACY, registry.profileForWorld("unlisted_world").kind());
    }

    @Test
    void rejectsUnknownFallbackProfile() {
        assertThrows(IllegalArgumentException.class, () ->
                new WorldProfileRegistry(profiles(), Map.of(), "missing"));
    }

    @Test
    void rejectsWorldAssignmentToUnknownProfile() {
        assertThrows(IllegalArgumentException.class, () ->
                new WorldProfileRegistry(profiles(), Map.of("old_world", "missing"), "legacy"));
    }

    @Test
    void rejectsDuplicateWorldNamesAfterCaseNormalization() {
        Map<String, String> assignments = new java.util.LinkedHashMap<>();
        assignments.put("Old_World", "legacy");
        assignments.put("old_world", "platinum");

        assertThrows(IllegalArgumentException.class, () ->
                new WorldProfileRegistry(profiles(), assignments, "legacy"));
    }

    @Test
    void rejectsInvalidWorldAndProfileIds() {
        assertThrows(IllegalArgumentException.class,
                () -> new WorldProfile("not a profile", WorldProfile.Kind.LEGACY));
        assertThrows(IllegalArgumentException.class, () ->
                new WorldProfileRegistry(profiles(), Map.of("", "legacy"), "legacy"));
    }

    @Test
    void exposesImmutableProfileAndAssignmentViews() {
        WorldProfileRegistry registry = new WorldProfileRegistry(
                profiles(), Map.of("old_world", "legacy"), "legacy");

        assertThrows(UnsupportedOperationException.class,
                () -> registry.profiles().clear());
        assertThrows(UnsupportedOperationException.class,
                () -> registry.assignments().clear());
    }
}
