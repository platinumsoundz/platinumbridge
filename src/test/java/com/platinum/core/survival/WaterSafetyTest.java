package com.platinum.core.survival;

import org.bukkit.block.Biome;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.extension.ExtendWith(org.mockbukkit.mockbukkit.MockBukkitExtension.class)
class WaterSafetyTest {
    @Test
    void classifiesHighRiskBiomesConservatively() {
        assertTrue(WaterSafety.isPotentiallyContaminated(Biome.SWAMP));
        assertTrue(WaterSafety.isPotentiallyContaminated(Biome.MANGROVE_SWAMP));
        assertTrue(WaterSafety.isPotentiallyContaminated(Biome.JUNGLE));
        assertFalse(WaterSafety.isPotentiallyContaminated(Biome.PLAINS));
    }

    @Test
    void assessmentReportsBiomeAndRisk() {
        assertTrue(WaterSafety.assess(Biome.FOREST).safe());
        assertFalse(WaterSafety.assess(Biome.SWAMP).safe());
        assertFalse(WaterSafety.assess(null).sourceFound());
    }
}
