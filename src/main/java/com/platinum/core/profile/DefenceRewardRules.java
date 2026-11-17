package com.platinum.core.profile;

import org.bukkit.entity.EntityType;

/** Pure target classification for Defence skill XP. */
final class DefenceRewardRules {
    private DefenceRewardRules() { }

    static boolean isEligibleAttacker(boolean player, boolean monster,
                                      EntityType type, String customRank) {
        if (player || monster) return true;
        if (type == EntityType.ENDER_DRAGON || type == EntityType.WITHER
                || type == EntityType.WARDEN || type == EntityType.ELDER_GUARDIAN) return true;
        return customRank != null && "boss".equalsIgnoreCase(customRank.trim());
    }
}
