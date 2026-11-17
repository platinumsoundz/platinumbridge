package com.platinum.core.item;

import java.util.Map;
import java.util.Set;

/** Bounded metadata multipliers consumed by Equipment Mastery. */
public final class ItemRarityRules {
    private ItemRarityRules() { }

    public static double rarityMultiplier(Set<String> tags) {
        if (tags == null || tags.isEmpty()) return 1.0D;
        double best = 1.0D;
        for (String tag : tags) {
            if (tag == null) continue;
            String value = tag.trim().toLowerCase(java.util.Locale.ROOT);
            if (value.startsWith("rarity.")) value = value.substring("rarity.".length());
            double multiplier = switch (value) {
                case "uncommon" -> 1.02D;
                case "rare" -> 1.04D;
                case "epic" -> 1.06D;
                case "legendary" -> 1.08D;
                case "mythic" -> 1.10D;
                default -> 1.0D;
            };
            best = Math.max(best, multiplier);
        }
        return best;
    }

    public static double attributeMultiplier(Map<String, Double> attributes, String key) {
        if (attributes == null || key == null) return 1.0D;
        Double value = attributes.get(key);
        if (value == null || !Double.isFinite(value)) return 1.0D;
        return clamp(value, 0.75D, 1.25D);
    }

    public static double mobRankMultiplier(String rank) {
        if (rank == null) return 1.0D;
        return switch (rank.trim().toLowerCase(java.util.Locale.ROOT)) {
            case "elite" -> 1.02D;
            case "champion" -> 1.04D;
            case "boss" -> 1.06D;
            default -> 1.0D;
        };
    }

    public static double combinedMultiplier(Set<String> tags, Map<String, Double> attributes,
                                             String attributeKey, String mobRank) {
        return clamp(rarityMultiplier(tags) * attributeMultiplier(attributes, attributeKey)
                * mobRankMultiplier(mobRank), 0.75D, 1.25D);
    }

    private static double clamp(double value, double minimum, double maximum) {
        if (!Double.isFinite(value)) return 1.0D;
        return Math.max(minimum, Math.min(maximum, value));
    }
}
