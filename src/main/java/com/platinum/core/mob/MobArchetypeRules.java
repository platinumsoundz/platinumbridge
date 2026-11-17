package com.platinum.core.mob;

import org.bukkit.entity.EntityType;

/** Stable classification and template selection for first-party hostile mobs. */
public final class MobArchetypeRules {
    public enum Archetype { BRUISER, SKIRMISHER, CLIMBER, AERIAL, AQUATIC, CRAWLER, RANGED, BOSS, GENERAL }

    private MobArchetypeRules() { }

    public static Archetype archetype(EntityType type) {
        if (type == null) return Archetype.GENERAL;
        return switch (type) {
            case WITHER, ENDER_DRAGON, WARDEN, ELDER_GUARDIAN -> Archetype.BOSS;
            case ZOMBIE, HUSK, DROWNED, ZOMBIE_VILLAGER, PIGLIN, PIGLIN_BRUTE,
                    ZOMBIFIED_PIGLIN, VINDICATOR, WITHER_SKELETON -> Archetype.BRUISER;
            case SKELETON, STRAY, BOGGED, PILLAGER -> Archetype.RANGED;
            case SPIDER, CAVE_SPIDER -> Archetype.CLIMBER;
            case PHANTOM, VEX, GHAST, BLAZE -> Archetype.AERIAL;
            case GUARDIAN -> Archetype.AQUATIC;
            case SILVERFISH, ENDERMITE -> Archetype.CRAWLER;
            case CREEPER, ENDERMAN, WITCH -> Archetype.SKIRMISHER;
            default -> Archetype.GENERAL;
        };
    }

    /** Stable template selection: the same entity UUID always receives the same template. */
    public static String eliteTemplate(EntityType type, String rank, long entityMostBits, long entityLeastBits) {
        if (rank == null || rank.equalsIgnoreCase("common") || rank.equalsIgnoreCase("hardened")) return "none";
        if (archetype(type) == Archetype.BOSS) return "boss";
        String[] templates = switch (archetype(type)) {
            case BRUISER -> new String[]{"brute", "juggernaut"};
            case SKIRMISHER, RANGED -> new String[]{"stalker", "marksman"};
            case CLIMBER, CRAWLER -> new String[]{"ambusher", "venom"};
            case AERIAL -> new String[]{"diver", "storm"};
            case AQUATIC -> new String[]{"undertow", "venom"};
            default -> new String[]{"champion", "veteran"};
        };
        long mixed = entityMostBits ^ Long.rotateLeft(entityLeastBits, 17);
        return templates[(int) Math.floorMod(mixed, templates.length)];
    }
}
