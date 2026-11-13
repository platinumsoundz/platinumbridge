package com.platinum.core.profession;

import com.platinum.core.profile.PlayerProfile;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ProfessionProgressionServiceTest {
    @Test
    void defaultProfessionCatalogueIncludesEnchantingProgression() {
        ProfessionProgressionService service = new ProfessionProgressionService(
                100L, 50L, 100, ProfessionProgressionService.DEFAULT_PROFESSIONS);
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        assertTrue(service.professions().contains("enchanting"));
        assertTrue(service.professions().contains("woodcutter"));
        var change = service.award(profile, "enchanting", 3L);
        assertEquals(3L, change.after().totalExperience());
    }

    @Test
    void awardsProfileBackedXpAndCalculatesLevelProgress() {
        ProfessionProgressionService service = new ProfessionProgressionService(
                100L, 50L, 100, Set.of("miner"));
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());

        var change = service.award(profile, "miner", 100L);

        assertEquals(1, change.before().level());
        assertEquals(2, change.after().level());
        assertEquals(100L, change.after().totalExperience());
        assertEquals(150L, change.after().experienceRemaining());
        assertEquals(2, profile.longStatistic("professions.miner.level"));
    }

    @Test
    void rejectsUnknownProfessionAndNegativeRewards() {
        ProfessionProgressionService service = new ProfessionProgressionService(
                100L, 50L, 100, Set.of("miner"));
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        assertThrows(IllegalArgumentException.class, () -> service.snapshot(profile, "wizard"));
        assertThrows(IllegalArgumentException.class, () -> service.award(profile, "miner", -1L));
    }

    @Test
    void capsLevelAndAvoidsLongOverflowInCurve() {
        ProfessionProgressionService service = new ProfessionProgressionService(
                1L, 1L, 3, Set.of("miner"));
        assertEquals(3, service.levelForExperience(Long.MAX_VALUE));
        assertEquals(3L, service.xpRequiredForLevel(3));
    }
    @Test
    void activeJobSelectionIsProfileBackedAndProvidesMatchingActionBonus() {
        ProfessionProgressionService service = new ProfessionProgressionService(
                100L, 50L, 100, Set.of("miner", "farmer"));
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        assertTrue(service.selectActiveJob(profile, "miner"));
        assertEquals("miner", service.activeJob(profile));
        assertFalse(service.selectActiveJob(profile, "farmer"));
        var change = service.award(profile, "miner", 8L);
        assertEquals(10L, change.awardedExperience());
        assertEquals(10L, change.after().totalExperience());
        var other = service.award(profile, "farmer", 8L);
        assertEquals(8L, other.awardedExperience());
    }

    @Test
    void stableActiveJobIdentitySurvivesCatalogueReorderingAndAdditions() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        ProfessionProgressionService original = new ProfessionProgressionService(
                100L, 50L, 100, Set.of("miner", "farmer"));
        assertTrue(original.selectActiveJob(profile, "miner"));
        long stableId = profile.longStatistic("professions.active-job-id");

        ProfessionProgressionService expanded = new ProfessionProgressionService(
                100L, 50L, 100, Set.of("woodcutter", "farmer", "miner"));
        assertEquals("miner", expanded.activeJob(profile));
        assertEquals(stableId, profile.longStatistic("professions.active-job-id"));
    }

    @Test
    void migratesLegacySortedIndexUsingTheOriginalDefaultCatalogueOrder() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        profile.setLongStatistic("professions.active-job", 12L); // legacy sorted slot for Miner
        ProfessionProgressionService service = new ProfessionProgressionService(
                100L, 50L, 100, ProfessionProgressionService.DEFAULT_PROFESSIONS);

        assertEquals("miner", service.activeJob(profile));
        assertEquals(0L, profile.longStatistic("professions.active-job"));
        assertTrue(profile.longStatistic("professions.active-job-id") > 0L);
    }

    @Test
    void activeJobSelectionRejectsUnknownJobsAndCanBeClearedWithConfirmation() {
        ProfessionProgressionService service = new ProfessionProgressionService(
                100L, 50L, 100, Set.of("miner"));
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        assertThrows(IllegalArgumentException.class, () -> service.selectActiveJob(profile, "wizard"));
        assertTrue(service.selectActiveJob(profile, "miner"));
        assertFalse(service.clearActiveJob(profile, false));
        assertEquals("miner", service.activeJob(profile));
        assertTrue(service.clearActiveJob(profile, true));
        assertTrue(service.activeJob(profile).isEmpty());
    }

}
