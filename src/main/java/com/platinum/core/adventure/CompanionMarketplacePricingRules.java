package com.platinum.core.adventure;

import java.math.BigDecimal;
import java.util.OptionalLong;

/** Strictly resolves integer companion prices without silently truncating YAML values. */
public final class CompanionMarketplacePricingRules {
    public static final long MAX_PRICE = 1_000_000_000L;

    private CompanionMarketplacePricingRules() { }

    /**
     * Returns a usable positive integer price, or empty for unset, disabled,
     * malformed, fractional, negative or out-of-range configuration values.
     */
    public static OptionalLong resolve(Object configuredValue) {
        if (configuredValue == null) return OptionalLong.empty();
        try {
            BigDecimal value;
            if (configuredValue instanceof BigDecimal decimal) {
                value = decimal;
            } else if (configuredValue instanceof Number number) {
                value = new BigDecimal(number.toString());
            } else if (configuredValue instanceof String text
                    && text.trim().matches("[0-9]+")) {
                value = new BigDecimal(text.trim());
            } else {
                return OptionalLong.empty();
            }
            long price = value.longValueExact();
            return price >= 1L && price <= MAX_PRICE
                    ? OptionalLong.of(price) : OptionalLong.empty();
        } catch (ArithmeticException | NumberFormatException invalid) {
            return OptionalLong.empty();
        }
    }
}
