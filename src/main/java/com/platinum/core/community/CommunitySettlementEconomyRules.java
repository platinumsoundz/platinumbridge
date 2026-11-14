package com.platinum.core.community;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Pure, bounded calculations for settlement taxes and upkeep policy. */
public final class CommunitySettlementEconomyRules {
    private static final int MAXIMUM_TAX_BASIS_POINTS = 2_000;

    private CommunitySettlementEconomyRules() { }

    public static BigDecimal taxDue(BigDecimal balance, int basisPoints) {
        if (balance == null || balance.signum() <= 0
                || basisPoints < 0 || basisPoints > MAXIMUM_TAX_BASIS_POINTS) {
            return BigDecimal.ZERO.setScale(2);
        }
        return balance.multiply(BigDecimal.valueOf(basisPoints))
                .divide(BigDecimal.valueOf(10_000L), 2, RoundingMode.DOWN);
    }
}
