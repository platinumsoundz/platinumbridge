package com.platinum.core.profile;

import org.junit.jupiter.api.Test;

import com.platinum.core.sleeve.SleeveIds;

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
    void tracksOwnedAndEquippedSleevesWithoutAllowingUnownedEquipment() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());

        assertThrows(IllegalStateException.class, () -> profile.equipSleeve(SleeveIds.SLEEVE_1));
        profile.unlockSleeve(SleeveIds.SLEEVE_1);
        profile.equipSleeve(SleeveIds.SLEEVE_1);
        assertTrue(profile.hasSleeve(SleeveIds.SLEEVE_1));
        assertEquals(SleeveIds.SLEEVE_1, profile.equippedSleeve().orElseThrow());

        profile.lockSleeve(SleeveIds.SLEEVE_1);
        assertFalse(profile.hasSleeve(SleeveIds.SLEEVE_1));
        assertTrue(profile.equippedSleeve().isEmpty());
    }

    @Test
    void rejectsNonSleeveContentIdsInPlayerOwnership() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        assertThrows(IllegalArgumentException.class, () ->
                profile.unlockSleeve(new com.platinum.core.content.ContentId("platinum", "platinum_sword")));
    }

    @Test
    void persistsMovementDistanceAsAProfileStatisticValue() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());

        profile.addStatistic("movement.distance", 12.5D);
        profile.addStatistic("MOVEMENT.DISTANCE", 7.5D);

        assertEquals(20.0D, profile.statistic("movement.distance"), 0.000001D);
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
