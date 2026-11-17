package com.platinum.core.adventure;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class CompanionMarketplacePricingRulesTest {

    @Test
    void acceptsExactPositiveIntegerConfiguration() {
        assertEquals(100L, CompanionMarketplacePricingRules.resolve(100).orElseThrow());
        assertEquals(250L, CompanionMarketplacePricingRules.resolve(250L).orElseThrow());
        assertEquals(300L, CompanionMarketplacePricingRules.resolve(new BigDecimal("300.00")).orElseThrow());
        assertEquals(400L, CompanionMarketplacePricingRules.resolve("400").orElseThrow());
    }

    @Test
    void rejectsUnsetDisabledFractionalAndOutOfRangeValues() {
        assertTrue(CompanionMarketplacePricingRules.resolve(null).isEmpty());
        assertTrue(CompanionMarketplacePricingRules.resolve(-1).isEmpty());
        assertTrue(CompanionMarketplacePricingRules.resolve(0).isEmpty());
        assertTrue(CompanionMarketplacePricingRules.resolve(new BigDecimal("10.50")).isEmpty());
        assertTrue(CompanionMarketplacePricingRules.resolve("10.5").isEmpty());
        assertTrue(CompanionMarketplacePricingRules.resolve("not-a-price").isEmpty());
        assertTrue(CompanionMarketplacePricingRules.resolve(1_000_000_001L).isEmpty());
        assertTrue(CompanionMarketplacePricingRules.resolve(Double.NaN).isEmpty());
    }

    @Test
    void acceptsTheConfiguredUpperBound() {
        assertEquals(CompanionMarketplacePricingRules.MAX_PRICE,
                CompanionMarketplacePricingRules.resolve(
                        CompanionMarketplacePricingRules.MAX_PRICE).orElseThrow());
    }
}
