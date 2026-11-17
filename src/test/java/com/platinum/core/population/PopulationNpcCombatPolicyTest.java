package com.platinum.core.population;

import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PopulationNpcCombatPolicyTest {
    private static PopulationNpcIdentity npc(PopulationNpcIdentity.Role role, String faction) {
        return new PopulationNpcIdentity(UUID.randomUUID(), role, faction, "Test NPC",
                new PopulationNpcIdentity.Home("minecraft:overworld", 0, 64, 0));
    }

    @Test
    void onlyHostilesMayAttackPlayersAndOnlyOutsideProtectedAreas() {
        PopulationNpcIdentity hostile = npc(PopulationNpcIdentity.Role.HOSTILE, "raiders");
        PopulationNpcIdentity friendly = npc(PopulationNpcIdentity.Role.FRIENDLY, "town");
        assertEquals(PopulationNpcCombatPolicy.Decision.ALLOW,
                PopulationNpcCombatPolicy.mayAttackPlayer(hostile, false, false));
        assertEquals(PopulationNpcCombatPolicy.Decision.ROLE_BLOCKED,
                PopulationNpcCombatPolicy.mayAttackPlayer(friendly, false, false));
        assertEquals(PopulationNpcCombatPolicy.Decision.SAFE_ZONE_BLOCKED,
                PopulationNpcCombatPolicy.mayAttackPlayer(hostile, true, false));
        assertEquals(PopulationNpcCombatPolicy.Decision.PROTECTED_TARGET_BLOCKED,
                PopulationNpcCombatPolicy.mayAttackPlayer(hostile, false, true));
    }

    @Test
    void npcAttacksRequireExplicitFactionHostility() {
        PopulationNpcIdentity raider = npc(PopulationNpcIdentity.Role.HOSTILE, "raiders");
        PopulationNpcIdentity villager = npc(PopulationNpcIdentity.Role.NEUTRAL, "town");
        PopulationFactionRelations neutral = PopulationFactionRelations.neutralByDefault();
        PopulationFactionRelations hostile = new PopulationFactionRelations(Set.of(),
                Set.of(PopulationFactionRelations.Pair.of("raiders", "town")));

        assertEquals(PopulationNpcCombatPolicy.Decision.RELATION_BLOCKED,
                PopulationNpcCombatPolicy.mayAttackNpc(raider, villager, neutral, false, false));
        assertEquals(PopulationNpcCombatPolicy.Decision.ALLOW,
                PopulationNpcCombatPolicy.mayAttackNpc(raider, villager, hostile, false, false));
    }

    @Test
    void friendlyAssistAllowedButPlayerRewardsAndInventoryDropsRemainDisabled() {
        PopulationNpcIdentity friendly = npc(PopulationNpcIdentity.Role.FRIENDLY, "town");
        assertEquals(PopulationNpcCombatPolicy.Decision.ALLOW,
                PopulationNpcCombatPolicy.mayAssistPlayer(friendly, false, false));
        assertFalse(PopulationNpcCombatPolicy.mayGrantPlayerKillReward());
        assertFalse(PopulationNpcCombatPolicy.mayDropCarriedInventory(PopulationNpcIdentity.Role.HOSTILE));
    }

    @Test
    void vanillaMobsCanTargetPopulationOutsideSafeZones() {
        assertEquals(PopulationNpcCombatPolicy.Decision.ALLOW,
                PopulationNpcCombatPolicy.mayBeAttackedByMob(false, false));
        assertEquals(PopulationNpcCombatPolicy.Decision.SAFE_ZONE_BLOCKED,
                PopulationNpcCombatPolicy.mayBeAttackedByMob(true, false));
    }
}
