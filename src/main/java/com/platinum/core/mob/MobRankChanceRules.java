package com.platinum.core.mob;

import java.util.Map;
import java.util.Objects;

/** Validates weighted mob-rank chances and preserves the remaining common-rank weight. */
public final class MobRankChanceRules {
    public static final double TOTAL_CHANCE = 100.0D;

    private MobRankChanceRules() { }

    public static String choose(double roll, Map<String, Double> enabledChances) {
        if (!Double.isFinite(roll) || roll < 0.0D || roll >= TOTAL_CHANCE
                || enabledChances == null) return "common";
        double total = 0.0D;
        for (Map.Entry<String, Double> entry : enabledChances.entrySet()) {
            String id = entry.getKey();
            Double chance = entry.getValue();
            if (id == null || !id.matches("[a-z][a-z0-9_-]{0,31}")
                    || chance == null || !Double.isFinite(chance) || chance < 0.0D || chance > TOTAL_CHANCE) {
                return "common";
            }
            total += chance;
            if (!Double.isFinite(total) || total > TOTAL_CHANCE) return "common";
        }
        double cursor = 0.0D;
        for (Map.Entry<String, Double> entry : enabledChances.entrySet()) {
            cursor += entry.getValue();
            if (roll < cursor) return entry.getKey();
        }
        return "common";
    }
}
