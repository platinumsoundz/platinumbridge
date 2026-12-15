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
        assertEquals(130L, profile.longStatistic("skills.fishing.experience"));
        assertEquals(3L, profile.longStatistic("skills.fishing.level"));
    }

    @Test
    void skillExperienceRemainsExactAboveDoubleIntegerPrecisionLimit() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        long exact = 9_007_199_254_740_993L;
        profile.setLongStatistic("skills.mining.experience", exact);
        assertEquals(exact, skills.snapshot(profile, "mining").totalExperience());
        skills.addExperience(profile, "mining", 7L);
        assertEquals(exact + 7L, profile.longStatistic("skills.mining.experience"));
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
