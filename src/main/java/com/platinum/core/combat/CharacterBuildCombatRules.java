package com.platinum.core.combat;

/** Pure, bounded policy for character-build damage bonuses. */
public final class CharacterBuildCombatRules {
    public static final double MAX_OUTGOING_MULTIPLIER = 1.15D;
    public static final double MAX_DEFENCE_REDUCTION = 0.10D;

    private CharacterBuildCombatRules() { }

    public static boolean isBossRank(String rank) {
        return rank != null && "boss".equalsIgnoreCase(rank.trim());
    }

    public static double outgoingDamage(double damage, double multiplier) {
        double base = CombatDamageRules.normalize(damage, 0.0D);
        double bounded = finiteClamp(multiplier, 1.0D, MAX_OUTGOING_MULTIPLIER, 1.0D);
        return CombatDamageRules.normalize(base * bounded, base);
    }

    public static double incomingMobDamage(double damage, double reduction) {
        double base = CombatDamageRules.normalize(damage, 0.0D);
        double bounded = finiteClamp(reduction, 0.0D, MAX_DEFENCE_REDUCTION, 0.0D);
        return CombatDamageRules.normalize(base * (1.0D - bounded), base);
    }

    private static double finiteClamp(double value, double minimum, double maximum, double fallback) {
        if (!Double.isFinite(value)) return fallback;
        return Math.max(minimum, Math.min(maximum, value));
    }
}
