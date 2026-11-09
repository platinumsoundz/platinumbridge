package com.platinum.core.profile;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PlayerProfileTest {

    @Test
    void clampsProgressionToSafeMinimums() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        profile.setExperience(-10);
        profile.setLevel(0);

        assertEquals(0L, profile.experience());
        assertEquals(1, profile.level());
    }

    @Test
    void normalizesAndTracksAbilityIds() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        profile.unlockAbility("Movement.DoubleJump");

        assertTrue(profile.hasAbility("movement.doublejump"));
        profile.lockAbility("MOVEMENT.DOUBLEJUMP");
        assertFalse(profile.hasAbility("movement.doublejump"));
    }

    @Test
    void rejectsInvalidStatistics() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());

        assertThrows(IllegalArgumentException.class,
                () -> profile.setStatistic("walk.distance", Double.NaN));
        assertThrows(IllegalArgumentException.class,
                () -> profile.addStatistic("walk.distance", Double.POSITIVE_INFINITY));
    }

    @Test
    void exposesReadOnlyViews() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        profile.unlockAbility("movement.jump");

        assertThrows(UnsupportedOperationException.class,
                () -> profile.unlockedAbilities().add("movement.roll"));
    }
}
