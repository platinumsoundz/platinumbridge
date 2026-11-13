package com.platinum.core.mob;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class MobRankChanceRulesTest {
    @Test
    void selectsConfiguredRanksInOrderAndLeavesResidualChanceForCommon() {
        Map<String, Double> chances = new LinkedHashMap<>();
        chances.put("boss", 5.0D);
        chances.put("elite", 15.0D);
        assertEquals("boss", MobRankChanceRules.choose(2.0D, chances));
        assertEquals("elite", MobRankChanceRules.choose(10.0D, chances));
        assertEquals("common", MobRankChanceRules.choose(20.0D, chances));
        assertEquals("common", MobRankChanceRules.choose(99.9D, chances));
    }

    @Test
    void invalidOrOvercommittedWeightsFailClosedToCommon() {
        assertEquals("common", MobRankChanceRules.choose(1.0D, Map.of("boss", 101.0D)));
        assertEquals("common", MobRankChanceRules.choose(1.0D, Map.of("boss", 60.0D, "elite", 50.0D)));
        assertEquals("common", MobRankChanceRules.choose(1.0D, Map.of("boss", Double.NaN)));
        assertEquals("common", MobRankChanceRules.choose(Double.NaN, Map.of("boss", 10.0D)));
        assertEquals("common", MobRankChanceRules.choose(100.0D, Map.of("boss", 100.0D)));
    }
}
