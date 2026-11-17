package com.platinum.core.profile;

import org.bukkit.entity.EntityType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DefenceRewardRulesTest {
    @Test
    void acceptsPlayersAndOrdinaryHostileMobs() {
        assertTrue(DefenceRewardRules.isEligibleAttacker(true, false, EntityType.PLAYER, null));
        assertTrue(DefenceRewardRules.isEligibleAttacker(false, true, EntityType.ZOMBIE, null));
    }

    @Test
    void acceptsVanillaBossesWithoutCustomRankMetadata() {
        assertTrue(DefenceRewardRules.isEligibleAttacker(false, false, EntityType.ENDER_DRAGON, null));
        assertTrue(DefenceRewardRules.isEligibleAttacker(false, false, EntityType.WITHER, null));
        assertTrue(DefenceRewardRules.isEligibleAttacker(false, false, EntityType.WARDEN, null));
        assertTrue(DefenceRewardRules.isEligibleAttacker(false, false, EntityType.ELDER_GUARDIAN, null));
    }

    @Test
    void acceptsExplicitCustomBossesButNotOtherPassiveEntities() {
        assertTrue(DefenceRewardRules.isEligibleAttacker(false, false, EntityType.IRON_GOLEM, " BOSS "));
        assertFalse(DefenceRewardRules.isEligibleAttacker(false, false, EntityType.COW, null));
        assertFalse(DefenceRewardRules.isEligibleAttacker(false, false, EntityType.IRON_GOLEM, "elite"));
        assertFalse(DefenceRewardRules.isEligibleAttacker(false, false, EntityType.ARMOR_STAND, "boss"));
    }
}
