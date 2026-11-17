package com.platinum.core.profile;

/** Pure caps and deterministic arithmetic for live Character stat effects. */
public final class CharacterBuildGameplayRules {
    public static final double MAX_MINING_SPEED_MULTIPLIER = 1.25D;
    public static final double MAX_GATHERING_YIELD_MULTIPLIER = 1.25D;

    private CharacterBuildGameplayRules() { }

    public static double miningSpeedMultiplier(double configured) {
        if (!Double.isFinite(configured)) return 1.0D;
        return Math.max(1.0D, Math.min(MAX_MINING_SPEED_MULTIPLIER, configured));
    }

    /**
     * Applies a fractional bonus as whole items plus a probability for one
     * additional item. The result never exceeds the existing stack's max size.
     */
    public static int increasedDropAmount(int baseAmount, double configuredMultiplier,
                                          double roll, int maximumStackSize) {
        if (baseAmount <= 0 || maximumStackSize <= 0 || !Double.isFinite(roll)) return Math.max(0, baseAmount);
        int base = Math.min(baseAmount, maximumStackSize);
        double multiplier = Double.isFinite(configuredMultiplier)
                ? Math.max(1.0D, Math.min(MAX_GATHERING_YIELD_MULTIPLIER, configuredMultiplier))
                : 1.0D;
        double extra = base * (multiplier - 1.0D);
        int whole = (int) Math.floor(extra);
        double fraction = extra - whole;
        int bonus = whole + (roll >= 0.0D && roll < fraction ? 1 : 0);
        return Math.min(maximumStackSize, base + bonus);
    }
}
