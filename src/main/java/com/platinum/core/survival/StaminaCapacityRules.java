package com.platinum.core.survival;

/** Bounded capacity and percentage rules for profile-backed stamina. */
public final class StaminaCapacityRules {
    public static final double BASE_CAPACITY = 100.0D;
    public static final double MAX_CAPACITY = 200.0D;

    private StaminaCapacityRules() { }

    public static double capacity(double derivedCapacity) {
        if (!Double.isFinite(derivedCapacity)) return BASE_CAPACITY;
        return Math.max(BASE_CAPACITY, Math.min(MAX_CAPACITY, derivedCapacity));
    }

    /** Preserve the player's percentage when an unlocked build changes capacity. */
    public static double reconcile(double current, double previousCapacity, double nextCapacity) {
        double previous = capacity(previousCapacity);
        double next = capacity(nextCapacity);
        if (!Double.isFinite(current)) current = 0.0D;
        double bounded = Math.max(0.0D, Math.min(previous, current));
        return Math.max(0.0D, Math.min(next, bounded / previous * next));
    }

    public static int percent(double current, double capacityValue) {
        double maximum = capacity(capacityValue);
        if (!Double.isFinite(current)) return 0;
        return (int) Math.round(Math.max(0.0D, Math.min(maximum, current)) / maximum * 100.0D);
    }
}
