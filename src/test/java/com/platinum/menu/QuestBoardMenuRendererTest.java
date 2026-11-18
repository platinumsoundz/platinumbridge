package com.platinum.menu;

import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class QuestBoardMenuRendererTest {

    @Test
    void questAndChallengeSlotsRemainStableAndDoNotOverlap() {
        int[] quests = QuestBoardMenuRenderer.questSlots();
        int[] challenges = QuestBoardMenuRenderer.challengeSlots();

        assertArrayEquals(new int[]{10, 11, 12, 13, 14, 15, 16, 17, 19, 20, 21, 22, 23}, quests);
        assertArrayEquals(new int[]{24, 25, 26, 27, 28, 29, 30, 31, 32, 33, 34, 35, 36,
                37, 38, 39, 44, 45, 46, 47, 48, 50, 51, 52, 53}, challenges);
        for (int slot : quests) {
            for (int challengeSlot : challenges) {
                if (slot == challengeSlot) throw new AssertionError("quest and challenge slots overlap");
            }
        }
        quests[0] = 0;
        challenges[0] = 0;
        assertEquals(10, QuestBoardMenuRenderer.questSlots()[0]);
        assertEquals(24, QuestBoardMenuRenderer.challengeSlots()[0]);
    }

    @Test
    void activitySnapshotCopiesListsAndPreservesOverviewState() {
        var quests = new java.util.ArrayList<>(java.util.List.of(
                new QuestBoardMenuRenderer.QuestEntry(Material.BOOK, "First Quest", "Gather wood",
                        2, 5, 100, false, "IN PROGRESS", "Click to abandon")));
        var challenges = new java.util.ArrayList<>(java.util.List.of(
                new QuestBoardMenuRenderer.ChallengeEntry(Material.FISHING_ROD, "Fisher",
                        "Catch fish", 1, 3, 50, false)));
        var snapshot = new QuestBoardMenuRenderer.Snapshot(
                quests, challenges, 1, 2, 3, 4, "Miner • Level 5", true, true);

        quests.clear();
        challenges.clear();

        assertEquals(1, snapshot.quests().size());
        assertEquals(1, snapshot.challenges().size());
        assertEquals(4, snapshot.activeDungeonRuns());
        assertEquals("Miner • Level 5", snapshot.activeProfession());
        assertEquals(true, snapshot.arenaEnabled());
    }

    @Test
    void activitySnapshotRejectsInvalidCountsAndFeatureGates() {
        assertThrows(IllegalArgumentException.class, () ->
                new QuestBoardMenuRenderer.Snapshot(java.util.List.of(), java.util.List.of(),
                        -1, 0, 0, 0, "No active job selected", false, false));
        assertThrows(IllegalArgumentException.class, () ->
                new QuestBoardMenuRenderer.Snapshot(java.util.List.of(), java.util.List.of(),
                        0, 0, 0, 0, "No active job selected", false, true));
        assertThrows(IllegalArgumentException.class, () ->
                new QuestBoardMenuRenderer.QuestEntry(Material.BOOK, "Quest", "", -1, 1, 0,
                        false, "LOCKED", "Unavailable"));
    }
}
