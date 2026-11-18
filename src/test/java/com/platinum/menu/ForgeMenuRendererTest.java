package com.platinum.menu;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ForgeMenuRendererTest {
    private ForgeMenuRenderer.UpgradeEntry upgrade() {
        return new ForgeMenuRenderer.UpgradeEntry("Tempered Blade", "WEAPON", "RARE",
                "swords", 3, "250", List.of("2x DIAMOND"), true);
    }

    @Test
    void catalogueSnapshotsCopyEntriesAndSlots() {
        int[] slots = {10, 12};
        var upgrades = new ArrayList<>(List.of(upgrade()));
        var snapshot = new ForgeMenuRenderer.CatalogueSnapshot(upgrades, slots, 13, 49);
        slots[0] = 1;
        upgrades.clear();
        assertArrayEquals(new int[]{10, 12}, snapshot.slots());
        assertEquals(1, snapshot.upgrades().size());
        assertThrows(UnsupportedOperationException.class,
                () -> snapshot.upgrades().get(0).ingredients().add("1x GOLD_INGOT"));
    }

    @Test
    void validatesCatalogueCapacityAndConfirmation() {
        assertThrows(IllegalArgumentException.class,
                () -> new ForgeMenuRenderer.CatalogueSnapshot(List.of(upgrade()), new int[0], 13, 49));
        assertThrows(IllegalArgumentException.class,
                () -> new ForgeMenuRenderer.ConfirmationSnapshot(" ", "path", "I", "II",
                        "10", 0, List.of(), "", 0, 13, 11, 15));
    }
}
