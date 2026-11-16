package com.platinum.core.item;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import com.platinum.test.MockBukkitExtension;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockBukkitExtension.class)
class EquipmentMasteryServiceTest {
    @Test
    void recognisesEquipmentCategories() {
        assertEquals(EquipmentMasteryService.Category.PICKAXE,
                EquipmentMasteryService.category(new ItemStack(Material.DIAMOND_PICKAXE)));
        assertEquals(EquipmentMasteryService.Category.AXE,
                EquipmentMasteryService.category(new ItemStack(Material.NETHERITE_AXE)));
        assertEquals(EquipmentMasteryService.Category.SWORD,
                EquipmentMasteryService.category(new ItemStack(Material.IRON_SWORD)));
        assertEquals(EquipmentMasteryService.Category.SHOVEL,
                EquipmentMasteryService.category(new ItemStack(Material.DIAMOND_SHOVEL)));
        assertEquals(EquipmentMasteryService.Category.HOE,
                EquipmentMasteryService.category(new ItemStack(Material.NETHERITE_HOE)));
        assertEquals(EquipmentMasteryService.Category.BOW,
                EquipmentMasteryService.category(new ItemStack(Material.BOW)));
        assertEquals(EquipmentMasteryService.Category.CROSSBOW,
                EquipmentMasteryService.category(new ItemStack(Material.CROSSBOW)));
        assertEquals(EquipmentMasteryService.Category.ARMOUR,
                EquipmentMasteryService.category(new ItemStack(Material.DIAMOND_CHESTPLATE)));
        assertNull(EquipmentMasteryService.category(new ItemStack(Material.STICK)));
    }

    @Test
    void experienceThresholdsIncreaseGraduallyAndRemainBounded() {
        assertEquals(1, EquipmentMasteryService.levelForExperience(0, 100, 50, 20));
        assertEquals(1, EquipmentMasteryService.levelForExperience(99, 100, 50, 20));
        assertEquals(2, EquipmentMasteryService.levelForExperience(100, 100, 50, 20));
        assertEquals(2, EquipmentMasteryService.levelForExperience(249, 100, 50, 20));
        assertEquals(3, EquipmentMasteryService.levelForExperience(250, 100, 50, 20));
        assertEquals(20, EquipmentMasteryService.levelForExperience(Long.MAX_VALUE, 100, 50, 20));
    }

    @Test
    void masteryStatBonusesRespectCapsAndIgnoreInvalidValues() {
        assertEquals(0.0D, EquipmentMasteryService.boundedBonus(-2, 0.01D, 0.20D));
        assertEquals(0.05D, EquipmentMasteryService.boundedBonus(5, 0.01D, 0.20D), 0.000001D);
        assertEquals(0.20D, EquipmentMasteryService.boundedBonus(50, 0.01D, 0.20D), 0.000001D);
        assertEquals(0.0D, EquipmentMasteryService.boundedBonus(10, Double.NaN, 0.20D));
        assertEquals(0.0D, EquipmentMasteryService.boundedBonus(10, 0.01D, Double.POSITIVE_INFINITY));
    }

    @Test
    void calculatesCumulativeExperienceRequiredForEachLevel() {
        assertEquals(0, EquipmentMasteryService.totalXpForLevel(1, 100, 50, 20));
        assertEquals(100, EquipmentMasteryService.totalXpForLevel(2, 100, 50, 20));
        assertEquals(250, EquipmentMasteryService.totalXpForLevel(3, 100, 50, 20));
        assertEquals(450, EquipmentMasteryService.totalXpForLevel(4, 100, 50, 20));
    }
}
