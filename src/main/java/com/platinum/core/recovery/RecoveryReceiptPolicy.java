package com.platinum.core.recovery;

/**
 * Fail-closed evidence gates for staff reconciliation. These predicates only
 * authorize a journal status transition after the service has completed exact
 * provider receipt lookups; they never execute a transfer or refund.
 */
public final class RecoveryReceiptPolicy {
    private RecoveryReceiptPolicy() { }

    public static boolean canConfirmForgeRefund(boolean lookupSupported,
                                                boolean lookupCompleted,
                                                boolean debitReceiptFound,
                                                boolean refundReceiptFound) {
        return lookupSupported && lookupCompleted && debitReceiptFound && refundReceiptFound;
    }

    public static boolean canConfirmGuildBankCommit(boolean lookupSupported,
                                                    boolean lookupCompleted,
                                                    boolean transferReceiptFound) {
        return lookupSupported && lookupCompleted && transferReceiptFound;
    }
}
