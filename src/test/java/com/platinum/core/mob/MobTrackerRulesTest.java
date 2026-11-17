package com.platinum.core.mob;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MobTrackerRulesTest {
    @Test
    void unseenMobsAreNotTrackedAndSpottedMemoryExpires() {
        long now = 10_000L;
        assertFalse(MobTrackerRules.shouldTrack(false, 0L, 0L, now));
        assertTrue(MobTrackerRules.shouldTrack(true, 0L, 0L, now));
        assertTrue(MobTrackerRules.shouldTrack(false, now + 1L, 0L, now));
        assertFalse(MobTrackerRules.shouldTrack(false, now, 0L, now));
    }

    @Test
    void engagementMemoryKeepsACombatMobVisibleOnlyUntilItsExpiry() {
        long now = 20_000L;
        assertTrue(MobTrackerRules.shouldTrack(false, 0L, now + 6_000L, now));
        assertFalse(MobTrackerRules.shouldTrack(false, 0L, now, now));
    }

    @Test
    void higherMobRanksTakePriorityAndEngagementBreaksSameRankTies() {
        assertTrue(MobTrackerRules.priority("boss", false) > MobTrackerRules.priority("champion", true));
        assertTrue(MobTrackerRules.priority("champion", false) > MobTrackerRules.priority("elite", true));
        assertTrue(MobTrackerRules.priority("elite", true) > MobTrackerRules.priority("elite", false));
        assertEquals(MobTrackerRules.priority("common", false), MobTrackerRules.priority("unknown", false));
    }
}
