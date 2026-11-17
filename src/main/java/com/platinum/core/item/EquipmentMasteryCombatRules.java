package com.platinum.core.item;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Persistent per-target mastery claims. Each physical item identity can earn
 * combat mastery only once from a particular hostile entity, including after transfer.
 */
public final class EquipmentMasteryCombatRules {
    public record ClaimResult(boolean accepted, String encodedClaims) { }

    private EquipmentMasteryCombatRules() { }

    public static String rankForTarget(String rank, boolean vanillaBoss) {
        if (vanillaBoss) return "boss";
        return rank == null || rank.isBlank() ? "common" : rank.trim().toLowerCase(java.util.Locale.ROOT);
    }

    public static boolean isEligibleTarget(boolean hostileMonster, boolean vanillaBoss, String rank) {
        return hostileMonster || vanillaBoss || (rank != null && "boss".equalsIgnoreCase(rank.trim()));
    }

    /** Clamps a non-negative configured effect and fails closed for non-finite values. */
    public static double boundedNonNegative(double value, double maximum) {
        if (!Double.isFinite(value) || !Double.isFinite(maximum)) return 0.0D;
        return Math.min(Math.max(0.0D, maximum), Math.max(0.0D, value));
    }

    /** Combines per-piece mitigation while keeping the configured aggregate finite and bounded. */
    public static double totalArmourReduction(double combined, double maximum) {
        return boundedNonNegative(combined, maximum);
    }

    public static long experienceForTarget(String rank, int level) {
        String safeRank = rank == null ? "common" : rank.trim().toLowerCase(java.util.Locale.ROOT);
        long base = switch (safeRank) {
            case "hardened" -> 3L;
            case "veteran" -> 4L;
            case "elite" -> 6L;
            case "champion" -> 8L;
            case "boss" -> 12L;
            default -> 2L;
        };
        long levelBonus = Math.min(8L, Math.max(0, Math.min(100, level) - 1) / 5L);
        return Math.min(20L, base + levelBonus);
    }

    public static ClaimResult claim(String current, String itemInstanceId, int maximumClaims) {
        if (!isUuid(itemInstanceId)) {
            return new ClaimResult(false, current == null ? "" : current);
        }
        String canonicalItemId = itemInstanceId.toLowerCase(java.util.Locale.ROOT);
        int maximum = Math.max(1, Math.min(64, maximumClaims));
        Set<String> claims = parse(current, maximum);
        if (claims.contains(canonicalItemId) || claims.size() >= maximum) {
            return new ClaimResult(false, current == null ? "" : current);
        }
        claims.add(canonicalItemId);
        return new ClaimResult(true, String.join(";", claims));
    }

    /**
     * Reads both the current item-only format and the previous player:item format.
     * Legacy entries are reduced to item identity so transfers cannot reset a claim.
     */
    private static Set<String> parse(String encoded, int maximum) {
        Set<String> claims = new LinkedHashSet<>();
        if (encoded == null || encoded.isBlank()) return claims;
        for (String token : encoded.split(";")) {
            if (claims.size() >= maximum) break;
            String item = token;
            int separator = token.indexOf(':');
            if (separator > 0) {
                if (separator != token.lastIndexOf(':')
                        || !isUuid(token.substring(0, separator))) continue;
                item = token.substring(separator + 1);
            }
            if (isUuid(item)) claims.add(item.toLowerCase(java.util.Locale.ROOT));
        }
        return claims;
    }

    private static boolean isUuid(String value) {
        if (value == null || value.length() != 36) return false;
        try {
            return UUID.fromString(value).toString().equalsIgnoreCase(value);
        } catch (IllegalArgumentException invalid) {
            return false;
        }
    }
}
