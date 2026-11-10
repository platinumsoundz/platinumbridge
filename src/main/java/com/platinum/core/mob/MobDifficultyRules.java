package com.platinum.core.mob;

/**
 * Pure, deterministic difficulty composition. Values are deliberately bounded
 * so a high level or rank cannot create unbounded health/damage multipliers.
 */
public final class MobDifficultyRules {
    public record Multipliers(double health, double damage) { }

    private MobDifficultyRules() { }

    public static Multipliers compose(String rank, int level, String preset,
                                      double rankHealth, double rankDamage,
                                      double perLevel, double maximumLevelMultiplier) {
        String safeRank = rank == null ? "common" : rank.trim().toLowerCase(java.util.Locale.ROOT);
        if (!java.util.Set.of("common", "hardened", "veteran", "elite", "champion", "boss")
                .contains(safeRank)) safeRank = "common";
        int safeLevel = Math.max(1, Math.min(100, level));
        double safeRankHealth = clamp(rankHealth, 0.1D, 4.0D, 1.0D);
        double safeRankDamage = clamp(rankDamage, 0.1D, 3.0D, 1.0D);
        double safePerLevel = clamp(perLevel, 0.0D, 0.05D, 0.0D);
        double levelCap = clamp(maximumLevelMultiplier, 1.0D, 2.0D, 1.25D);
        double levelMultiplier = Math.min(levelCap, 1.0D + ((safeLevel - 1) * safePerLevel));
        double presetMultiplier = presetMultiplier(preset);
        return new Multipliers(
                clamp(safeRankHealth * levelMultiplier * presetMultiplier, 0.1D, 8.0D, 1.0D),
                clamp(safeRankDamage * levelMultiplier * presetMultiplier, 0.1D, 5.0D, 1.0D));
    }

    public static double presetMultiplier(String preset) {
        if (preset == null) return 1.0D;
        return switch (preset.trim().toLowerCase(java.util.Locale.ROOT)) {
            case "relaxed" -> 0.90D;
            case "standard", "adaptive" -> 1.0D;
            case "challenging" -> 1.10D;
            case "brutal" -> 1.20D;
            default -> 1.0D;
        };
    }

    private static double clamp(double value, double minimum, double maximum, double fallback) {
        if (!Double.isFinite(value)) return fallback;
        return Math.max(minimum, Math.min(maximum, value));
    }
}
