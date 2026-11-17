package com.platinum.core.population;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PopulationNpcIdentityTest {
    @Test
    void roundTripsStableIdentityRoleFactionAndHome() {
        PopulationNpcIdentity expected = new PopulationNpcIdentity(
                UUID.randomUUID(), PopulationNpcIdentity.Role.HOSTILE,
                "raiders/north", "North Raider",
                new PopulationNpcIdentity.Home("minecraft:overworld", 120, 68, -42));

        assertEquals(expected, PopulationNpcIdentity.fromStorage(expected.toStorage()));
    }

    @Test
    void trimsDisplayNameButPreservesStableFactionIdentifier() {
        PopulationNpcIdentity identity = new PopulationNpcIdentity(
                UUID.randomUUID(), PopulationNpcIdentity.Role.FRIENDLY,
                "platinum:townsfolk", "  Village Guide  ",
                new PopulationNpcIdentity.Home("minecraft:overworld", 0, 64, 0));

        assertEquals("Village Guide", identity.displayName());
        assertEquals("platinum:townsfolk", identity.factionId());
    }

    @Test
    void rejectsInvalidDisplayNamesFactionIdsAndWorldKeys() {
        var home = new PopulationNpcIdentity.Home("minecraft:overworld", 0, 64, 0);
        assertThrows(IllegalArgumentException.class, () -> new PopulationNpcIdentity(
                UUID.randomUUID(), PopulationNpcIdentity.Role.NEUTRAL, "raiders", " ", home));
        assertThrows(IllegalArgumentException.class, () -> new PopulationNpcIdentity(
                UUID.randomUUID(), PopulationNpcIdentity.Role.NEUTRAL, "raiders/../admin", "Guide", home));
        assertThrows(IllegalArgumentException.class, () -> new PopulationNpcIdentity(
                UUID.randomUUID(), PopulationNpcIdentity.Role.NEUTRAL, "raiders", "x".repeat(33), home));
        assertThrows(IllegalArgumentException.class, () ->
                new PopulationNpcIdentity.Home("Overworld", 0, 64, 0));
    }

    @Test
    void rejectsUnsupportedSchemaAndCorruptStoredFields() {
        PopulationNpcIdentity identity = new PopulationNpcIdentity(
                UUID.randomUUID(), PopulationNpcIdentity.Role.NEUTRAL,
                "travellers", "Wanderer",
                new PopulationNpcIdentity.Home("minecraft:overworld", 0, 64, 0));

        Map<String, String> unsupported = new HashMap<>(identity.toStorage());
        unsupported.put("schema-version", "2");
        assertThrows(IllegalArgumentException.class,
                () -> PopulationNpcIdentity.fromStorage(unsupported));

        Map<String, String> corrupt = new HashMap<>(identity.toStorage());
        corrupt.put("npc-id", "not-a-uuid");
        assertThrows(IllegalArgumentException.class,
                () -> PopulationNpcIdentity.fromStorage(corrupt));

        Map<String, String> missing = new HashMap<>(identity.toStorage());
        missing.remove("home-world");
        assertThrows(IllegalArgumentException.class,
                () -> PopulationNpcIdentity.fromStorage(missing));
    }

    @Test
    void acceptsEveryConfiguredPopulationRole() {
        var home = new PopulationNpcIdentity.Home("minecraft:overworld", 0, 64, 0);
        for (PopulationNpcIdentity.Role role : PopulationNpcIdentity.Role.values()) {
            assertEquals(role, new PopulationNpcIdentity(UUID.randomUUID(), role,
                    "settlement/one", "Inhabitant", home).role());
        }
    }
}
