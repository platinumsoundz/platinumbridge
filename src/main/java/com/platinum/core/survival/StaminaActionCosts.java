package com.platinum.core.survival;

/** Pure stamina arithmetic shared by sprint and action-cost mechanics. */
public final class StaminaActionCosts {
    private StaminaActionCosts() {}

    public static boolean hasEnough(double current, double required) {
        return hasEnough(current, required, StaminaCapacityRules.BASE_CAPACITY);
    }

    public static boolean hasEnough(double current, double required, double capacity) {
        double maximum = StaminaCapacityRules.capacity(capacity);
        if (!Double.isFinite(current) || !Double.isFinite(required) || required < 0.0D) return false;
        double boundedCurrent = Math.max(0.0D, Math.min(maximum, current));
        return boundedCurrent + 0.0001D >= required;
    }

    public static double afterCost(double current, double cost) {
        return afterCost(current, cost, StaminaCapacityRules.BASE_CAPACITY);
    }

    public static double afterCost(double current, double cost, double capacity) {
        if (!Double.isFinite(current) || !Double.isFinite(cost)) {
            throw new IllegalArgumentException("Stamina and action cost must be finite.");
        }
        double maximum = StaminaCapacityRules.capacity(capacity);
        double boundedCurrent = Math.max(0.0D, Math.min(maximum, current));
        double boundedCost = Math.max(0.0D, cost);
        return Math.max(0.0D, boundedCurrent - boundedCost);
    }
}
