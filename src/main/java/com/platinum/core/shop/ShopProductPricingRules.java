package com.platinum.core.shop;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Validates independent shop buy/sell directions and normalises the legacy
 * EconomyShopGUI -1 disabled-price sentinel to a safe zero-valued price.
 */
public final class ShopProductPricingRules {
    private static final BigDecimal DISABLED_SENTINEL = new BigDecimal("-1.00");
    private static final BigDecimal MAX_PRICE = new BigDecimal("1000000000000.00");

    public record ResolvedPrices(BigDecimal buyPrice, BigDecimal sellPrice,
                                 boolean buyEnabled, boolean sellEnabled) {
        public ResolvedPrices {
            Objects.requireNonNull(buyPrice, "buyPrice");
            Objects.requireNonNull(sellPrice, "sellPrice");
        }
    }

    private ShopProductPricingRules() { }

    /**
     * Resolves omitted direction flags from positive prices. A configured
     * -1.00 is accepted only as the legacy disabled-direction sentinel; it is
     * stored as zero so negative prices can never reach transaction code.
     */
    public static ResolvedPrices resolve(BigDecimal configuredBuyPrice,
                                         BigDecimal configuredSellPrice,
                                         Boolean configuredBuyEnabled,
                                         Boolean configuredSellEnabled) {
        Objects.requireNonNull(configuredBuyPrice, "configuredBuyPrice");
        Objects.requireNonNull(configuredSellPrice, "configuredSellPrice");

        boolean buyEnabled = configuredBuyEnabled != null
                ? configuredBuyEnabled : configuredBuyPrice.signum() > 0;
        boolean sellEnabled = configuredSellEnabled != null
                ? configuredSellEnabled : configuredSellPrice.signum() > 0;

        BigDecimal buyPrice = normaliseDisabledPrice(configuredBuyPrice, buyEnabled, "Buy");
        BigDecimal sellPrice = normaliseDisabledPrice(configuredSellPrice, sellEnabled, "Sell");

        if (buyPrice.compareTo(MAX_PRICE) > 0 || sellPrice.compareTo(MAX_PRICE) > 0) {
            throw new IllegalArgumentException("Shop prices exceed the configured safety limit.");
        }
        if (buyEnabled && buyPrice.signum() <= 0) {
            throw new IllegalArgumentException("A buy-enabled product must have a positive buy price.");
        }
        if (sellEnabled && sellPrice.signum() <= 0) {
            throw new IllegalArgumentException("A sell-enabled product must have a positive sell price.");
        }
        if (buyEnabled && sellEnabled && sellPrice.compareTo(buyPrice) > 0) {
            throw new IllegalArgumentException("Sell price cannot exceed buy price when both directions are enabled.");
        }
        return new ResolvedPrices(buyPrice, sellPrice, buyEnabled, sellEnabled);
    }

    private static BigDecimal normaliseDisabledPrice(BigDecimal configuredPrice,
                                                       boolean directionEnabled,
                                                       String direction) {
        if (configuredPrice.signum() >= 0) return configuredPrice;
        if (!directionEnabled && configuredPrice.compareTo(DISABLED_SENTINEL) == 0) {
            return BigDecimal.ZERO.setScale(2);
        }
        throw new IllegalArgumentException(direction
                + " price cannot be negative; use -1 only for a disabled legacy direction.");
    }
}
