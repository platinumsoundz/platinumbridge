package com.platinum.core.profile;

import org.bukkit.Material;
import org.bukkit.block.data.Ageable;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;

import static org.junit.jupiter.api.Assertions.*;

class CharacterBuildResourceEligibilityRulesTest {
    @Test
    void naturalOreAndAncientDebrisAreEligibleWithoutAgeableBlockData() {
        assertTrue(CharacterBuildResourceEligibilityRules.isEligible(Material.COAL_ORE, null));
        assertTrue(CharacterBuildResourceEligibilityRules.isEligible(Material.ANCIENT_DEBRIS, null));
        assertFalse(CharacterBuildResourceEligibilityRules.isEligible(Material.STONE, null));
    }

    @Test
    void logsWoodStemsHyphaeLeavesAndBambooRemainEligible() {
        assertTrue(CharacterBuildResourceEligibilityRules.isEligible(Material.OAK_LOG, null));
        assertTrue(CharacterBuildResourceEligibilityRules.isEligible(Material.CRIMSON_STEM, null));
        assertTrue(CharacterBuildResourceEligibilityRules.isEligible(Material.WARPED_HYPHAE, null));
        assertTrue(CharacterBuildResourceEligibilityRules.isEligible(Material.OAK_LEAVES, null));
        assertTrue(CharacterBuildResourceEligibilityRules.isEligible(Material.BAMBOO, null));
        assertTrue(CharacterBuildResourceEligibilityRules.isEligible(Material.BAMBOO_BLOCK, null));
    }

    @Test
    void supportedCropsRequireMatureAgeableBlockData() {
        Ageable mature = ageable(7, 7);
        Ageable immature = ageable(6, 7);
        for (Material crop : new Material[] {
                Material.WHEAT, Material.CARROTS, Material.POTATOES,
                Material.BEETROOTS, Material.NETHER_WART, Material.COCOA,
                Material.SWEET_BERRY_BUSH
        }) {
            assertTrue(CharacterBuildResourceEligibilityRules.isEligible(crop, mature), crop.name());
            assertFalse(CharacterBuildResourceEligibilityRules.isEligible(crop, immature), crop.name());
        }
    }

    @Test
    void ageableButUnsupportedPlantsAndNullMaterialsAreRejected() {
        assertFalse(CharacterBuildResourceEligibilityRules.isEligible(Material.SUGAR_CANE, ageable(3, 3)));
        assertFalse(CharacterBuildResourceEligibilityRules.isEligible(null, null));
    }

    @Test
    void oreClassifierRejectsNullAndNonOreMaterials() {
        assertTrue(CharacterBuildResourceEligibilityRules.isOre(Material.DIAMOND_ORE));
        assertFalse(CharacterBuildResourceEligibilityRules.isOre(Material.DIAMOND));
        assertFalse(CharacterBuildResourceEligibilityRules.isOre(null));
    }

    private static Ageable ageable(int age, int maximumAge) {
        return (Ageable) Proxy.newProxyInstance(
                Ageable.class.getClassLoader(),
                new Class<?>[] { Ageable.class },
                (proxy, method, arguments) -> switch (method.getName()) {
                    case "getAge" -> age;
                    case "getMaximumAge" -> maximumAge;
                    case "toString" -> "Ageable[" + age + "/" + maximumAge + "]";
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == arguments[0];
                    default -> null;
                });
    }
}
