package com.platinum.core.population;

import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PopulationGatheringCoordinatorTest {
    @Test
    void candidateCapIsStrictlyBounded() {
        assertThrows(NullPointerException.class,
                () -> new PopulationGatheringCoordinator(null, null, null, null, 1));
        assertThrows(NullPointerException.class,
                () -> new PopulationGatheringCoordinator(null, null, null, null, 8));
        assertThrows(IllegalArgumentException.class,
                () -> new PopulationGatheringCoordinator(null, null, null, null, 0));
        assertThrows(IllegalArgumentException.class,
                () -> new PopulationGatheringCoordinator(null, null, null, null, 9));
    }

    @Test
    void gatheringCandidateTypesRemainAllowlisted() {
        assertTrue(PopulationGatheringRules.isEligibleResource(Material.OAK_LOG));
        assertTrue(PopulationGatheringRules.isEligibleResource(Material.IRON_ORE));
        assertFalse(PopulationGatheringRules.isEligibleResource(Material.CHEST));
        assertFalse(PopulationGatheringRules.isEligibleResource(Material.TNT));
    }
}
