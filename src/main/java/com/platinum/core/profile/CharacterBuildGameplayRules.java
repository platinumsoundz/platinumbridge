package com.platinum.core.profile;

/** Pure caps and deterministic arithmetic for live Character stat effects. */
public final class CharacterBuildGameplayRules {
    public static final double MAX_MINING_SPEED_MULTIPLIER = 1.25D;
    public static final double MAX_GATHERING_YIELD_MULTIPLIER = 1.25D;
    public static final double MAX_HEALTH_BONUS = 20.0D;
    public static final double DEEP_SURVEY_ORE_YIELD_BONUS = 0.05D;
    private CharacterBuildGameplayRules() { }

    public static double miningSpeedMultiplier(double configured) {
        if (!Double.isFinite(configured)) return 1.0D;
        return Math.max(1.0D, Math.min(MAX_MINING_SPEED_MULTIPLIER, configured));
    }

    public static double maximumHealthBonus(double totalHealth) {
        if (!Double.isFinite(totalHealth)) return 0.0D;
        return Math.max(0.0D, Math.min(MAX_HEALTH_BONUS, totalHealth - 20.0D));
    }

    public static boolean shouldApplyGatheringYield(boolean naturalResource, boolean silkTouch,
                                                   boolean ore, boolean deepSurvey) {
        return naturalResource && !silkTouch && (!ore || deepSurvey);
    }

    public static double gatheringYieldMultiplier(double configured, boolean ore, boolean deepSurvey) {
        double multiplier = Double.isFinite(configured) ? Math.max(1.0D, configured) : 1.0D;
        if (ore && deepSurvey) multiplier += DEEP_SURVEY_ORE_YIELD_BONUS;
        return Math.min(MAX_GATHERING_YIELD_MULTIPLIER, multiplier);
    }

    public static double currentHealthAfterMaximumChange(double currentHealth, double maximumHealth) {
        if (!Double.isFinite(currentHealth) || currentHealth < 0.0D) return 0.0D;
        if (!Double.isFinite(maximumHealth) || maximumHealth < 0.0D) return currentHealth;
        return Math.min(currentHealth, maximumHealth);
    }

    /** Applies fractional yield as whole items plus a probability for one extra item. */
    public static int increasedDropAmount(int baseAmount, double configuredMultiplier,
                                          double roll, int maximumStackSize) {
        if (baseAmount <= 0 || maximumStackSize <= 0) return 0;
        int base = Math.min(baseAmount, maximumStackSize);
        if (!Double.isFinite(roll)) return base;
        double multiplier = Double.isFinite(configuredMultiplier)
                ? Math.max(1.0D, Math.min(MAX_GATHERING_YIELD_MULTIPLIER, configuredMultiplier)) : 1.0D;
        double extra = base * (multiplier - 1.0D);
        int whole = (int) Math.floor(extra);
        double fraction = extra - whole;
        int bonus = whole + (roll >= 0.0D && roll < fraction ? 1 : 0);
        return Math.min(maximumStackSize, base + bonus);
    }
}
