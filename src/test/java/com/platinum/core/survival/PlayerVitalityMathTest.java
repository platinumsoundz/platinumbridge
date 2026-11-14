package com.platinum.core.survival;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PlayerVitalityMathTest {

    @Test
    void capacityScalesFromStartToCapAndClampsOutsideRange() {
        assertEquals(100.0D, PlayerVitalityMath.capacityAtLevel(1, 1, 100, 100, 200), 0.0001D);
        assertEquals(100.0D + (100.0D * 49.0D / 99.0D),
                PlayerVitalityMath.capacityAtLevel(50, 1, 100, 100, 200), 0.0001D);
        assertEquals(200.0D, PlayerVitalityMath.capacityAtLevel(100, 1, 100, 100, 200), 0.0001D);
        assertEquals(100.0D, PlayerVitalityMath.capacityAtLevel(0, 1, 100, 100, 200), 0.0001D);
        assertEquals(200.0D, PlayerVitalityMath.capacityAtLevel(101, 1, 100, 100, 200), 0.0001D);
    }

    @Test
    void nativeFoodBarRepresentsVirtualHungerPercentage() {
        assertEquals(20, PlayerVitalityMath.nativeFoodLevel(100, 100));
        assertEquals(10, PlayerVitalityMath.nativeFoodLevel(100, 200));
        assertEquals(15, PlayerVitalityMath.nativeFoodLevel(150, 200));
        assertEquals(0, PlayerVitalityMath.nativeFoodLevel(0, 200));
        assertEquals(150.0D, PlayerVitalityMath.virtualHungerFromNative(15, 200), 0.0001D);
    }

    @Test
    void exhaustionUsesSaturationBeforeHungerAndRespectsDepletionRate() {
        var saturated = PlayerVitalityMath.applyExhaustion(100, 10, 0, 4, 1, 200);
        assertEquals(100, saturated.hunger(), 0.0001D);
        assertEquals(5, saturated.saturation(), 0.0001D);

        var hungry = PlayerVitalityMath.applyExhaustion(100, 0, 0, 4, 1, 200);
        assertEquals(95, hungry.hunger(), 0.0001D);

        var slower = PlayerVitalityMath.applyExhaustion(100, 0, 0, 4, 0.5D, 200);
        assertEquals(100, slower.hunger(), 0.0001D);
        assertEquals(2, slower.exhaustion(), 0.0001D);
    }

    @Test
    void foodAddsNutritionWithoutExceedingCapacity() {
        var result = PlayerVitalityMath.consumeFood(150, 5, 1, 40, 20, 200);
        assertEquals(190, result.hunger(), 0.0001D);
        assertEquals(25, result.saturation(), 0.0001D);
        assertEquals(1.0D, result.exhaustion(), 0.0001D);

        var capped = PlayerVitalityMath.consumeFood(195, 0, 0, 40, 20, 200);
        assertEquals(200, capped.hunger(), 0.0001D);
        assertEquals(20, capped.saturation(), 0.0001D);
    }

    @Test
    void rpgHealthMapsToBukkitHealthPool() {
        assertEquals(20, PlayerVitalityMath.bukkitMaximumHealth(100), 0.0001D);
        assertEquals(30, PlayerVitalityMath.bukkitMaximumHealth(150), 0.0001D);
        assertEquals(40, PlayerVitalityMath.bukkitMaximumHealth(200), 0.0001D);
    }

    @Test
    void rejectsInvalidValues() {
        assertThrows(IllegalArgumentException.class,
                () -> PlayerVitalityMath.capacityAtLevel(1, 2, 1, 100, 200));
        assertThrows(IllegalArgumentException.class,
                () -> PlayerVitalityMath.nativeFoodLevel(10, 0));
        assertThrows(IllegalArgumentException.class,
                () -> PlayerVitalityMath.bukkitMaximumHealth(250));
    }
}
