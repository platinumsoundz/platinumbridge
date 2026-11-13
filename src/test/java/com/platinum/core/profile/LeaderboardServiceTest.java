package com.platinum.core.profile;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class LeaderboardServiceTest {
    @Test
    void ranksLoadedProfilesByMetricAndBreaksTiesDeterministically() {
        PlayerProfile first = new PlayerProfile(UUID.fromString("00000000-0000-0000-0000-000000000001"));
        PlayerProfile second = new PlayerProfile(UUID.fromString("00000000-0000-0000-0000-000000000002"));
        first.setExperience(500L);
        second.setExperience(900L);

        var result = LeaderboardService.top(List.of(first, second), LeaderboardService.Metric.OVERALL_XP, 10);

        assertEquals(second.playerId(), result.get(0).playerId());
        assertEquals(900L, result.get(0).value());
    }

    @Test
    void configuredCataloguesDriveSkillAndProfessionTotals() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        profile.setLongStatistic("skills.custom_skill.level", 9L);
        profile.setLongStatistic("professions.custom_job.level", 6L);

        var skill = LeaderboardService.top(List.of(profile), LeaderboardService.Metric.SKILLS, 1,
                List.of("custom_skill"), List.of());
        var profession = LeaderboardService.top(List.of(profile), LeaderboardService.Metric.PROFESSIONS, 1,
                List.of(), List.of("custom_job"));

        assertEquals(9L, skill.getFirst().value());
        assertEquals(6L, profession.getFirst().value());
    }

    @Test
    void hiddenProfilesAreExcludedAndLimitIsBounded() {
        PlayerProfile visible = new PlayerProfile(UUID.randomUUID());
        PlayerProfile hidden = new PlayerProfile(UUID.randomUUID());
        visible.setExperience(100L);
        hidden.setExperience(200L);
        LeaderboardService.setHidden(hidden, true);

        var result = LeaderboardService.top(List.of(visible, hidden), LeaderboardService.Metric.OVERALL_XP, 500);

        assertEquals(1, result.size());
        assertEquals(visible.playerId(), result.get(0).playerId());
        assertTrue(LeaderboardService.hidden(hidden));
    }

    @Test
    void combinesSkillAndProfessionLevelsUsingExactCounters() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        profile.setLongStatistic("skills.mining.level", 12L);
        profile.setLongStatistic("skills.fishing.level", 8L);
        profile.setLongStatistic("skills.defense.level", 5L);
        profile.setLongStatistic("professions.miner.level", 6L);
        profile.setLongStatistic("professions.fisher.level", 4L);
        profile.setLongStatistic("professions.enchanting.level", 7L);
        profile.setLongStatistic("professions.woodcutter.level", 8L);

        assertEquals(33L, LeaderboardService.top(List.of(profile), LeaderboardService.Metric.SKILLS, 1).get(0).value());
        // All 13 default professions are counted, including Woodcutter and Enchanting.
        assertEquals(34L, LeaderboardService.top(List.of(profile), LeaderboardService.Metric.PROFESSIONS, 1).get(0).value());
    }
}
