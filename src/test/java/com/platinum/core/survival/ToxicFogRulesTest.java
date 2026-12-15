package com.platinum.core.survival;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ToxicFogRulesTest {
    @Test
    void solidRoofGreatlyReducesFogInfectionPressure() {
        assertEquals(0.002D, SurvivalModule.toxicFogInfectionPerPulse(5, true), 0.000001D);
        assertEquals(0.025D, SurvivalModule.toxicFogInfectionPerPulse(1, false), 0.000001D);
        assertEquals(0.125D, SurvivalModule.toxicFogInfectionPerPulse(5, false), 0.000001D);
    }

    @Test
    void rejectsIntensityOutsideEventDirectorBounds() {
        assertThrows(IllegalArgumentException.class,
                () -> SurvivalModule.toxicFogInfectionPerPulse(0, false));
        assertThrows(IllegalArgumentException.class,
                () -> SurvivalModule.toxicFogInfectionPerPulse(6, true));
    }
}
