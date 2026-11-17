package com.platinum.core.forge;

import com.platinum.core.transaction.TransactionId;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ForgeReceiptVerifierTest {
    @Test
    void requiresBothExactDebitAndDeterministicRefundReceipts() {
        TransactionId debit = TransactionId.deterministic("forge", "operation-1");
        TransactionId refund = ForgeTransactionService.refundTransactionId(debit);
        List<TransactionId> queried = new ArrayList<>();

        ForgeReceiptVerifier.Evidence evidence = ForgeReceiptVerifier.inspect(true, debit, refund, id -> {
            queried.add(id);
            return id.equals(debit) || id.equals(refund);
        });

        assertTrue(evidence.lookupSupported());
        assertTrue(evidence.lookupCompleted());
        assertTrue(evidence.debitReceiptFound());
        assertTrue(evidence.refundReceiptFound());
        assertEquals(List.of(debit, refund), queried);
    }

    @Test
    void missingEitherReceiptCannotConfirmCompensation() {
        TransactionId debit = TransactionId.deterministic("forge", "operation-2");
        TransactionId refund = ForgeTransactionService.refundTransactionId(debit);

        ForgeReceiptVerifier.Evidence missingDebit =
                ForgeReceiptVerifier.inspect(true, debit, refund, id -> id.equals(refund));
        ForgeReceiptVerifier.Evidence missingRefund =
                ForgeReceiptVerifier.inspect(true, debit, refund, id -> id.equals(debit));

        assertFalse(missingDebit.debitReceiptFound());
        assertTrue(missingDebit.refundReceiptFound());
        assertTrue(missingRefund.debitReceiptFound());
        assertFalse(missingRefund.refundReceiptFound());
        assertFalse(com.platinum.core.recovery.RecoveryReceiptPolicy.canConfirmForgeRefund(
                missingDebit.lookupSupported(), missingDebit.lookupCompleted(),
                missingDebit.debitReceiptFound(), missingDebit.refundReceiptFound()));
        assertFalse(com.platinum.core.recovery.RecoveryReceiptPolicy.canConfirmForgeRefund(
                missingRefund.lookupSupported(), missingRefund.lookupCompleted(),
                missingRefund.debitReceiptFound(), missingRefund.refundReceiptFound()));
    }

    @Test
    void unsupportedOrFailedProviderLookupFailsClosedWithoutInventingEvidence() {
        TransactionId debit = TransactionId.deterministic("forge", "operation-3");
        TransactionId refund = ForgeTransactionService.refundTransactionId(debit);
        List<TransactionId> queried = new ArrayList<>();

        ForgeReceiptVerifier.Evidence unsupported =
                ForgeReceiptVerifier.inspect(false, debit, refund, id -> {
                    queried.add(id);
                    return true;
                });
        ForgeReceiptVerifier.Evidence failed =
                ForgeReceiptVerifier.inspect(true, debit, refund, id -> {
                    queried.add(id);
                    throw new IllegalStateException("provider unavailable");
                });

        assertFalse(unsupported.lookupCompleted());
        assertFalse(unsupported.debitReceiptFound());
        assertFalse(unsupported.refundReceiptFound());
        assertFalse(failed.lookupCompleted());
        assertFalse(failed.debitReceiptFound());
        assertFalse(failed.refundReceiptFound());
        assertEquals(List.of(debit), queried);
    }

    @Test
    void invalidLookupInputsFailClosed() {
        assertFalse(ForgeReceiptVerifier.inspect(true, null,
                TransactionId.deterministic("forge-refund", "missing"), id -> true).lookupCompleted());
        assertFalse(ForgeReceiptVerifier.inspect(true,
                TransactionId.deterministic("forge", "missing"), null, id -> true).lookupCompleted());
        assertFalse(ForgeReceiptVerifier.inspect(true,
                TransactionId.deterministic("forge", "missing"),
                TransactionId.deterministic("forge-refund", "missing"), null).lookupCompleted());
    }
}
