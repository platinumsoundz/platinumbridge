package com.platinum.core.survival;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ShelterQualityTest {
    @Test
    void scoresRoofAndEnclosureIndependently() {
        ShelterQuality.Assessment open = ShelterQuality.assess(0, 9, 0, 8, false);
        ShelterQuality.Assessment roofOnly = ShelterQuality.assess(9, 9, 0, 8, true);
        ShelterQuality.Assessment enclosed = ShelterQuality.assess(9, 9, 8, 8, true);
        assertEquals(0.0D, open.quality(), 0.000001D);
        assertEquals(70.0D, roofOnly.quality(), 0.000001D);
        assertEquals(100.0D, enclosed.quality(), 0.000001D);
        assertTrue(roofOnly.protectedFromRain());
        assertFalse(open.protectedFromRain());
    }

    @Test
    void scoresWarmthAndWaterAsSeparateShelterNeeds() {
        ShelterQuality.Assessment basic = ShelterQuality.assess(9, 9, 8, 8, true, 0, 0, false);
        ShelterQuality.Assessment prepared = ShelterQuality.assess(9, 9, 8, 8, true, 8, 1, true);
        assertEquals(80.0D, basic.quality(), 0.000001D);
        assertEquals(100.0D, prepared.quality(), 0.000001D);
        assertTrue(prepared.waterAvailable());
        assertEquals(1.0D, prepared.warmth(), 0.000001D);
    }

    @Test
    void rejectsInvalidBlockCounts() {
        assertThrows(IllegalArgumentException.class,
                () -> ShelterQuality.assess(10, 9, 0, 8, true));
        assertThrows(IllegalArgumentException.class,
                () -> ShelterQuality.assess(0, 0, 0, 8, false));
    }
}
