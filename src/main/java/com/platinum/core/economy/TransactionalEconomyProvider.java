package com.platinum.core.economy;

import java.math.BigDecimal;
import java.util.UUID;

/** Optional provider capability for atomic, durable, idempotent transactions. */
public interface TransactionalEconomyProvider extends EconomyProvider {
    EconomyTransactionOutcome transact(UUID accountId, BigDecimal amount, String transactionId, boolean deposit);

    /** Whether this provider can commit atomic multi-account transfers. */
    default boolean supportsAtomicTransfers() { return false; }

    /** Whether exact transfer receipts survive restart and can be queried durably. */
    default boolean supportsDurableTransferReceipts() { return false; }

    /** Returns true when a durable provider has already committed this transaction ID. */
    default boolean hasProcessedTransaction(String transactionId) { return false; }

    /**
     * Moves money between accounts in one durable journal record. A fee account
     * is optional; when supplied, the fee is credited in the same atomic commit.
     */
    default EconomyTransferOutcome transfer(UUID sender, UUID recipient, BigDecimal amount,
                                             BigDecimal fee, UUID feeAccount, String transactionId) {
        throw new UnsupportedOperationException("This economy provider does not support atomic transfers.");
    }

    /** Confirms that a durable transaction ID represents these exact transfer details. */
    default boolean hasProcessedTransfer(UUID sender, UUID recipient, BigDecimal amount,
                                         BigDecimal fee, UUID feeAccount, String transactionId) {
        return false;
    }
}
