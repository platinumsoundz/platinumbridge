package com.platinum.core.community;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ReportCooldownRulesTest {
    @Test
    void enforcesCooldownAndAllowsSubmissionAtExpiry() {
        assertTrue(ReportCooldownRules.isActive(100_000L, 129_999L, 30_000L));
        assertFalse(ReportCooldownRules.isActive(100_000L, 130_000L, 30_000L));
    }

    @Test
    void protectsAgainstClockMovingBackwards() {
        assertTrue(ReportCooldownRules.isActive(100_000L, 90_000L, 30_000L));
    }

    @Test
    void ignoresMissingOrDisabledCooldowns() {
        assertFalse(ReportCooldownRules.isActive(0L, 100_000L, 30_000L));
        assertFalse(ReportCooldownRules.isActive(100_000L, 100_000L, 0L));
    }
}
