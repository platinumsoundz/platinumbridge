package com.platinum.core.combat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CombatSafeZoneTest {
    @Test
    void containsInclusiveCoordinatesOnlyInNamedWorld() {
        CombatSafeZone zone = new CombatSafeZone("world", 0, 60, 0, 20, 100, 20);
        assertTrue(zone.contains("world", 0, 60, 0));
        assertTrue(zone.contains("world", 20, 100, 20));
        assertFalse(zone.contains("world", 21, 80, 10));
        assertFalse(zone.contains("world_nether", 10, 80, 10));
    }

    @Test
    void rejectsInvalidBounds() {
        assertThrows(IllegalArgumentException.class,
                () -> new CombatSafeZone("world", 10, 0, 0, 0, 10, 10));
        assertThrows(IllegalArgumentException.class,
                () -> new CombatSafeZone("world", Double.NaN, 0, 0, 10, 10, 10));
    }
}
