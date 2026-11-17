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

    /** Clock rollback never shortens a persisted cooldown. */
    public static boolean cooldownElapsed(long previousAwardAt, long now, long cooldownMillis) {
        if (previousAwardAt <= 0L) return true;
        return now >= previousAwardAt && now - previousAwardAt >= Math.max(0L, cooldownMillis);
    }
}
