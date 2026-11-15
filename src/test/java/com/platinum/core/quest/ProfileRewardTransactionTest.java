package com.platinum.core.quest;

import com.platinum.core.profile.PlayerProfile;
import com.platinum.core.profile.ProgressionService;
import com.platinum.core.transaction.TransactionId;
import org.junit.jupiter.api.Test;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

class ProfileRewardTransactionTest {
    private ProgressionService progression() {
        return new ProgressionService(100L, 50L, 100);
    }

    @Test
    void commitsClaimAndXpTogetherAndRejectsDuplicateClaim() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        var first = ProfileRewardTransaction.commit(profile, "quests.first.completed", 30L,
                progression(), () -> "achievement", ignored -> { }, () -> true);
        var duplicate = ProfileRewardTransaction.commit(profile, "quests.first.completed", 30L,
                progression(), () -> "duplicate", ignored -> { }, () -> true);

        assertTrue(first.committed());
        assertEquals("achievement", first.stagedValue());
        assertFalse(duplicate.committed());
        assertEquals(30L, profile.experience());
        assertEquals(1L, profile.longStatistic("quests.first.completed"));
    }

    @Test
    void typedTransactionIdCreatesStableProfileClaimMarker() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        TransactionId id = TransactionId.deterministic("quest", "player:quest:chapter-one");
        var result = ProfileRewardTransaction.commit(profile, id, 25L,
                progression(), () -> "unlock", ignored -> { }, () -> true);
        assertTrue(result.committed());
        assertEquals(1L, profile.longStatistic(id.profileClaimKey()));
    }

    @Test
    void failedPersistenceRollsBackClaimXpAndStagedUnlockForRetry() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        AtomicBoolean rolledBack = new AtomicBoolean();
        var result = ProfileRewardTransaction.commit(profile, "challenges.daily.completed", 40L,
                progression(), () -> "cosmetic", ignored -> rolledBack.set(true), () -> false);

        assertFalse(result.committed());
        assertTrue(rolledBack.get());
        assertEquals(0L, profile.experience());
        assertEquals(1, profile.level());
        assertEquals(0L, profile.longStatistic("challenges.daily.completed"));
    }

    @Test
    void progressionFailureLeavesClaimAvailableForRetry() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        profile.setExperience(Long.MAX_VALUE);
        var result = ProfileRewardTransaction.commit(profile, "quests.overflow.completed", 1L,
                progression(), () -> null, ignored -> { }, () -> true);

        assertFalse(result.committed());
        assertEquals(0L, profile.longStatistic("quests.overflow.completed"));
        assertEquals(Long.MAX_VALUE, profile.experience());
    }

    @Test
    void anyExistingNonZeroClaimMarkerBlocksASecondReward() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        profile.setLongStatistic("quests.first.completed", 2L);

        var duplicate = ProfileRewardTransaction.commit(profile, "quests.first.completed", 30L,
                progression(), () -> "duplicate", ignored -> { }, () -> true);

        assertFalse(duplicate.committed());
        assertEquals(0L, profile.experience());
        assertEquals(2L, profile.longStatistic("quests.first.completed"));
    }

    @Test
    void rejectsUnboundedOrMalformedClaimKeys() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        assertThrows(IllegalArgumentException.class, () -> ProfileRewardTransaction.commit(
                profile, "quests.first completed", 10L, progression(), () -> null, ignored -> { }, () -> true));
        assertThrows(IllegalArgumentException.class, () -> ProfileRewardTransaction.commit(
                profile, "q".repeat(161), 10L, progression(), () -> null, ignored -> { }, () -> true));
    }


}
