package com.platinum.core.profile;

/** Small deterministic guards shared by profile-backed skill reward paths. */
public final class SkillRewardPolicy {
    private SkillRewardPolicy() { }

    /** Ordinary hostile-kill rewards must not overlap the boss contribution reward path. */
    public static boolean shouldAwardOrdinaryHostileKill(boolean hostileMonster, boolean boss) {
        return hostileMonster && !boss;
    }

    /** Fighting XP has its own source/config/cooldown gate, independent of Platinum XP. */
    public static boolean shouldAwardFightingKill(boolean eligibleKill, long rewardAmount,
                                                   boolean sourceAllowed, long previousAwardAt,
                                                   long now, long cooldownMillis) {
        return eligibleKill && rewardAmount > 0L && sourceAllowed
                && cooldownElapsed(previousAwardAt, now, cooldownMillis);
    }

    /** Defence progression is for player/hostile combat, never environmental damage. */
    public static boolean shouldAwardDefendedDamage(boolean entityAttack, boolean eligibleAttacker) {
        return entityAttack && eligibleAttacker;
    }

    /**
     * Placed/formed resources are excluded, except mature crops which are the
     * intended farming progression loop. The caller still validates crop type
     * and maturity before setting farmingCrop=true.
     */
    public static boolean shouldAwardResourceBreak(boolean markedNonNatural, boolean farmingCrop) {
        return !markedNonNatural || farmingCrop;
    }

    /** Shared, bounded crop classifier used by skill and profession progression. */
    public static boolean isMatureFarmingCrop(String materialName, int age, int maximumAge) {
        if (materialName == null || age < 0 || maximumAge < 0 || age < maximumAge) return false;
        String name = materialName.trim().toUpperCase(java.util.Locale.ROOT);
        return name.contains("WHEAT") || name.contains("CARROT") || name.contains("POTATO")
                || name.contains("BEETROOT") || name.contains("NETHER_WART")
                || name.contains("COCOA") || name.contains("SWEET_BERRY");
    }

    /** Reject empty potion bases while allowing effect-bearing vanilla or custom potions. */
    public static boolean isEligibleAlchemyPotion(String materialName, String basePotionType,
                                                   boolean hasCustomEffects) {
        if (materialName == null) return false;
        String material = materialName.trim().toUpperCase(java.util.Locale.ROOT);
        if (!java.util.Set.of("POTION", "SPLASH_POTION", "LINGERING_POTION").contains(material)) {
            return false;
        }
        if (hasCustomEffects) return true;
        if (basePotionType == null || basePotionType.isBlank()) return false;
        String base = basePotionType.trim().toUpperCase(java.util.Locale.ROOT);
        return !java.util.Set.of("WATER", "AWKWARD", "MUNDANE", "THICK").contains(base);
    }

    /** Alchemy actions must be eligible, configured and outside their persisted anti-farm cooldown. */
    public static boolean shouldAwardAlchemyAction(boolean eligibleAction, long rewardAmount,
                                                    long previousAwardAt, long now, long cooldownMillis) {
        return eligibleAction && rewardAmount > 0L
                && cooldownElapsed(previousAwardAt, now, cooldownMillis);
    }

    /** A temporary player attribution is valid only within its bounded lifetime. */
    public static boolean isAttributionFresh(long attributedAt, long now, long maximumAgeMillis) {
        if (attributedAt <= 0L || now < attributedAt) return false;
        return now - attributedAt <= Math.max(0L, maximumAgeMillis);
    }

    /** Clock rollback never shortens a persisted cooldown. */
    public static boolean cooldownElapsed(long previousAwardAt, long now, long cooldownMillis) {
        if (previousAwardAt <= 0L) return true;
        return now >= previousAwardAt && now - previousAwardAt >= Math.max(0L, cooldownMillis);
    }
}
