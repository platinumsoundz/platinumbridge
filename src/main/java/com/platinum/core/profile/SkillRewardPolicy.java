package com.platinum.core.profile;

/** Small deterministic guards shared by profile-backed skill reward paths. */
public final class SkillRewardPolicy {
    private SkillRewardPolicy() { }

    /** Ordinary hostile-kill rewards must not overlap the boss contribution reward path. */
    public static boolean shouldAwardOrdinaryHostileKill(boolean hostileMonster, boolean boss) {
        return hostileMonster && !boss;
    }

    /** Clock rollback never shortens a persisted cooldown. */
    public static boolean cooldownElapsed(long previousAwardAt, long now, long cooldownMillis) {
        if (previousAwardAt <= 0L) return true;
        return now >= previousAwardAt && now - previousAwardAt >= Math.max(0L, cooldownMillis);
    }
}
