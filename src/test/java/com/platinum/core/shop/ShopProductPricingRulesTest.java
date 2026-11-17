package com.platinum.core.shop;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class ShopProductPricingRulesTest {

    @Test
    void preservesLegacySellOnlyProducts() {
        var prices = ShopProductPricingRules.resolve(
                new BigDecimal("-1.00"), new BigDecimal("10.00"), null, null);

        assertEquals(new BigDecimal("0.00"), prices.buyPrice());
        assertEquals(new BigDecimal("10.00"), prices.sellPrice());
        assertFalse(prices.buyEnabled());
        assertTrue(prices.sellEnabled());
    }

    @Test
    void preservesLegacyBuyOnlyProducts() {
        var prices = ShopProductPricingRules.resolve(
                new BigDecimal("25.00"), new BigDecimal("-1.00"), null, null);

        assertEquals(new BigDecimal("25.00"), prices.buyPrice());
        assertEquals(new BigDecimal("0.00"), prices.sellPrice());
        assertTrue(prices.buyEnabled());
        assertFalse(prices.sellEnabled());
    }

    @Test
    void allowsSellOnlyPriceToExceedUnavailableBuyPrice() {
        var prices = ShopProductPricingRules.resolve(
                new BigDecimal("-1.00"), new BigDecimal("2500.00"), null, null);

        assertFalse(prices.buyEnabled());
        assertTrue(prices.sellEnabled());
        assertEquals(new BigDecimal("2500.00"), prices.sellPrice());
    }

    @Test
    void rejectsSellPriceAboveBuyPriceWhenBothDirectionsAreEnabled() {
        assertThrows(IllegalArgumentException.class, () -> ShopProductPricingRules.resolve(
                new BigDecimal("10.00"), new BigDecimal("10.01"), true, true));
    }

    @Test
    void acceptsZeroPricesOnlyForDisabledDirections() {
        var prices = ShopProductPricingRules.resolve(
                BigDecimal.ZERO.setScale(2), BigDecimal.ZERO.setScale(2), false, false);
        assertFalse(prices.buyEnabled());
        assertFalse(prices.sellEnabled());

        assertThrows(IllegalArgumentException.class, () -> ShopProductPricingRules.resolve(
                BigDecimal.ZERO, BigDecimal.ONE, true, true));
        assertThrows(IllegalArgumentException.class, () -> ShopProductPricingRules.resolve(
                BigDecimal.ONE, BigDecimal.ZERO, true, true));
    }

    @Test
    void rejectsNegativeValuesOtherThanLegacySentinel() {
        assertThrows(IllegalArgumentException.class, () -> ShopProductPricingRules.resolve(
                new BigDecimal("-2.00"), BigDecimal.ZERO, false, false));
        assertThrows(IllegalArgumentException.class, () -> ShopProductPricingRules.resolve(
                BigDecimal.ONE, new BigDecimal("-0.50"), true, false));
    }

    @Test
    void rejectsLegacySentinelWhenDirectionIsExplicitlyEnabled() {
        assertThrows(IllegalArgumentException.class, () -> ShopProductPricingRules.resolve(
                new BigDecimal("-1.00"), BigDecimal.ONE, true, true));
        assertThrows(IllegalArgumentException.class, () -> ShopProductPricingRules.resolve(
                BigDecimal.ONE, new BigDecimal("-1.00"), true, true));
    }

    @Test
    void rejectsPricesAboveTheConfiguredLimit() {
        assertThrows(IllegalArgumentException.class, () -> ShopProductPricingRules.resolve(
                new BigDecimal("1000000000000.01"), BigDecimal.ZERO, true, false));
    }
}
