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
