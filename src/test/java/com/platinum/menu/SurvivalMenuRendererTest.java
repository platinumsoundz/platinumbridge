package com.platinum.menu;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SurvivalMenuRendererTest {

    @Test
    void survivalDisplaySlotsRemainStableAndDefensivelyCopied() {
        int[] slots = SurvivalMenuRenderer.displaySlots();

        assertArrayEquals(new int[]{10, 12, 14, 16, 18, 19, 21}, slots);
        slots[0] = 0;
        assertArrayEquals(new int[]{10, 12, 14, 16, 18, 19, 21},
                SurvivalMenuRenderer.displaySlots());
    }

    @Test
    void survivalSnapshotKeepsIndependentFeatureAndWorldStates() {
        var conditions = new SurvivalMenuRenderer.ConditionSnapshot(
                true, false, true, false, true, false);
        var snapshot = new SurvivalMenuRenderer.Snapshot(
                true, 76, false, 45, true, 21.5D,
                true, conditions, true, true, true, false, true);

        assertTrue(snapshot.thirstEnabled());
        assertEquals(76, snapshot.thirstPercent());
        assertEquals(false, snapshot.staminaEnabled());
        assertEquals(45, snapshot.staminaPercent());
        assertEquals(21.5D, snapshot.temperature());
        assertTrue(snapshot.conditions().bleeding());
        assertEquals(false, snapshot.conditions().fracture());
        assertTrue(snapshot.foodPoisoning());
        assertEquals(false, snapshot.bloodMoon());
        assertTrue(snapshot.acidRain());
    }

    @Test
    void survivalSnapshotRequiresConditionState() {
        assertThrows(NullPointerException.class, () ->
                new SurvivalMenuRenderer.Snapshot(
                        true, 100, true, 100, true, 20.0D,
                        true, null, true, false, true, false, false));
    }
}
