package com.platinum.core.announcement;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AnnouncementRulesTest {

    @Test
    void appliesCooldownPerAnnouncementKey() {
        AnnouncementRules rules = new AnnouncementRules();

        assertTrue(rules.allow("world-events:world-a:blood-moon", 1_000L, 10_000L));
        assertFalse(rules.allow("world-events:world-a:blood-moon", 10_999L, 10_000L));
        assertTrue(rules.allow("world-events:world-a:blood-moon", 11_000L, 10_000L));
        assertTrue(rules.allow("world-events:world-b:blood-moon", 1_001L, 10_000L));
    }

    @Test
    void rejectsInvalidKeysTimesAndCooldowns() {
        AnnouncementRules rules = new AnnouncementRules();

        assertFalse(rules.allow("../bad", 1L, 1L));
        assertFalse(rules.allow("valid-key", -1L, 1L));
        assertFalse(rules.allow("valid-key", 1L, -1L));
        assertFalse(rules.allow("valid-key", 1L, AnnouncementRules.MAX_COOLDOWN_MILLIS + 1L));
    }

    @Test
    void clockMovingBackwardsDoesNotBypassCooldown() {
        AnnouncementRules rules = new AnnouncementRules();

        assertTrue(rules.allow("boss-defeats:world-a:wither", 10_000L, 30_000L));
        assertFalse(rules.allow("boss-defeats:world-a:wither", 9_000L, 30_000L));
    }

    @Test
    void zeroCooldownAllowsEveryAnnouncementWithoutGrowingState() {
        AnnouncementRules rules = new AnnouncementRules();

        assertTrue(rules.allow("community:tournament:announcement", 1L, 0L));
        assertTrue(rules.allow("community:tournament:announcement", 2L, 0L));
        assertEquals(0, rules.trackedKeyCount());
    }

    @Test
    void trackedCooldownStateIsBounded() {
        AnnouncementRules rules = new AnnouncementRules();
        for (int index = 0; index < AnnouncementRules.MAX_TRACKED_KEYS + 50; index++) {
            assertTrue(rules.allow("rare-drops:world-a:item-" + index, index + 1L, 60_000L));
        }
        assertEquals(AnnouncementRules.MAX_TRACKED_KEYS, rules.trackedKeyCount());
    }
}
