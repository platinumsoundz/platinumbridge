package com.platinum.core.survival;

/**
 * Pure, bounded calculations for survival simulation ticks.
 *
 * Rates named "per minute" are scaled by elapsed wall-clock seconds rather
 * than assuming the scheduler always fires at exactly sixty-second intervals.
 */
public final class SurvivalTickMath {
    private SurvivalTickMath() { }

    public static double scalePerMinute(double ratePerMinute, double elapsedSeconds) {
        requireFinite(ratePerMinute, "ratePerMinute");
        requireFinite(elapsedSeconds, "elapsedSeconds");
        if (ratePerMinute < 0.0D || elapsedSeconds < 0.0D) {
            throw new IllegalArgumentException("Rates and elapsed time cannot be negative.");
        }
        return ratePerMinute * (elapsedSeconds / 60.0D);
    }

    public static double moveTowards(double current, double target, double maximumChange) {
        requireFinite(current, "current");
        requireFinite(target, "target");
        requireFinite(maximumChange, "maximumChange");
        if (maximumChange < 0.0D) throw new IllegalArgumentException("maximumChange cannot be negative.");
        if (current < target) return Math.min(target, current + maximumChange);
        if (current > target) return Math.max(target, current - maximumChange);
        return current;
    }

    public static double recover(double currentCondition, double recoveryPerMinute, double elapsedSeconds) {
        requireFinite(currentCondition, "currentCondition");
        return Math.max(0.0D, currentCondition - scalePerMinute(recoveryPerMinute, elapsedSeconds));
    }

    public static double staminaAfter(double current, boolean sprinting,
                                      double sprintDrainPerSecond, double recoveryPerSecond,
                                      double elapsedSeconds) {
        return staminaAfter(current, sprinting, sprintDrainPerSecond, recoveryPerSecond,
                elapsedSeconds, StaminaCapacityRules.BASE_CAPACITY);
    }

    public static double staminaAfter(double current, boolean sprinting,
                                      double sprintDrainPerSecond, double recoveryPerSecond,
                                      double elapsedSeconds, double capacity) {
        requireFinite(current, "current");
        requireFinite(sprintDrainPerSecond, "sprintDrainPerSecond");
        requireFinite(recoveryPerSecond, "recoveryPerSecond");
        requireFinite(elapsedSeconds, "elapsedSeconds");
        if (sprintDrainPerSecond < 0.0D || recoveryPerSecond < 0.0D || elapsedSeconds < 0.0D) {
            throw new IllegalArgumentException("Stamina rates and elapsed time cannot be negative.");
        }
        double maximum = StaminaCapacityRules.capacity(capacity);
        double bounded = Math.max(0.0D, Math.min(maximum, current));
        double change = (sprinting ? -sprintDrainPerSecond : recoveryPerSecond) * elapsedSeconds;
        return Math.max(0.0D, Math.min(maximum, bounded + change));
    }

    /** True when a timer crosses one or more complete interval boundaries. */
    public static boolean crossedInterval(double previous, double current, double interval) {
        requireFinite(previous, "previous");
        requireFinite(current, "current");
        requireFinite(interval, "interval");
        if (previous < 0.0D || current < previous || interval <= 0.0D) {
            throw new IllegalArgumentException("Timer values must be ordered and interval must be positive.");
        }
        return Math.floor(previous / interval) < Math.floor(current / interval);
    }

    public static double chance(double configuredChance) {
        if (!Double.isFinite(configuredChance)) return 0.0D;
        return Math.max(0.0D, Math.min(1.0D, configuredChance));
    }

    private static void requireFinite(double value, String name) {
        if (!Double.isFinite(value)) throw new IllegalArgumentException(name + " must be finite.");
    }
}
