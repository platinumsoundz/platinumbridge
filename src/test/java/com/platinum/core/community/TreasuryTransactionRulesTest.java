package com.platinum.core.community;

import com.platinum.core.economy.EconomyTransferResult;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class TreasuryTransactionRulesTest {
    private EconomyTransferResult result(EconomyTransferResult.Status status) {
        return new EconomyTransferResult(status, "settlement:test", "test",
                new BigDecimal("10.00"), BigDecimal.ZERO, null, null, null, "");
    }

    @Test void committedAndDuplicateReceiptsAreCommitted() {
        assertEquals(TreasuryTransactionRules.Outcome.COMMITTED,
                TreasuryTransactionRules.classify(result(EconomyTransferResult.Status.SUCCESS)));
    }

    @Test void duplicateTransactionNeedsExactReceiptReview() {
        assertEquals(TreasuryTransactionRules.Outcome.REVIEW_REQUIRED,
                TreasuryTransactionRules.classify(result(EconomyTransferResult.Status.DUPLICATE_TRANSACTION)));
    }

    @Test void deterministicRejectionsAreFailed() {
        assertEquals(TreasuryTransactionRules.Outcome.FAILED,
                TreasuryTransactionRules.classify(result(EconomyTransferResult.Status.INVALID_AMOUNT)));
        assertEquals(TreasuryTransactionRules.Outcome.FAILED,
                TreasuryTransactionRules.classify(result(EconomyTransferResult.Status.INVALID_ACCOUNT)));
        assertEquals(TreasuryTransactionRules.Outcome.FAILED,
                TreasuryTransactionRules.classify(result(EconomyTransferResult.Status.INSUFFICIENT_FUNDS)));
    }

    @Test void unavailableAndAmbiguousResultsRequireReview() {
        assertEquals(TreasuryTransactionRules.Outcome.REVIEW_REQUIRED,
                TreasuryTransactionRules.classify(null));
        assertEquals(TreasuryTransactionRules.Outcome.REVIEW_REQUIRED,
                TreasuryTransactionRules.classify(result(EconomyTransferResult.Status.NO_PROVIDER)));
        assertEquals(TreasuryTransactionRules.Outcome.REVIEW_REQUIRED,
                TreasuryTransactionRules.classify(result(EconomyTransferResult.Status.PROVIDER_ERROR)));
    }
}
