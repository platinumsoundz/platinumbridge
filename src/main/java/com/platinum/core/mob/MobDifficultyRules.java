package com.platinum.core.mob;

/**
 * Pure, deterministic difficulty composition. Values are deliberately bounded
 * so a high level or rank cannot create unbounded health/damage multipliers.
 */
public final class MobDifficultyRules {
    public record Multipliers(double health, double damage) { }
    public record ContextFactors(double world, double biome, double depth,
                                 double event, double progression, double party) {
        public static ContextFactors neutral() {
            return new ContextFactors(1.0D, 1.0D, 1.0D, 1.0D, 1.0D, 1.0D);
        }
    }

    private MobDifficultyRules() { }

    public static Multipliers compose(String rank, int level, String preset,
                                      double rankHealth, double rankDamage,
                                      double perLevel, double maximumLevelMultiplier) {
        String safeRank = rank == null ? "common" : rank.trim().toLowerCase(java.util.Locale.ROOT);
        boolean knownRank = java.util.Set.of("common", "hardened", "veteran", "elite", "champion", "boss")
                .contains(safeRank);
        if (!knownRank) safeRank = "common";
        int safeLevel = Math.max(1, Math.min(100, level));
        double safeRankHealth = knownRank ? clamp(rankHealth, 0.1D, 4.0D, 1.0D) : 1.0D;
        double safeRankDamage = knownRank ? clamp(rankDamage, 0.1D, 3.0D, 1.0D) : 1.0D;
        double safePerLevel = clamp(perLevel, 0.0D, 0.05D, 0.0D);
        double levelCap = clamp(maximumLevelMultiplier, 1.0D, 2.0D, 1.25D);
        double levelMultiplier = Math.min(levelCap, 1.0D + ((safeLevel - 1) * safePerLevel));
        return compose(rank, level, preset, rankHealth, rankDamage, perLevel,
                maximumLevelMultiplier, ContextFactors.neutral());
    }

    public static Multipliers compose(String rank, int level, String preset,
                                      double rankHealth, double rankDamage,
                                      double perLevel, double maximumLevelMultiplier,
                                      ContextFactors factors) {
        ContextFactors safe = factors == null ? ContextFactors.neutral() : factors;
        String safeRank = rank == null ? "common" : rank.trim().toLowerCase(java.util.Locale.ROOT);
        boolean knownRank = java.util.Set.of("common", "hardened", "veteran", "elite", "champion", "boss")
                .contains(safeRank);
        if (!knownRank) safeRank = "common";
        int safeLevel = Math.max(1, Math.min(100, level));
        double safeRankHealth = knownRank ? clamp(rankHealth, 0.1D, 4.0D, 1.0D) : 1.0D;
        double safeRankDamage = knownRank ? clamp(rankDamage, 0.1D, 3.0D, 1.0D) : 1.0D;
        double safePerLevel = clamp(perLevel, 0.0D, 0.05D, 0.0D);
        double levelCap = clamp(maximumLevelMultiplier, 1.0D, 2.0D, 1.25D);
        double levelMultiplier = Math.min(levelCap, 1.0D + ((safeLevel - 1) * safePerLevel));
        double contextMultiplier = contextMultiplier(safe);
        double presetMultiplier = presetMultiplier(preset);
        return new Multipliers(
                clamp(safeRankHealth * levelMultiplier * presetMultiplier * contextMultiplier, 0.1D, 8.0D, 1.0D),
                clamp(safeRankDamage * levelMultiplier * presetMultiplier * contextMultiplier, 0.1D, 5.0D, 1.0D));
    }

    public static int calculateLevel(int baseLevel, int maximumLevel,
                                     double distanceFromSpawn, int blocksPerLevel,
                                     long depthBelowSeaLevel, int depthBlocksPerLevel) {
        int base = Math.max(1, Math.min(100, baseLevel));
        int maximum = Math.max(base, Math.min(100, maximumLevel));
        int distanceStep = Math.max(1, Math.min(1_000_000, blocksPerLevel));
        int depthStep = Math.max(1, Math.min(1_000_000, depthBlocksPerLevel));
        long remaining = maximum - (long) base;
        double safeDistance = Double.isFinite(distanceFromSpawn)
                ? Math.max(0.0D, distanceFromSpawn) : 0.0D;
        long distanceBonus = Math.min(remaining, (long) Math.floor(safeDistance / distanceStep));
        remaining -= distanceBonus;
        long depthBonus = Math.min(remaining, Math.max(0L, depthBelowSeaLevel) / depthStep);
        return (int) (base + distanceBonus + depthBonus);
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

    public static Multipliers applyMobTypeOverrides(Multipliers base,
                                                     double healthFactor, double damageFactor) {
        if (base == null) return new Multipliers(1.0D, 1.0D);
        double health = clamp(healthFactor, 0.5D, 2.0D, 1.0D);
        double damage = clamp(damageFactor, 0.5D, 2.0D, 1.0D);
        return new Multipliers(
                clamp(base.health() * health, 0.1D, 8.0D, 1.0D),
                clamp(base.damage() * damage, 0.1D, 5.0D, 1.0D));
    }

    public static double contextMultiplier(ContextFactors factors) {
        if (factors == null) return 1.0D;
        double world = clamp(factors.world(), 0.75D, 1.50D, 1.0D);
        double biome = clamp(factors.biome(), 0.75D, 1.50D, 1.0D);
        double depth = clamp(factors.depth(), 0.90D, 1.25D, 1.0D);
        double event = clamp(factors.event(), 0.80D, 1.50D, 1.0D);
        double progression = clamp(factors.progression(), 0.90D, 1.25D, 1.0D);
        double party = clamp(factors.party(), 0.80D, 1.0D, 1.0D);
        return clamp(world * biome * depth * event * progression * party, 0.60D, 2.50D, 1.0D);
    }

    private static double clamp(double value, double minimum, double maximum, double fallback) {
        if (!Double.isFinite(value)) return fallback;
        return Math.max(minimum, Math.min(maximum, value));
    }
}
