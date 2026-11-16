package com.platinum.core.forge;

import com.platinum.core.transaction.TransactionId;

import java.util.Objects;

/**
 * Fail-closed adapter for checking the exact debit/refund receipts of a Forge
 * compensation record. This only reads provider evidence; it never issues money.
 */
public final class ForgeReceiptVerifier {
    @FunctionalInterface
    public interface Lookup {
        boolean hasProcessedTransaction(TransactionId transactionId);
    }

    public record Evidence(boolean lookupSupported, boolean lookupCompleted,
                           boolean debitReceiptFound, boolean refundReceiptFound) { }

    private ForgeReceiptVerifier() { }

    public static Evidence inspect(boolean supported, TransactionId debitId,
                                   TransactionId refundId, Lookup lookup) {
        if (!supported || debitId == null || refundId == null || lookup == null) {
            return new Evidence(supported, false, false, false);
        }
        try {
            boolean debit = lookup.hasProcessedTransaction(debitId);
            boolean refund = lookup.hasProcessedTransaction(refundId);
            return new Evidence(true, true, debit, refund);
        } catch (RuntimeException failure) {
            return new Evidence(true, false, false, false);
        }
    }
}
