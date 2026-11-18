package com.platinum.core.profile;

import org.bukkit.Material;
import org.bukkit.block.data.Ageable;
import org.bukkit.block.data.BlockData;

/** Shared eligibility rules for Character gathering bonuses. */
final class CharacterBuildResourceEligibilityRules {
    private CharacterBuildResourceEligibilityRules() { }

    static boolean isEligible(Material material, BlockData data) {
        if (material == null) return false;
        String name = material.name();
        if (isOre(material)) return true;
        if (name.endsWith("_LOG") || name.endsWith("_WOOD") || name.endsWith("_STEM")
                || name.endsWith("_HYPHAE") || name.endsWith("_LEAVES")
                || name.equals("BAMBOO") || name.equals("BAMBOO_BLOCK")) return true;
        return data instanceof Ageable ageable && ageable.getAge() >= ageable.getMaximumAge()
                && (name.contains("WHEAT") || name.contains("CARROT") || name.contains("POTATO")
                || name.contains("BEETROOT") || name.contains("NETHER_WART")
                || name.contains("COCOA") || name.contains("SWEET_BERRY"));
    }

    static boolean isOre(Material material) {
        return material != null
                && (material.name().endsWith("_ORE") || material == Material.ANCIENT_DEBRIS);
    }
}
