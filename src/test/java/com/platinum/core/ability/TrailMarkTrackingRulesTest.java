package com.platinum.core.ability;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TrailMarkTrackingRulesTest {
    @Test
    void trackingStopsWhenEitherParticipantOrCompassOwnershipIsLost() {
        assertTrue(TrailMarkTrackingRules.shouldContinue(true, true, true, true, true));
        assertFalse(TrailMarkTrackingRules.shouldContinue(false, true, true, true, true));
        assertFalse(TrailMarkTrackingRules.shouldContinue(true, false, true, true, true));
        assertFalse(TrailMarkTrackingRules.shouldContinue(true, true, false, true, true));
        assertFalse(TrailMarkTrackingRules.shouldContinue(true, true, true, false, true));
        assertFalse(TrailMarkTrackingRules.shouldContinue(true, true, true, true, false));
    }

    @Test
    void compassIsRestoredOnlyWhileTrailMarkStillOwnsTheTarget() {
        assertTrue(TrailMarkTrackingRules.shouldRestoreCompass(true));
        assertFalse(TrailMarkTrackingRules.shouldRestoreCompass(false));
    }

    @Test
    void trackingDurationNeverBecomesNegative() {
        assertEquals(155, TrailMarkTrackingRules.remainingTicks(160, 5));
        assertEquals(0, TrailMarkTrackingRules.remainingTicks(5, 5));
        assertEquals(0, TrailMarkTrackingRules.remainingTicks(5, 20));
        assertEquals(5, TrailMarkTrackingRules.remainingTicks(5, 0));
        assertEquals(0, TrailMarkTrackingRules.remainingTicks(-1, 5));
    }
}
