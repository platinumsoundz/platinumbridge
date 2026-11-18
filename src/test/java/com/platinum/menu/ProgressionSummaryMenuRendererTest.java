package com.platinum.menu;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ProgressionSummaryMenuRendererTest {

    @Test
    void summaryUsesStableInventorySlot() {
        assertEquals(13, ProgressionSummaryMenuRenderer.summarySlot());
    }

    @Test
    void progressionSnapshotPreservesLevelAndXpDisplayData() {
        var snapshot = new ProgressionSummaryMenuRenderer.Snapshot(
                25, 125_000L, "[########--]", 2_500L, 500L, false, true);

        assertEquals(25, snapshot.level());
        assertEquals(125_000L, snapshot.totalExperience());
        assertEquals("[########--]", snapshot.progressBar());
        assertEquals(2_500L, snapshot.experienceIntoLevel());
        assertEquals(500L, snapshot.experienceRemaining());
        assertEquals(true, snapshot.returnToProfile());
    }

    @Test
    void progressionSnapshotRejectsInvalidValues() {
        assertThrows(IllegalArgumentException.class, () ->
                new ProgressionSummaryMenuRenderer.Snapshot(
                        -1, 0L, "", 0L, 0L, false, false));
        assertThrows(IllegalArgumentException.class, () ->
                new ProgressionSummaryMenuRenderer.Snapshot(
                        1, -1L, "", 0L, 0L, false, false));
        assertThrows(NullPointerException.class, () ->
                new ProgressionSummaryMenuRenderer.Snapshot(
                        1, 1L, null, 0L, 0L, false, false));
    }
}
