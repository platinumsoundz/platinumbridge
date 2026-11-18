package com.platinum.menu;

import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MovementHudMenuRendererTest {

    @Test
    void movementAndHudSlotsRemainStableAndDefensivelyCopied() {
        int[] movementSlots = MovementHudMenuRenderer.movementSlots();
        int[] hudSlots = MovementHudMenuRenderer.hudSlots();

        assertArrayEquals(new int[]{10, 12, 14, 16, 22}, movementSlots);
        assertArrayEquals(new int[]{11, 13, 15, 17}, hudSlots);

        movementSlots[0] = 0;
        hudSlots[0] = 0;

        assertArrayEquals(new int[]{10, 12, 14, 16, 22}, MovementHudMenuRenderer.movementSlots());
        assertArrayEquals(new int[]{11, 13, 15, 17}, MovementHudMenuRenderer.hudSlots());
    }

    @Test
    void movementSnapshotKeepsFiveStableAbilityEntriesAndCopiesItsList() {
        List<MovementHudMenuRenderer.MovementAbilityEntry> entries = movementEntries();

        var snapshot = new MovementHudMenuRenderer.MovementSnapshot(12, 8, entries);
        entries.clear();

        assertEquals(12, snapshot.platinumLevel());
        assertEquals(8, snapshot.agilityLevel());
        assertEquals(5, snapshot.abilities().size());
        assertEquals(10, snapshot.abilities().get(0).slot());
        assertEquals(22, snapshot.abilities().get(4).slot());
        assertThrows(UnsupportedOperationException.class, () -> snapshot.abilities().clear());
    }

    @Test
    void movementSnapshotRejectsMissingOrMisorderedAbilitiesAndNegativeLevels() {
        assertThrows(IllegalArgumentException.class, () ->
                new MovementHudMenuRenderer.MovementSnapshot(1, 1, List.of()));
        assertThrows(IllegalArgumentException.class, () ->
                new MovementHudMenuRenderer.MovementSnapshot(-1, 1, movementEntries()));
        assertThrows(IllegalArgumentException.class, () ->
                new MovementHudMenuRenderer.MovementSnapshot(1, 1, List.of(
                        ability(12), ability(10), ability(14), ability(16), ability(22))));
    }

    @Test
    void movementAbilityRequiresReadablePresentationData() {
        assertThrows(IllegalArgumentException.class, () ->
                new MovementHudMenuRenderer.MovementAbilityEntry(10, " ", Material.FEATHER, true, 1, 1, true));
        assertThrows(IllegalArgumentException.class, () ->
                new MovementHudMenuRenderer.MovementAbilityEntry(54, "Double Jump", Material.FEATHER, true, 1, 1, true));
        assertThrows(NullPointerException.class, () ->
                new MovementHudMenuRenderer.MovementAbilityEntry(10, "Double Jump", null, true, 1, 1, true));
    }

    @Test
    void hudSnapshotPreservesIndependentPlayerDisplayChoices() {
        var snapshot = new MovementHudMenuRenderer.HudSettingsSnapshot(true, false, true, false);

        assertTrue(snapshot.sidebarEnabled());
        assertEquals(false, snapshot.healthEnabled());
        assertTrue(snapshot.nameplatesEnabled());
        assertEquals(false, snapshot.mobTrackerEnabled());
    }

    private static List<MovementHudMenuRenderer.MovementAbilityEntry> movementEntries() {
        return new ArrayList<>(List.of(
                ability(10), ability(12), ability(14), ability(16), ability(22)));
    }

    private static MovementHudMenuRenderer.MovementAbilityEntry ability(int slot) {
        return new MovementHudMenuRenderer.MovementAbilityEntry(
                slot, "Ability " + slot, Material.FEATHER, true, 1, 1, true);
    }
}
