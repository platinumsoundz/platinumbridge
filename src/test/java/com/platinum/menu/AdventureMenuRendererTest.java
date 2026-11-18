package com.platinum.menu;

import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AdventureMenuRendererTest {

    @Test
    void adventureDisplaySlotsRemainStableAndDefensivelyCopied() {
        int[] hub = AdventureMenuRenderer.hubSlots();
        int[] journal = AdventureMenuRenderer.journalSlots();
        int[] summary = AdventureMenuRenderer.summarySlots();

        assertArrayEquals(new int[]{10, 12, 14, 16, 20, 22, 24}, hub);
        assertEquals(36, journal.length);
        assertEquals(9, journal[0]);
        assertEquals(44, journal[35]);
        assertArrayEquals(new int[]{20, 21, 22, 23, 24}, summary);

        hub[0] = 0;
        journal[0] = 0;
        summary[0] = 0;
        assertEquals(10, AdventureMenuRenderer.hubSlots()[0]);
        assertEquals(9, AdventureMenuRenderer.journalSlots()[0]);
        assertEquals(20, AdventureMenuRenderer.summarySlots()[0]);
    }

    @Test
    void hubSnapshotCopiesFeatureCardsAndEnforcesStableSlots() {
        List<AdventureMenuRenderer.FeatureCard> features = new ArrayList<>();
        int[] slots = AdventureMenuRenderer.hubSlots();
        for (int slot : slots) {
            features.add(new AdventureMenuRenderer.FeatureCard(
                    slot, true, Material.BOOK, "Feature " + slot, List.of("Description")));
        }
        var snapshot = new AdventureMenuRenderer.HubSnapshot(features);
        features.clear();

        assertEquals(7, snapshot.features().size());
        assertEquals(10, snapshot.features().getFirst().slot());
        assertThrows(UnsupportedOperationException.class, () -> snapshot.features().clear());
        assertThrows(IllegalArgumentException.class, () ->
                new AdventureMenuRenderer.HubSnapshot(List.of()));
    }

    @Test
    void journalSnapshotCopiesEntriesAndEnforcesCapacity() {
        var entries = new ArrayList<>(List.of("Zombie", "Skeleton"));
        var snapshot = new AdventureMenuRenderer.JournalSnapshot(
                Material.WRITABLE_BOOK, "Creature Discoveries", 2,
                "Saved to profile.", Material.BOOK, "No discoveries",
                "Defeat creatures.", Material.ZOMBIE_HEAD, "Recorded creature activity", entries);
        entries.clear();

        assertEquals(2, snapshot.discoveryCount());
        assertEquals(2, snapshot.entries().size());
        assertThrows(UnsupportedOperationException.class, () -> snapshot.entries().clear());
        assertThrows(IllegalArgumentException.class, () ->
                new AdventureMenuRenderer.JournalSnapshot(
                        Material.BOOK, "Journal", 0, "Saved", Material.BOOK, "Empty", "None",
                        Material.BOOK, "Entry", java.util.Collections.nCopies(37, "Entry")));
    }

    @Test
    void summarySnapshotEnforcesFiveEntryCapacity() {
        assertEquals(2, new AdventureMenuRenderer.SummarySnapshot(
                Material.RAIL, "Race Record", "Saved statistics.", Material.GOLD_INGOT,
                List.of("Best time", "Courses completed")).entries().size());
        assertThrows(IllegalArgumentException.class, () ->
                new AdventureMenuRenderer.SummarySnapshot(
                        Material.CLOCK, "Activity", "Current challenge.", Material.COMPASS,
                        java.util.Collections.nCopies(6, "Entry")));
    }
}
