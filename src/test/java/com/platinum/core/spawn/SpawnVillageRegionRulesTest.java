package com.platinum.core.spawn;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SpawnVillageRegionRulesTest {
    @Test
    void countsInclusiveCuboidDimensions() {
        assertEquals(27,SpawnVillageRegionRules.volume(-1,4,10,1,6,12));
    }
    @Test
    void rejectsInvertedBounds() {
        assertEquals(-1,SpawnVillageRegionRules.volume(5,0,0,4,2,2));
        assertFalse(SpawnVillageRegionRules.withinLimit(0,0,0,5,5,5,100));
    }
    @Test
    void acceptsExactlyTheConfiguredLimitAndRejectsOneAbove() {
        assertTrue(SpawnVillageRegionRules.withinLimit(0,0,0,3,3,3,64));
        assertFalse(SpawnVillageRegionRules.withinLimit(0,0,0,4,3,3,64));
    }
    @Test
    void rejectsRegionsOutsideWorldHeightAndAcceptsValidInclusiveBounds() {
        assertTrue(SpawnVillageRegionRules.withinWorldHeight(-64,319,-64,320));
        assertFalse(SpawnVillageRegionRules.withinWorldHeight(-65,100,-64,320));
        assertFalse(SpawnVillageRegionRules.withinWorldHeight(0,320,-64,320));
        assertFalse(SpawnVillageRegionRules.withinWorldHeight(10,9,-64,320));
    }
    @Test
    void usesLongArithmeticForLargeRegions() {
        assertTrue(SpawnVillageRegionRules.volume(-30_000_000,0,-30_000_000,
                30_000_000,0,30_000_000)>Integer.MAX_VALUE);
    }
}
