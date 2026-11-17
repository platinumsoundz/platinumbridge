package com.platinum.core.ability;

/** Overflow-safe monotonic-nanotime arithmetic for ability cooldowns. */
public final class AbilityCooldownMath {
    public static final long MAX_COOLDOWN_MILLIS = Long.MAX_VALUE / 1_000_000L;

    private AbilityCooldownMath() { }

    public static long deadlineAfter(long nowNanos, long cooldownMillis) {
        if (cooldownMillis < 0 || cooldownMillis > MAX_COOLDOWN_MILLIS) {
            throw new IllegalArgumentException("Ability cooldown is outside the supported range.");
        }
        long durationNanos = cooldownMillis * 1_000_000L;
        if (nowNanos > Long.MAX_VALUE - durationNanos) return Long.MAX_VALUE;
        return nowNanos + durationNanos;
    }

    public static long remainingMillis(long nowNanos, long deadlineNanos) {
        if (deadlineNanos <= nowNanos) return 0L;
        long remaining;
        try {
            remaining = Math.subtractExact(deadlineNanos, nowNanos);
        } catch (ArithmeticException overflow) {
            remaining = Long.MAX_VALUE;
        }
        return remaining / 1_000_000L;
    }
}
