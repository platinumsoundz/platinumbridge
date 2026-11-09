package com.platinum.core.profile;

import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class SkillProgressionServiceTest {

    private final SkillProgressionService skills =
            new SkillProgressionService(50L, 25L, 100, Set.of("mining", "fishing"));

    @Test
    void skillLevelsUseIndependentCumulativeCurves() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        skills.addExperience(profile, "mining", 50L);
        assertEquals(2, skills.snapshot(profile, "mining").level());
        assertEquals(1, skills.snapshot(profile, "fishing").level());
    }

    @Test
    void snapshotReportsProgressWithinCurrentLevel() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        var change = skills.addExperience(profile, "mining", 60L);
        assertEquals(2, change.after().level());
        assertEquals(10L, change.after().experienceIntoLevel());
        assertEquals(65L, change.after().experienceRemaining());
        assertEquals(13.3333D, change.after().percentComplete(), 0.001D);
    }

    @Test
    void addingExperiencePersistsLevelAndExperienceInProfileStatistics() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        skills.addExperience(profile, "fishing", 130L);
        assertEquals(130.0D, profile.statistic("skills.fishing.experience"));
        assertEquals(3.0D, profile.statistic("skills.fishing.level"));
    }

    @Test
    void rejectsUnknownSkillsAndNegativeExperience() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        assertThrows(IllegalArgumentException.class, () -> skills.addExperience(profile, "alchemy", 5L));
        assertThrows(IllegalArgumentException.class, () -> skills.addExperience(profile, "mining", -1L));
    }

    @Test
    void maximumLevelCapsProgression() {
        SkillProgressionService capped = new SkillProgressionService(10L, 0L, 2, Set.of("mining"));
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        capped.addExperience(profile, "mining", 500L);
        var snapshot = capped.snapshot(profile, "mining");
        assertEquals(2, snapshot.level());
        assertTrue(snapshot.maximumLevelReached());
        assertEquals(0L, snapshot.experienceRemaining());
    }
}
