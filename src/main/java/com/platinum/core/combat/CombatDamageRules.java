package com.platinum.core.combat;

/** Central finite damage bounds for the ordered modifier pipeline. */
public final class CombatDamageRules {
    public static final double MAXIMUM_DAMAGE = 2_048.0D;

    private CombatDamageRules() { }

    public static double normalize(double damage, double fallback) {
        if (!Double.isFinite(damage) || damage < 0.0D) {
            return Double.isFinite(fallback) && fallback >= 0.0D
                    ? Math.min(MAXIMUM_DAMAGE, fallback) : 0.0D;
        }
        return Math.min(MAXIMUM_DAMAGE, damage);
    }
}
