package com.platinum.core.ability;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TrailMarkTrackingRulesTest {
    @Test
    void abilityActivatesOnlyFromGroundedNonSprintingSneakWithUnlockAndTarget() {
        assertTrue(TrailMarkTrackingRules.shouldActivate(true, true, true, false, true, true, true));
        assertFalse(TrailMarkTrackingRules.shouldActivate(false, true, true, false, true, true, true));
        assertFalse(TrailMarkTrackingRules.shouldActivate(true, false, true, false, true, true, true));
        assertFalse(TrailMarkTrackingRules.shouldActivate(true, true, false, false, true, true, true));
        assertFalse(TrailMarkTrackingRules.shouldActivate(true, true, true, true, true, true, true));
        assertFalse(TrailMarkTrackingRules.shouldActivate(true, true, true, false, false, true, true));
        assertFalse(TrailMarkTrackingRules.shouldActivate(true, true, true, false, true, false, true));
        assertFalse(TrailMarkTrackingRules.shouldActivate(true, true, true, false, true, true, false));
    }

    @Test
    void targetRangeUsesAnInclusiveThreeDimensionalRadius() {
        assertTrue(TrailMarkTrackingRules.withinRange(24.0D * 24.0D, 24.0D));
        assertTrue(TrailMarkTrackingRules.withinRange(23.99D * 23.99D, 24.0D));
        assertFalse(TrailMarkTrackingRules.withinRange(24.01D * 24.01D, 24.0D));
        assertFalse(TrailMarkTrackingRules.withinRange(Double.NaN, 24.0D));
        assertFalse(TrailMarkTrackingRules.withinRange(-1.0D, 24.0D));
        assertFalse(TrailMarkTrackingRules.withinRange(1.0D, Double.POSITIVE_INFINITY));
        assertFalse(TrailMarkTrackingRules.withinRange(1.0D, -1.0D));
    }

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
