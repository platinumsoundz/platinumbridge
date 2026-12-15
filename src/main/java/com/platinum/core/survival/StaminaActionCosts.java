package com.platinum.core.survival;

/** Pure stamina arithmetic shared by sprint and action-cost mechanics. */
public final class StaminaActionCosts {
    private StaminaActionCosts() {}

    public static double afterCost(double current, double cost) {
        if (!Double.isFinite(current) || !Double.isFinite(cost)) {
            throw new IllegalArgumentException("Stamina and action cost must be finite.");
        }
        double boundedCurrent = Math.max(0.0D, Math.min(100.0D, current));
        double boundedCost = Math.max(0.0D, cost);
        return Math.max(0.0D, boundedCurrent - boundedCost);
    }
}
