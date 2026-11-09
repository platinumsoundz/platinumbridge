package com.platinum.core.sleeve;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * ItemStack/PersistentDataContainer integration is exercised on a Paper test
 * server; pure ID validation remains covered by SleeveRegistryTest.
 */
class SleeveItemFactoryTest {

    @Test
    void allFivePrototypeIdsAreReservedForItemCreation() {
        assertEquals(5, SleeveIds.all().size());
        assertTrue(SleeveIds.all().stream().allMatch(SleeveIds::isCanonicalSleeve));
    }
}
