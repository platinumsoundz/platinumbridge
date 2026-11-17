package com.platinum.core.item;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class EquipmentMasteryCombatRulesTest {
    @Test
    void vanillaBossesReceiveBossRankMasteryExperienceEvenWithoutCustomRankData() {
        assertEquals("boss", EquipmentMasteryCombatRules.rankForTarget(null, true));
        assertEquals("boss", EquipmentMasteryCombatRules.rankForTarget("elite", true));
        assertEquals("elite", EquipmentMasteryCombatRules.rankForTarget(" ELITE ", false));
        assertEquals("common", EquipmentMasteryCombatRules.rankForTarget(null, false));
    }

    @Test
    void acceptsHostileMobsAndExplicitBossTargetsButNotOrdinaryPassiveEntities() {
        assertTrue(EquipmentMasteryCombatRules.isEligibleTarget(true, false, null));
        assertTrue(EquipmentMasteryCombatRules.isEligibleTarget(false, true, null));
        assertTrue(EquipmentMasteryCombatRules.isEligibleTarget(false, false, " BOSS "));
        assertFalse(EquipmentMasteryCombatRules.isEligibleTarget(false, false, "elite"));
        assertFalse(EquipmentMasteryCombatRules.isEligibleTarget(false, false, null));
    }

    @Test
    void rewardsMoreMasteryForStrongerAndHigherLevelHostiles() {
        assertEquals(2L, EquipmentMasteryCombatRules.experienceForTarget("common", 1));
        assertEquals(4L, EquipmentMasteryCombatRules.experienceForTarget("veteran", 1));
        assertEquals(11L, EquipmentMasteryCombatRules.experienceForTarget("elite", 30));
        assertEquals(20L, EquipmentMasteryCombatRules.experienceForTarget("boss", 100));
        assertEquals(2L, EquipmentMasteryCombatRules.experienceForTarget("unknown", 1));
    }

    @Test
    void aggregatesArmourReductionWithinConfiguredFiniteCap() {
        assertEquals(0.08D, EquipmentMasteryCombatRules.totalArmourReduction(0.12D, 0.08D), 0.000001D);
        assertEquals(0.06D, EquipmentMasteryCombatRules.totalArmourReduction(0.06D, 0.08D), 0.000001D);
    }

    @Test
    void boundsConfiguredMasteryEffectsAndRejectsNonFiniteValues() {
        assertEquals(0.08D, EquipmentMasteryCombatRules.boundedNonNegative(0.12D, 0.08D), 0.000001D);
        assertEquals(0.06D, EquipmentMasteryCombatRules.boundedNonNegative(0.06D, 0.08D), 0.000001D);
        assertEquals(0.0D, EquipmentMasteryCombatRules.boundedNonNegative(Double.NaN, 0.08D));
        assertEquals(0.0D, EquipmentMasteryCombatRules.boundedNonNegative(0.06D, Double.POSITIVE_INFINITY));
        assertEquals(0.0D, EquipmentMasteryCombatRules.boundedNonNegative(-0.1D, 0.08D));
        assertEquals(0.0D, EquipmentMasteryCombatRules.boundedNonNegative(0.06D, -0.1D));
    }

    @Test
    void invalidArmourReductionInputsFailClosed() {
        assertEquals(0.0D, EquipmentMasteryCombatRules.totalArmourReduction(Double.NaN, 0.08D));
        assertEquals(0.0D, EquipmentMasteryCombatRules.totalArmourReduction(0.06D, Double.POSITIVE_INFINITY));
        assertEquals(0.0D, EquipmentMasteryCombatRules.totalArmourReduction(-0.1D, 0.08D));
        assertEquals(0.0D, EquipmentMasteryCombatRules.totalArmourReduction(0.06D, -0.1D));
    }

    @Test
    void eachItemCanClaimOncePerTargetEvenAfterPlayerTransfer() {
        String item = UUID.randomUUID().toString();
        var first = EquipmentMasteryCombatRules.claim("", item, 24);
        assertTrue(first.accepted());
        assertFalse(EquipmentMasteryCombatRules.claim(first.encodedClaims(), item, 24).accepted());
        assertTrue(EquipmentMasteryCombatRules.claim(first.encodedClaims(),
                UUID.randomUUID().toString(), 24).accepted());
    }

    @Test
    void capsClaimsAndRejectsMalformedItemIdentityValues() {
        String firstItem = UUID.randomUUID().toString();
        var first = EquipmentMasteryCombatRules.claim("", firstItem, 1);
        assertTrue(first.accepted());
        assertFalse(EquipmentMasteryCombatRules.claim(first.encodedClaims(),
                UUID.randomUUID().toString(), 1).accepted());
        assertFalse(EquipmentMasteryCombatRules.claim("", "not-a-uuid", 8).accepted());
    }

    @Test
    void itemClaimIdentityIsCaseInsensitive() {
        String item = UUID.randomUUID().toString();
        var first = EquipmentMasteryCombatRules.claim("", item, 8);
        assertTrue(first.accepted());
        assertFalse(EquipmentMasteryCombatRules.claim(first.encodedClaims(),
                item.toUpperCase(java.util.Locale.ROOT), 8).accepted());
    }

    @Test
    void migratesLegacyPlayerItemClaimsWithoutResettingTransferredItems() {
        String player = UUID.randomUUID().toString();
        String claimedItem = UUID.randomUUID().toString();
        String newItem = UUID.randomUUID().toString();
        String legacy = player + ":" + claimedItem;
        assertFalse(EquipmentMasteryCombatRules.claim(legacy, claimedItem, 4).accepted());
        var result = EquipmentMasteryCombatRules.claim(legacy, newItem, 4);
        assertTrue(result.accepted());
        assertEquals(claimedItem + ";" + newItem, result.encodedClaims());
    }

    @Test
    void ignoresMalformedStoredEntriesAndBoundsTheParsedSet() {
        String item = UUID.randomUUID().toString();
        var result = EquipmentMasteryCombatRules.claim("broken;also:broken", item, 4);
        assertTrue(result.accepted());
        assertEquals(item, result.encodedClaims());
    }
}
