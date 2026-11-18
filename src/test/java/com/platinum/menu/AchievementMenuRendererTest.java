package com.platinum.menu;

import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AchievementMenuRendererTest {

    @Test
    void achievementAndTitleSlotsAreStableAndDefensivelyCopied() {
        int[] slots = AchievementMenuRenderer.entrySlots();
        assertArrayEquals(new int[]{10, 11, 12, 13, 14, 15, 16}, slots);
        slots[0] = 0;
        assertArrayEquals(new int[]{10, 11, 12, 13, 14, 15, 16},
                AchievementMenuRenderer.entrySlots());
    }

    @Test
    void achievementSnapshotCopiesEntriesAndPreservesPoints() {
        var entries = new ArrayList<>(List.of(
                new AchievementMenuRenderer.AchievementEntry(
                        "First Steps", "Complete the opening objective.", Material.BOOK, true)));
        var snapshot = new AchievementMenuRenderer.AchievementSnapshot(10, entries);
        entries.clear();

        assertEquals(10, snapshot.points());
        assertEquals(1, snapshot.achievements().size());
        assertEquals("First Steps", snapshot.achievements().getFirst().title());
        assertThrows(UnsupportedOperationException.class, () -> snapshot.achievements().clear());
    }

    @Test
    void achievementSnapshotRejectsInvalidPointsAndTooManyEntries() {
        var entry = new AchievementMenuRenderer.AchievementEntry("Milestone", "", Material.BOOK, false);
        assertThrows(IllegalArgumentException.class, () ->
                new AchievementMenuRenderer.AchievementSnapshot(-1, List.of()));
        assertThrows(IllegalArgumentException.class, () ->
                new AchievementMenuRenderer.AchievementSnapshot(0,
                        java.util.Collections.nCopies(8, entry)));
    }

    @Test
    void titleSnapshotPreservesSelectionAndCosmeticCount() {
        var snapshot = new AchievementMenuRenderer.TitleSnapshot(3, List.of(
                new AchievementMenuRenderer.TitleEntry("novice", "Novice", true, true),
                new AchievementMenuRenderer.TitleEntry("veteran", "Veteran", false, false)));

        assertEquals(3, snapshot.unlockedCosmetics());
        assertEquals(true, snapshot.titles().getFirst().selected());
        assertEquals(false, snapshot.titles().get(1).unlocked());
    }

    @Test
    void titleSnapshotRejectsInvalidSelectionAndCounts() {
        assertThrows(IllegalArgumentException.class, () ->
                new AchievementMenuRenderer.TitleSnapshot(-1, List.of()));
        assertThrows(IllegalArgumentException.class, () ->
                new AchievementMenuRenderer.TitleEntry("locked", "Locked", false, true));
        assertThrows(IllegalArgumentException.class, () ->
                new AchievementMenuRenderer.TitleSnapshot(0,
                        java.util.Collections.nCopies(8,
                                new AchievementMenuRenderer.TitleEntry("title", "Title", true, false))));
    }
}
