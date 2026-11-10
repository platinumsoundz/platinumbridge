package com.platinum.core.combat;

/** Pure encounter thresholds and bounded contribution reward calculations. */
public final class BossPhaseRules {
    private BossPhaseRules() { }

    public static int phaseForHealth(double currentHealth, double maximumHealth) {
        if (!Double.isFinite(currentHealth) || !Double.isFinite(maximumHealth) || maximumHealth <= 0.0D) {
            return 1;
        }
        double ratio = Math.max(0.0D, Math.min(1.0D, currentHealth / maximumHealth));
        return ratio <= 0.25D ? 4 : ratio <= 0.50D ? 3 : ratio <= 0.75D ? 2 : 1;
    }

    /** Allocates at most 50 total XP across all contributors (rounding down). */
    public static long contributionExperience(double playerDamage, double totalDamage) {
        if (!Double.isFinite(playerDamage) || !Double.isFinite(totalDamage)
                || playerDamage <= 0.0D || totalDamage <= 0.0D) return 0L;
        double share = Math.max(0.0D, Math.min(1.0D, playerDamage / totalDamage));
        return Math.max(0L, Math.min(50L, (long) Math.floor(50.0D * share)));
    }
}
