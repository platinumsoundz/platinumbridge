package com.platinum.core.profile;

import org.junit.jupiter.api.Test;

import com.platinum.core.sleeve.SleeveIds;
import com.platinum.core.content.ContentInstance;
import com.platinum.core.content.ContentId;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PlayerProfileTest {

    @Test
    void interfaceProfileDefaultsToClassicAndCyclesDeterministically() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        assertEquals(InterfaceProfile.CLASSIC, profile.interfaceProfile());
        assertEquals(InterfaceProfile.COMPACT, profile.interfaceProfile().next());
        profile.setInterfaceProfile(InterfaceProfile.ACCESSIBILITY);
        assertEquals(InterfaceProfile.ACCESSIBILITY, profile.interfaceProfile());
    }

    @Test
    void accessibilityProfileUsesReducedMotionWithoutChangingOtherProfiles() {
        assertFalse(InterfaceProfile.CLASSIC.reducedMotionDefault());
        assertFalse(InterfaceProfile.COMPACT.reducedMotionDefault());
        assertFalse(InterfaceProfile.RPG.reducedMotionDefault());
        assertFalse(InterfaceProfile.MINIMAL.reducedMotionDefault());
        assertTrue(InterfaceProfile.ACCESSIBILITY.reducedMotionDefault());
    }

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
    void tracksGenericCreatureAndVehicleOwnershipWithoutConfusingSleeves() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        var creature = new com.platinum.core.content.ContentId("platinum", "storm_wolf");
        var vehicle = new com.platinum.core.content.ContentId("platinum", "hover_buggy");

        profile.ownContent(creature);
        profile.ownContent(vehicle);

        assertTrue(profile.ownsContent(creature));
        assertTrue(profile.ownsContent(vehicle));
        assertThrows(IllegalArgumentException.class, () -> profile.hasSleeve(creature));
        assertEquals(2, profile.ownedContent().size());
        assertThrows(UnsupportedOperationException.class,
                () -> profile.ownedContent().clear());

        profile.releaseContent(creature);
        assertFalse(profile.ownsContent(creature));
        assertTrue(profile.ownsContent(vehicle));
    }

    @Test
    void supportsMultipleIndependentInstancesOfTheSameContentDefinition() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        ContentId species = ContentId.parse("platinum:storm_wolf");
        ContentInstance first = ContentInstance.create(species);
        ContentInstance second = ContentInstance.create(species);

        profile.addContentInstance(first);
        profile.addContentInstance(second);
        assertEquals(2, profile.contentInstances().size());
        assertTrue(profile.ownsContent(species));
        assertThrows(IllegalStateException.class, () -> profile.releaseContent(species));

        profile.updateContentInstance(new ContentInstance(first.instanceId(), species,
                4, 250L, "Tempest", java.util.Map.of("health", 50.0D), java.util.Map.of()));
        assertEquals(4, profile.contentInstance(first.instanceId()).orElseThrow().level());
        assertTrue(profile.removeContentInstance(first.instanceId()).isPresent());
        assertTrue(profile.ownsContent(species));
        assertTrue(profile.removeContentInstance(second.instanceId()).isPresent());
        profile.releaseContent(species);
        assertFalse(profile.ownsContent(species));
    }

    @Test
    void cannotReleaseSleeveDefinitionWhileAnOwnedInstanceUsesIt() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        profile.unlockSleeve(SleeveIds.SLEEVE_1);
        profile.addContentInstance(ContentInstance.create(SleeveIds.SLEEVE_1));

        assertThrows(IllegalStateException.class, () -> profile.lockSleeve(SleeveIds.SLEEVE_1));
        assertTrue(profile.hasSleeve(SleeveIds.SLEEVE_1));
    }

    @Test
    void rejectsDuplicateContentInstanceIds() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        ContentInstance instance = ContentInstance.create(ContentId.parse("platinum:hover_buggy"));
        profile.addContentInstance(instance);
        assertThrows(IllegalArgumentException.class, () -> profile.addContentInstance(instance));
    }

    @Test
    void sleeveOwnershipIsAlsoIncludedInGenericContentOwnership() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        profile.unlockSleeve(SleeveIds.SLEEVE_1);
        assertTrue(profile.ownsContent(SleeveIds.SLEEVE_1));
        profile.lockSleeve(SleeveIds.SLEEVE_1);
        assertFalse(profile.ownsContent(SleeveIds.SLEEVE_1));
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
    void storesExactLongCountersAndRejectsOverflow() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        profile.setLongStatistic("skills.mining.experience", 9_007_199_254_740_993L);
        assertEquals(9_007_199_254_740_993L, profile.longStatistic("skills.mining.experience"));
        assertThrows(ArithmeticException.class,
                () -> profile.addLongStatistic("skills.mining.experience", Long.MAX_VALUE));
        assertThrows(IllegalArgumentException.class,
                () -> profile.setLongStatistic("skills.mining.experience", -1L));
    }

    @Test
    void exposesReadOnlyViews() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        profile.unlockAbility("movement.jump");

        assertThrows(UnsupportedOperationException.class,
                () -> profile.unlockedAbilities().add("movement.roll"));
    }

    @Test
    void explicitAbilityRevocationSurvivesProgressionReconciliation() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        profile.unlockAbility("movement.air_dash");
        profile.lockAbility("movement.air_dash");

        assertFalse(profile.hasAbility("movement.air_dash"));
        assertTrue(profile.isAbilityLocked("movement.air_dash"));

        profile.unlockAbility("movement.air_dash");
        assertTrue(profile.hasAbility("movement.air_dash"));
        assertFalse(profile.isAbilityLocked("movement.air_dash"));
    }

    @Test
    void progressionRollbackCanRemoveGrantWithoutCreatingManualLock() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        profile.unlockAbility("movement.double_jump");
        profile.removeAbilityUnlock("movement.double_jump");

        assertFalse(profile.hasAbility("movement.double_jump"));
        assertFalse(profile.isAbilityLocked("movement.double_jump"));
    }
}
