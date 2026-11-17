package com.platinum.core.mob;

import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MobEquipmentRulesTest {
    @Test
    void ordinaryAndHardenedMobsNeverReceiveRankEquipment() {
        assertNull(MobEquipmentRules.loadout(EntityType.ZOMBIE, "common", 1L, 2L));
        assertNull(MobEquipmentRules.loadout(EntityType.ZOMBIE, "hardened", 1L, 2L));
        assertNull(MobEquipmentRules.loadout(EntityType.CREEPER, "elite", 1L, 2L));
    }

    @Test
    void higherRanksReceiveBoundedTieredLoadouts() {
        var veteran = MobEquipmentRules.loadout(EntityType.ZOMBIE, "veteran", 1L, 2L);
        var elite = MobEquipmentRules.loadout(EntityType.ZOMBIE, "elite", 1L, 2L);
        var champion = MobEquipmentRules.loadout(EntityType.ZOMBIE, "champion", 1L, 2L);
        var boss = MobEquipmentRules.loadout(EntityType.ZOMBIE, "boss", 1L, 2L);
        assertEquals(Material.CHAINMAIL_CHESTPLATE, veteran.armour());
        assertEquals(Material.IRON_CHESTPLATE, elite.armour());
        assertEquals(Material.DIAMOND_CHESTPLATE, champion.armour());
        assertEquals(Material.NETHERITE_CHESTPLATE, boss.armour());
        assertTrue(veteran.dropChance() < elite.dropChance());
        assertTrue(elite.dropChance() < champion.dropChance());
        assertTrue(champion.dropChance() < boss.dropChance());
        assertTrue(boss.dropChance() <= 0.10F);
    }

    @Test
    void equipmentDropEligibilityUsesTheSharedSpawnRewardPolicy() {
        assertTrue(MobEquipmentRules.suppressesDropsForSpawnReason("SPAWNER"));
        assertTrue(MobEquipmentRules.suppressesDropsForSpawnReason("SPAWNER_EGG"));
        assertTrue(MobEquipmentRules.suppressesDropsForSpawnReason("DISPENSE_EGG"));
        assertTrue(MobEquipmentRules.suppressesDropsForSpawnReason("TRIAL_SPAWNER"));
        assertFalse(MobEquipmentRules.suppressesDropsForSpawnReason("NATURAL"));
        assertFalse(MobEquipmentRules.suppressesDropsForSpawnReason("CHUNK_GEN"));
    }

    @Test
    void existingEquipmentDropsAreSuppressedWithoutChangingNaturalMobChances() {
        assertEquals(0.0F, MobEquipmentRules.existingEquipmentDropChance(0.15F, true));
        assertEquals(0.15F, MobEquipmentRules.existingEquipmentDropChance(0.15F, false));
        assertEquals(0.0F, MobEquipmentRules.existingEquipmentDropChance(0.0F, true));
    }

    @Test
    void equipmentDropsAreSuppressedForPlayerControlledSpawnSources() {
        assertEquals(0.0F, MobEquipmentRules.dropChance(0.10F, 1.0D, true));
        assertEquals(0.0F, MobEquipmentRules.dropChance(0.10F, Double.NaN, false));
        assertEquals(0.0F, MobEquipmentRules.dropChance(0.10F, Double.POSITIVE_INFINITY, false));
    }

    @Test
    void equipmentDropChanceIsBoundedByBothLoadoutAndConfiguration() {
        assertEquals(0.10F / 12.0F, MobEquipmentRules.dropChance(0.10F, 0.5D, false), 0.000001F);
        assertEquals(0.10F / 6.0F, MobEquipmentRules.dropChance(0.10F, 5.0D, false), 0.000001F);
        assertEquals(0.0F, MobEquipmentRules.dropChance(-0.10F, 1.0D, false));
        assertEquals(0.0F, MobEquipmentRules.dropChance(0.10F, -1.0D, false));
        assertEquals(0.0F, MobEquipmentRules.dropChance(Float.NaN, 1.0D, false));
    }

    @Test
    void distributesThePerMobLootBudgetAcrossAllEquipmentSlots() {
        float perSlot = MobEquipmentRules.dropChance(0.10F, 1.0D, false);
        assertEquals(0.10F / 6.0F, perSlot, 0.000001F);
        double chanceOfAnyDrop = 1.0D - Math.pow(1.0D - perSlot, 6.0D);
        assertTrue(chanceOfAnyDrop <= 0.10D);
    }

    @Test
    void loadoutSelectionIsDeterministicAndArchetypeSpecific() {
        var first = MobEquipmentRules.loadout(EntityType.ZOMBIE, "elite", 5L, 8L);
        var repeated = MobEquipmentRules.loadout(EntityType.ZOMBIE, "elite", 5L, 8L);
        assertEquals(first, repeated);
        var ranged = MobEquipmentRules.loadout(EntityType.SKELETON, "elite", 5L, 8L);
        assertTrue(ranged.weapon() == Material.BOW || ranged.weapon() == Material.CROSSBOW);
        assertFalse(ranged.shield());
        assertTrue(first.shield());
    }
}
