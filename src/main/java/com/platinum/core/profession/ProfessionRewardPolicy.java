package com.platinum.core.profession;

/** Pure anti-farm rules shared by the profession event bridge and its regression tests. */
public final class ProfessionRewardPolicy {
    private ProfessionRewardPolicy() { }

    public static boolean shouldAwardHostileKill(
            boolean hostileMonster, boolean hasPlayerKiller, boolean spawnerSpawned) {
        return hostileMonster && hasPlayerKiller && !spawnerSpawned;
    }

    public static boolean shouldAwardBlockBreak(boolean markedNonNatural) {
        return shouldAwardBlockBreak(markedNonNatural, false);
    }

    /**
     * Placed/formed resource blocks remain excluded, but a fully grown crop is a
     * legitimate farming harvest even when provenance records that it was planted.
     * Immature crops and every other marked resource remain ineligible.
     */
    public static boolean shouldAwardBlockBreak(boolean markedNonNatural, boolean matureCrop) {
        return !markedNonNatural || matureCrop;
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
