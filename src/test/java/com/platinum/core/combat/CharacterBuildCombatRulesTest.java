package com.platinum.core.combat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CharacterBuildCombatRulesTest {
    @Test void customBossRankIsRecognisedIndependentOfMobModuleLifecycle() {
        assertTrue(CharacterBuildCombatRules.isBossRank("boss"));
        assertTrue(CharacterBuildCombatRules.isBossRank(" BOSS "));
        assertFalse(CharacterBuildCombatRules.isBossRank("elite"));
        assertFalse(CharacterBuildCombatRules.isBossRank(null));
    }

    @Test void outgoingBonusIsBoundedToFifteenPercent() {
        assertEquals(11.5D, CharacterBuildCombatRules.outgoingDamage(10.0D, 9.0D), 0.000001D);
        assertEquals(10.0D, CharacterBuildCombatRules.outgoingDamage(10.0D, 0.5D), 0.000001D);
    }

    @Test void mobDefenceIsBoundedToTenPercent() {
        assertEquals(9.0D, CharacterBuildCombatRules.incomingMobDamage(10.0D, 0.9D), 0.000001D);
        assertEquals(10.0D, CharacterBuildCombatRules.incomingMobDamage(10.0D, -1.0D), 0.000001D);
    }

    @Test void invalidStatValuesFallBackToNeutralDamage() {
        assertEquals(10.0D, CharacterBuildCombatRules.outgoingDamage(10.0D, Double.NaN), 0.000001D);
        assertEquals(10.0D, CharacterBuildCombatRules.incomingMobDamage(10.0D, Double.POSITIVE_INFINITY), 0.000001D);
    }

    @Test void damageStillUsesCentralMaximum() {
        assertEquals(CombatDamageRules.MAXIMUM_DAMAGE,
                CharacterBuildCombatRules.outgoingDamage(CombatDamageRules.MAXIMUM_DAMAGE, 1.15D));
    }
}
