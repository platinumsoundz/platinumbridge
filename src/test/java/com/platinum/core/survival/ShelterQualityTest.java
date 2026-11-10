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
    void rejectsInvalidBlockCounts() {
        assertThrows(IllegalArgumentException.class,
                () -> ShelterQuality.assess(10, 9, 0, 8, true));
        assertThrows(IllegalArgumentException.class,
                () -> ShelterQuality.assess(0, 0, 0, 8, false));
    }
}
