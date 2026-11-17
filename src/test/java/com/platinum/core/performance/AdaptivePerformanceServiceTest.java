package com.platinum.core.performance;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AdaptivePerformanceServiceTest {
    @Test
    void snapshotCalculatesMemoryPressureSafely() {
        var snapshot = new AdaptivePerformanceService.Snapshot(
                Instant.parse("2026-11-14T00:00:00Z"),
                19.5, 850L, 1_000L, 0.5, 8, 2, 12, 40, 3,
                AdaptivePerformanceService.Pressure.ELEVATED, 75);

        assertEquals(85.0, snapshot.memoryUsePercent(), 0.0001);
    }

    @Test
    void snapshotWithNoMaximumHeapReportsZeroPercent() {
        var snapshot = new AdaptivePerformanceService.Snapshot(
                Instant.parse("2026-11-14T00:00:00Z"),
                20.0, 850L, 0L, -1.0, 8, 0, 0, 0, 0,
                AdaptivePerformanceService.Pressure.NORMAL, 100);

        assertEquals(0.0, snapshot.memoryUsePercent(), 0.0001);
    }

    @Test
    void naturalItemDespawnNoticesAreSilentByDefault() {
        var policy = new AdaptivePerformanceService.ItemDespawnNoticePolicy(false, false);
        assertEquals(false, policy.enabled());
        assertEquals(false, policy.players());
        assertEquals(false, policy.admins());
    }

    @Test
    void playerAndAdminDespawnNoticesCanBeEnabledIndependently() {
        var playerOnly = new AdaptivePerformanceService.ItemDespawnNoticePolicy(true, false);
        var adminOnly = new AdaptivePerformanceService.ItemDespawnNoticePolicy(false, true);

        assertEquals(true, playerOnly.enabled());
        assertEquals(true, playerOnly.players());
        assertEquals(false, playerOnly.admins());
        assertEquals(true, adminOnly.enabled());
        assertEquals(false, adminOnly.players());
        assertEquals(true, adminOnly.admins());
    }


    @Test
    void classifiesPressureAtDocumentedBoundaries() {
        assertEquals(AdaptivePerformanceService.Pressure.NORMAL,
                AdaptivePerformanceService.classifyPressure(20.0, 84.9, 1499, 1199));
        assertEquals(AdaptivePerformanceService.Pressure.ELEVATED,
                AdaptivePerformanceService.classifyPressure(17.0, 85.0, 0, 0));
        assertEquals(AdaptivePerformanceService.Pressure.ELEVATED,
                AdaptivePerformanceService.classifyPressure(16.99, 80.0, 0, 0));
        assertEquals(AdaptivePerformanceService.Pressure.ELEVATED,
                AdaptivePerformanceService.classifyPressure(20.0, 80.0, 1500, 0));
        assertEquals(AdaptivePerformanceService.Pressure.ELEVATED,
                AdaptivePerformanceService.classifyPressure(20.0, 80.0, 0, 1200));
        assertEquals(AdaptivePerformanceService.Pressure.CRITICAL,
                AdaptivePerformanceService.classifyPressure(11.99, 80.0, 0, 0));
        assertEquals(AdaptivePerformanceService.Pressure.CRITICAL,
                AdaptivePerformanceService.classifyPressure(20.0, 95.0, 0, 0));
    }

    @Test
    void reportsRecommendationsWithoutEnablingAutomaticAdjustments() {
        assertEquals(100, AdaptivePerformanceService.recommendedWorkBudgetPercent(
                AdaptivePerformanceService.Pressure.NORMAL));
        assertEquals(75, AdaptivePerformanceService.recommendedWorkBudgetPercent(
                AdaptivePerformanceService.Pressure.ELEVATED));
        assertEquals(50, AdaptivePerformanceService.recommendedWorkBudgetPercent(
                AdaptivePerformanceService.Pressure.CRITICAL));
    }

}
