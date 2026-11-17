package com.platinum.core.profession;

/** Pure anti-farm rules shared by the profession event bridge and its regression tests. */
public final class ProfessionRewardPolicy {
    private ProfessionRewardPolicy() { }

    public static boolean shouldAwardHostileKill(
            boolean hostileMonster, boolean hasPlayerKiller, boolean spawnerSpawned) {
        return hostileMonster && hasPlayerKiller && !spawnerSpawned;
    }

    public static boolean shouldAwardBlockBreak(boolean markedNonNatural) {
        return !markedNonNatural;
    }

    /** Water bottles are not an alchemy action; custom-effect potions remain eligible. */
    public static boolean shouldAwardAlchemyPotion(boolean potionItem, boolean hasPotionMeta,
                                                    boolean hasBaseEffect, boolean hasCustomEffects) {
        return potionItem && hasPotionMeta && (hasBaseEffect || hasCustomEffects);
    }

    /** Clock rollback never shortens a persisted cooldown. */
    public static boolean cooldownElapsed(long previousAwardAt, long now, long cooldownMillis) {
        if (previousAwardAt <= 0L) return true;
        return now >= previousAwardAt && now - previousAwardAt >= Math.max(0L, cooldownMillis);
    }
}
