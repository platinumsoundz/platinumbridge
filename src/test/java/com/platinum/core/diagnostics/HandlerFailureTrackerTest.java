package com.platinum.core.diagnostics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HandlerFailureTrackerTest {
    @Test
    void disablesOnlyAfterConsecutiveFailuresReachThreshold() {
        HandlerFailureTracker tracker = new HandlerFailureTracker(3);
        assertFalse(tracker.recordFailure());
        assertEquals(1, tracker.consecutiveFailures());
        tracker.recordSuccess();
        assertEquals(0, tracker.consecutiveFailures());
        assertFalse(tracker.recordFailure());
        assertFalse(tracker.recordFailure());
        assertTrue(tracker.recordFailure());
        assertTrue(tracker.disabled());
        assertFalse(tracker.recordFailure());
    }

    @Test
    void rejectsAnInvalidThreshold() {
        assertThrows(IllegalArgumentException.class, () -> new HandlerFailureTracker(0));
    }
}
