package com.platinum.core.community;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CommunitySettlementEconomyRulesTest {
    @Test void calculatesPercentageTaxToTwoDecimalPlacesWithoutRoundingUp() {
        assertEquals(new BigDecimal("5.00"),
                CommunitySettlementEconomyRules.taxDue(new BigDecimal("100.00"), 500));
        assertEquals(new BigDecimal("0.33"),
                CommunitySettlementEconomyRules.taxDue(new BigDecimal("16.99"), 200));
    }

    @Test void zeroOrInvalidTaxInputsNeverCharge() {
        assertEquals(new BigDecimal("0.00"),
                CommunitySettlementEconomyRules.taxDue(new BigDecimal("100.00"), 0));
        assertEquals(new BigDecimal("0.00"),
                CommunitySettlementEconomyRules.taxDue(new BigDecimal("-1.00"), 500));
        assertEquals(new BigDecimal("0.00"),
                CommunitySettlementEconomyRules.taxDue(new BigDecimal("100.00"), 2500));
    }
}
