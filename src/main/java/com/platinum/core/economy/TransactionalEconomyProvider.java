package com.platinum.core.economy;

import java.math.BigDecimal;
import java.util.UUID;

/** Optional provider capability for atomic, durable, idempotent transactions. */
public interface TransactionalEconomyProvider extends EconomyProvider {
    EconomyTransactionOutcome transact(UUID accountId, BigDecimal amount, String transactionId, boolean deposit);

    /** Returns true when a durable provider has already committed this transaction ID. */
    default boolean hasProcessedTransaction(String transactionId) { return false; }
}
