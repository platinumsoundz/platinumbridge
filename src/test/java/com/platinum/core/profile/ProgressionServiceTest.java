package com.platinum.core.profile;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ProgressionServiceTest {

    private final ProgressionService progression = new ProgressionService(100L, 50L, 1000);

    @Test
    void cumulativeThresholdsIncreaseByConfiguredCurve() {
        assertEquals(0L, progression.experienceRequiredForLevel(1));
        assertEquals(100L, progression.experienceRequiredForLevel(2));
        assertEquals(250L, progression.experienceRequiredForLevel(3));
        assertEquals(450L, progression.experienceRequiredForLevel(4));
    }

    @Test
    void experienceDeterminesLevelAtExactBoundaries() {
        assertEquals(1, progression.levelForExperience(99L));
        assertEquals(2, progression.levelForExperience(100L));
        assertEquals(2, progression.levelForExperience(249L));
        assertEquals(3, progression.levelForExperience(250L));
    }

    @Test
    void addingExperienceUpdatesBothExperienceAndLevel() {
        PlayerProfile profile = new PlayerProfile(java.util.UUID.randomUUID());
        ProgressionService.ProgressionChange change = progression.addExperience(profile, 250L);
        assertEquals(250L, profile.experience());
        assertEquals(3, profile.level());
        assertEquals(1, change.previousLevel());
        assertEquals(3, change.level());
        assertTrue(change.levelChanged());
    }

    @Test
    void settingLevelSynchronizesItsMinimumExperienceThreshold() {
        PlayerProfile profile = new PlayerProfile(java.util.UUID.randomUUID());
        progression.setLevel(profile, 4);
        assertEquals(450L, profile.experience());
        assertEquals(4, profile.level());
    }

    @Test
    void rejectsNegativeExperienceAndOutOfRangeLevels() {
        PlayerProfile profile = new PlayerProfile(java.util.UUID.randomUUID());
        assertThrows(IllegalArgumentException.class, () -> progression.addExperience(profile, -1L));
        assertThrows(IllegalArgumentException.class, () -> progression.setLevel(profile, 1001));
    }


    @Test
    void progressSnapshotReportsCurrentAndRemainingExperience() {
        PlayerProfile profile = new PlayerProfile(java.util.UUID.randomUUID());
        progression.addExperience(profile, 175L);
        ProgressionService.ProgressSnapshot snapshot = progression.snapshot(profile);
        assertEquals(2, snapshot.level());
        assertEquals(100L, snapshot.currentLevelThreshold());
        assertEquals(250L, snapshot.nextLevelThreshold());
        assertEquals(75L, snapshot.experienceIntoLevel());
        assertEquals(75L, snapshot.experienceRemaining());
        assertEquals(50.0D, snapshot.percentComplete(), 0.0001D);
        assertFalse(snapshot.maximumLevelReached());
    }

    @Test
    void maximumLevelSnapshotDoesNotRequestAnotherLevel() {
        ProgressionService capped = new ProgressionService(10L, 0L, 2);
        PlayerProfile profile = new PlayerProfile(java.util.UUID.randomUUID());
        capped.setLevel(profile, 2);
        ProgressionService.ProgressSnapshot snapshot = capped.snapshot(profile);
        assertEquals(2, snapshot.level());
        assertTrue(snapshot.maximumLevelReached());
        assertEquals(100.0D, snapshot.percentComplete());
    }
}
