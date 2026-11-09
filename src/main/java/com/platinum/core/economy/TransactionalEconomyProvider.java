package com.platinum.core.economy;

import java.math.BigDecimal;
import java.util.UUID;

/** Optional provider capability for atomic, durable, idempotent transactions. */
public interface TransactionalEconomyProvider extends EconomyProvider {
    EconomyTransactionOutcome transact(UUID accountId, BigDecimal amount, String transactionId, boolean deposit);
}
