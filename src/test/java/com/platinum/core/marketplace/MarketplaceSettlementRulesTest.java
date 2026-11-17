package com.platinum.core.marketplace;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MarketplaceSettlementRulesTest {
    @Test
    void newSettlementsRequireDurableTransferReceipts() {
        assertTrue(MarketplaceSettlementRules.mayStartSettlement(true));
        assertFalse(MarketplaceSettlementRules.mayStartSettlement(false));
    }

    @Test
    void recoveryNeverRestoresOrCompletesWhenProviderCannotProveOutcome() {
        assertEquals(MarketplaceSettlementRules.RecoveryDecision.MANUAL_REVIEW,
                MarketplaceSettlementRules.recoveryDecision(false, false));
        assertEquals(MarketplaceSettlementRules.RecoveryDecision.MANUAL_REVIEW,
                MarketplaceSettlementRules.recoveryDecision(false, true));
    }

    @Test
    void durableProviderUsesExactReceiptToChooseCompleteOrRestore() {
        assertEquals(MarketplaceSettlementRules.RecoveryDecision.PAYMENT_COMMITTED,
                MarketplaceSettlementRules.recoveryDecision(true, true));
        assertEquals(MarketplaceSettlementRules.RecoveryDecision.PAYMENT_NOT_COMMITTED,
                MarketplaceSettlementRules.recoveryDecision(true, false));
    }
}
