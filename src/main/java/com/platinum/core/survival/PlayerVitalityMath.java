package com.platinum.core.survival;

/**
 * Pure calculations for level-scaled health and virtual hunger.
 * RPG resource values are independent of Minecraft's fixed HUD ranges.
 */
public final class PlayerVitalityMath {

    private PlayerVitalityMath() { }

    public static double capacityAtLevel(int level, int startLevel, int capLevel,
                                         double start, double maximum) {
        if (!Double.isFinite(start) || !Double.isFinite(maximum) || start <= 0.0D
                || maximum < start) {
            throw new IllegalArgumentException("Vitality capacities must be finite, positive and non-decreasing.");
        }
        if (startLevel < 1 || capLevel < startLevel) {
            throw new IllegalArgumentException("Vitality level range is invalid.");
        }
        int boundedLevel = Math.max(startLevel, Math.min(capLevel, level));
        if (capLevel == startLevel) return maximum;
        double progress = (double) (boundedLevel - startLevel) / (double) (capLevel - startLevel);
        return start + (maximum - start) * progress;
    }

    /** Converts virtual hunger to Minecraft's native 0..20 food-level display. */
    public static int nativeFoodLevel(double current, double capacity) {
        requireResource(current, capacity);
        return (int) Math.round(Math.max(0.0D, Math.min(capacity, current)) / capacity * 20.0D);
    }

    /** Converts native food points to the same percentage in the virtual pool. */
    public static double virtualHungerFromNative(int foodLevel, double capacity) {
        if (!Double.isFinite(capacity) || capacity <= 0.0D) {
            throw new IllegalArgumentException("Hunger capacity must be finite and positive.");
        }
        return Math.max(0, Math.min(20, foodLevel)) / 20.0D * capacity;
    }

    /**
     * Applies exhaustion in vanilla units. Four exhaustion units consume one
     * native food point (five RPG points); virtual saturation is consumed first.
     */
    public static HungerState applyExhaustion(double hunger, double saturation,
                                               double exhaustion, double incomingExhaustion,
                                               double depletionMultiplier, double capacity) {
        requireResource(hunger, capacity);
        if (!Double.isFinite(saturation) || saturation < 0.0D
                || !Double.isFinite(exhaustion) || exhaustion < 0.0D
                || !Double.isFinite(incomingExhaustion) || incomingExhaustion < 0.0D
                || !Double.isFinite(depletionMultiplier) || depletionMultiplier < 0.0D) {
            throw new IllegalArgumentException("Hunger state and exhaustion inputs must be finite and non-negative.");
        }
        double nextSaturation = Math.min(capacity, saturation);
        double nextHunger = Math.min(capacity, hunger);
        double nextExhaustion = Math.min(100.0D, exhaustion)
                + Math.min(100.0D, incomingExhaustion) * depletionMultiplier;
        double drainSteps = Math.floor(nextExhaustion / 4.0D);
        nextExhaustion -= drainSteps * 4.0D;
        if (drainSteps > 0.0D && nextSaturation > 0.0D) {
            double saturationSteps = Math.min(drainSteps, Math.ceil(nextSaturation / 5.0D));
            nextSaturation = Math.max(0.0D, nextSaturation - saturationSteps * 5.0D);
            drainSteps -= saturationSteps;
        }
        if (drainSteps > 0.0D) nextHunger = Math.max(0.0D, nextHunger - drainSteps * 5.0D);
        if (nextHunger <= 0.0D && nextSaturation <= 0.0D) nextExhaustion = Math.min(3.999999D, nextExhaustion);
        return new HungerState(nextHunger, nextSaturation, nextExhaustion);
    }

    /** Adds food nutrition and its saturation buffer without exceeding capacity. */
    public static HungerState consumeFood(double hunger, double saturation, double exhaustion,
                                          double nutrition, double saturationNutrition,
                                          double capacity) {
        requireResource(hunger, capacity);
        if (!Double.isFinite(saturation) || saturation < 0.0D
                || !Double.isFinite(exhaustion) || exhaustion < 0.0D
                || !Double.isFinite(nutrition) || nutrition < 0.0D
                || !Double.isFinite(saturationNutrition) || saturationNutrition < 0.0D) {
            throw new IllegalArgumentException("Food nutrition and hunger state must be finite and non-negative.");
        }
        double nextHunger = Math.min(capacity, hunger + nutrition);
        double nextSaturation = Math.min(nextHunger, saturation + saturationNutrition);
        return new HungerState(nextHunger, nextSaturation, Math.min(3.999999D, exhaustion));
    }

    /** Minecraft MAX_HEALTH uses two points per heart; Platinum uses five RPG HP per Bukkit point. */
    public static double bukkitMaximumHealth(double rpgHealth) {
        if (!Double.isFinite(rpgHealth) || rpgHealth < 100.0D || rpgHealth > 200.0D) {
            throw new IllegalArgumentException("RPG health must be between 100 and 200.");
        }
        return rpgHealth / 5.0D;
    }

    private static void requireResource(double current, double capacity) {
        if (!Double.isFinite(current) || !Double.isFinite(capacity)
                || current < 0.0D || capacity <= 0.0D) {
            throw new IllegalArgumentException("Resource values must be finite and non-negative with positive capacity.");
        }
    }

    public record HungerState(double hunger, double saturation, double exhaustion) {
        public HungerState {
            if (!Double.isFinite(hunger) || hunger < 0.0D
                    || !Double.isFinite(saturation) || saturation < 0.0D
                    || !Double.isFinite(exhaustion) || exhaustion < 0.0D) {
                throw new IllegalArgumentException("Hunger state must contain finite non-negative values.");
            }
        }
    }
}
