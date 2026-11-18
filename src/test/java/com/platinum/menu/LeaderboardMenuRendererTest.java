package com.platinum.menu;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LeaderboardMenuRendererTest {

    @Test
    void leaderboardSlotsRemainStableAndDefensivelyCopied() {
        int[] metricSlots = LeaderboardMenuRenderer.metricSlots();
        int[] resultSlots = LeaderboardMenuRenderer.resultSlots();

        assertArrayEquals(new int[]{10, 11, 12, 13}, metricSlots);
        assertArrayEquals(new int[]{16, 17, 18, 19, 20, 21, 22, 23, 24}, resultSlots);

        metricSlots[0] = 0;
        resultSlots[0] = 0;
        assertArrayEquals(new int[]{10, 11, 12, 13}, LeaderboardMenuRenderer.metricSlots());
        assertArrayEquals(new int[]{16, 17, 18, 19, 20, 21, 22, 23, 24},
                LeaderboardMenuRenderer.resultSlots());
    }

    @Test
    void snapshotCopiesMetricAndRankingLists() {
        var metrics = new ArrayList<>(List.of(
                new LeaderboardMenuRenderer.MetricEntry("Overall Platinum XP"),
                new LeaderboardMenuRenderer.MetricEntry("Achievement Points"),
                new LeaderboardMenuRenderer.MetricEntry("Combined Skill Levels"),
                new LeaderboardMenuRenderer.MetricEntry("Combined Profession Levels")));
        var entries = new ArrayList<>(List.of(
                new LeaderboardMenuRenderer.RankedEntry("PlayerOne", 900L)));
        var snapshot = new LeaderboardMenuRenderer.Snapshot(false, 0, metrics, entries);

        metrics.clear();
        entries.clear();

        assertEquals(4, snapshot.metrics().size());
        assertEquals(1, snapshot.entries().size());
        assertEquals("PlayerOne", snapshot.entries().getFirst().playerName());
        assertThrows(UnsupportedOperationException.class, () -> snapshot.metrics().clear());
        assertThrows(UnsupportedOperationException.class, () -> snapshot.entries().clear());
    }

    @Test
    void snapshotRejectsInvalidMetricAndEntryCounts() {
        var metric = new LeaderboardMenuRenderer.MetricEntry("Overall XP");
        assertThrows(IllegalArgumentException.class, () ->
                new LeaderboardMenuRenderer.Snapshot(false, 0, List.of(), List.of()));
        assertThrows(IllegalArgumentException.class, () ->
                new LeaderboardMenuRenderer.Snapshot(false, 4,
                        List.of(metric, metric, metric, metric), List.of()));
        assertThrows(IllegalArgumentException.class, () ->
                new LeaderboardMenuRenderer.Snapshot(false, 0,
                        List.of(metric, metric, metric, metric),
                        java.util.Collections.nCopies(10,
                                new LeaderboardMenuRenderer.RankedEntry("Player", 1L))));
    }

    @Test
    void metricAndRankedEntryRequireReadableLabels() {
        assertThrows(IllegalArgumentException.class, () ->
                new LeaderboardMenuRenderer.MetricEntry(" "));
        assertThrows(IllegalArgumentException.class, () ->
                new LeaderboardMenuRenderer.RankedEntry("", 1L));
    }
}
