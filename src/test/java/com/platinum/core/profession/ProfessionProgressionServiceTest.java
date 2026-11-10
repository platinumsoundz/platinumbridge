package com.platinum.core.profession;

import com.platinum.core.profile.PlayerProfile;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ProfessionProgressionServiceTest {
    @Test
    void awardsProfileBackedXpAndCalculatesLevelProgress() {
        ProfessionProgressionService service = new ProfessionProgressionService(
                100L, 50L, 100, Set.of("miner"));
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());

        var change = service.award(profile, "miner", 100L);

        assertEquals(1, change.before().level());
        assertEquals(2, change.after().level());
        assertEquals(100L, change.after().totalExperience());
        assertEquals(0L, change.after().experienceRemaining());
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
        assertEquals(Long.MAX_VALUE, service.xpRequiredForLevel(3));
    }
}
