package com.platinum.core.mob;

import org.bukkit.Material;
import org.bukkit.entity.EntityType;

import java.util.Set;

/** Deterministic, rank-gated equipment templates for supported humanoid hostiles. */
public final class MobEquipmentRules {
    public record Loadout(Material armour, Material weapon, boolean shield,
                          int enchantmentLevel, float dropChance) { }

    private static final Set<EntityType> SUPPORTED = Set.of(
            EntityType.ZOMBIE, EntityType.HUSK, EntityType.DROWNED,
            EntityType.ZOMBIE_VILLAGER, EntityType.ZOMBIFIED_PIGLIN,
            EntityType.PIGLIN, EntityType.PIGLIN_BRUTE, EntityType.VINDICATOR,
            EntityType.PILLAGER, EntityType.SKELETON, EntityType.STRAY,
            EntityType.BOGGED, EntityType.WITHER_SKELETON
    );

    private MobEquipmentRules() { }

    public static Loadout loadout(EntityType type, String rank, long uuidMost, long uuidLeast) {
        if (type == null || !SUPPORTED.contains(type) || rank == null) return null;
        String tier = rank.trim().toLowerCase(java.util.Locale.ROOT);
        if (tier.equals("common") || tier.equals("hardened")) return null;
        Material armour = switch (tier) {
            case "veteran" -> Material.CHAINMAIL_CHESTPLATE;
            case "elite" -> Material.IRON_CHESTPLATE;
            case "champion" -> Material.DIAMOND_CHESTPLATE;
            case "boss" -> Material.NETHERITE_CHESTPLATE;
            default -> null;
        };
        if (armour == null) return null;
        int enchantmentLevel = switch (tier) {
            case "veteran" -> 0;
            case "elite" -> 1;
            case "champion" -> 2;
            case "boss" -> 3;
            default -> 0;
        };
        float dropChance = switch (tier) {
            case "veteran" -> 0.02F;
            case "elite" -> 0.04F;
            case "champion" -> 0.07F;
            case "boss" -> 0.10F;
            default -> 0.0F;
        };
        boolean variant = ((uuidMost ^ Long.rotateLeft(uuidLeast, 11)) & 1L) != 0L;
        MobArchetypeRules.Archetype archetype = MobArchetypeRules.archetype(type);
        Material weapon = switch (archetype) {
            case RANGED -> type == EntityType.PILLAGER || variant ? Material.CROSSBOW : Material.BOW;
            case BRUISER -> variant ? meleeMaterial(tier, true) : meleeMaterial(tier, false);
            case SKIRMISHER -> meleeMaterial(tier, false);
            default -> null;
        };
        if (weapon == null) return null;
        boolean shield = archetype == MobArchetypeRules.Archetype.BRUISER
                || archetype == MobArchetypeRules.Archetype.SKIRMISHER;
        return new Loadout(armour, weapon, shield, enchantmentLevel, dropChance);
    }

    /** Uses the shared gameplay reward policy for equipment-drop eligibility. */
    public static boolean suppressesDropsForSpawnReason(String spawnReason) {
        return com.platinum.core.world.MobSpawnRewardPolicy.suppressGameplayRewards(spawnReason);
    }

    /** Preserves vanilla drop chances unless the shared spawn policy excludes rewards. */
    public static float existingEquipmentDropChance(float currentChance, boolean suppressRewards) {
        return suppressRewards ? 0.0F : currentChance;
    }

    /**
     * Prevents player-controlled spawn sources from becoming repeatable equipment-drop farms.
     * Invalid configuration values fail closed rather than increasing loot.
     */
    public static float dropChance(float baseChance, double multiplier, boolean suppressRewards) {
        if (suppressRewards || !Float.isFinite(baseChance) || !Double.isFinite(multiplier)) return 0.0F;
        double boundedBase = Math.max(0.0D, Math.min(1.0D, baseChance));
        double boundedMultiplier = Math.max(0.0D, Math.min(1.0D, multiplier));
        // Bukkit rolls each equipment slot independently; distribute the rank's
        // per-mob loot budget across the maximum six generated equipment slots.
        return (float) (boundedBase * boundedMultiplier / 6.0D);
    }

    private static Material meleeMaterial(String tier, boolean axe) {
        return switch (tier) {
            case "veteran" -> axe ? Material.IRON_AXE : Material.IRON_SWORD;
            case "elite", "champion" -> axe ? Material.DIAMOND_AXE : Material.DIAMOND_SWORD;
            case "boss" -> axe ? Material.NETHERITE_AXE : Material.NETHERITE_SWORD;
            default -> null;
        };
    }
}
