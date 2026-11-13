package com.platinum.core.population;

import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PopulationGatheringRulesTest {
    @Test
    void onlyScheduledNaturalUnprotectedResourcesCanBeGathered() {
        assertTrue(PopulationGatheringRules.mayGather(PopulationNpcIdentity.Role.HOSTILE,
                PopulationSchedule.Action.GATHER, Material.OAK_LOG,
                true, false, false, false, true, true));
        assertFalse(PopulationGatheringRules.mayGather(PopulationNpcIdentity.Role.HOSTILE,
                PopulationSchedule.Action.ROAM, Material.OAK_LOG,
                true, false, false, false, true, true));
        assertFalse(PopulationGatheringRules.mayGather(PopulationNpcIdentity.Role.FRIENDLY,
                PopulationSchedule.Action.GATHER, Material.OAK_LOG,
                false, false, false, false, true, true));
        assertFalse(PopulationGatheringRules.mayGather(PopulationNpcIdentity.Role.NEUTRAL,
                PopulationSchedule.Action.GATHER, Material.DIAMOND_ORE,
                true, true, false, false, true, true));
    }

    @Test
    void rejectsContainersTileEntitiesAndRewardFarming() {
        assertFalse(PopulationGatheringRules.mayGather(PopulationNpcIdentity.Role.FRIENDLY,
                PopulationSchedule.Action.GATHER, Material.CHEST,
                true, false, false, true, true, true));
        assertFalse(PopulationGatheringRules.mayGather(PopulationNpcIdentity.Role.FRIENDLY,
                PopulationSchedule.Action.GATHER, Material.WHEAT,
                true, false, false, false, false, true));
        assertFalse(PopulationGatheringRules.mayGather(PopulationNpcIdentity.Role.FRIENDLY,
                PopulationSchedule.Action.GATHER, Material.WHEAT,
                true, false, false, false, true, false));
        assertFalse(PopulationGatheringRules.mayGrantPlayerReward());
    }

    @Test
    void resourceAllowlistExcludesArbitraryBlocks() {
        assertTrue(PopulationGatheringRules.isEligibleResource(Material.DEEPSLATE_DIAMOND_ORE));
        assertTrue(PopulationGatheringRules.isEligibleResource(Material.SWEET_BERRY_BUSH));
        assertFalse(PopulationGatheringRules.isEligibleResource(Material.CHEST));
        assertFalse(PopulationGatheringRules.isEligibleResource(Material.TNT));
        assertFalse(PopulationGatheringRules.isEligibleResource(Material.PLAYER_HEAD));
    }
}
