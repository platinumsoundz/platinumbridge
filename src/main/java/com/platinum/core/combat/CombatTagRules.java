package com.platinum.core.combat;

/** Safe timestamp arithmetic and recovery bounds for combat tags. */
public final class CombatTagRules {
    private CombatTagRules() { }

    public static long expiry(long nowMillis, long durationMillis) {
        long now = Math.max(0L, nowMillis);
        long duration = Math.max(1_000L, Math.min(600_000L, durationMillis));
        return now > Long.MAX_VALUE - duration ? Long.MAX_VALUE : now + duration;
    }

    public static long restoredExpiry(long storedUntil, long nowMillis, long durationMillis) {
        long now = Math.max(0L, nowMillis);
        if (storedUntil <= now) return 0L;
        return Math.min(storedUntil, expiry(now, durationMillis));
    }
}
