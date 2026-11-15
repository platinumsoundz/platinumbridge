package com.platinum.core.economy;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;

class TransactionalEconomyProviderCapabilityTest {

    @Test
    void optionalTransferCapabilitiesDefaultToUnsupported() {
        TransactionalEconomyProvider provider = new TransactionalEconomyProvider() {
            @Override public String id() { return "minimal"; }
            @Override public BigDecimal balance(UUID accountId) { return BigDecimal.ZERO; }
            @Override public boolean deposit(UUID accountId, BigDecimal amount, String reason) { return true; }
            @Override public boolean withdraw(UUID accountId, BigDecimal amount, String reason) { return true; }
            @Override public EconomyTransactionOutcome transact(
                    UUID accountId, BigDecimal amount, String transactionId, boolean deposit) {
                return null;
            }
        };

        assertFalse(provider.supportsAtomicTransfers());
        assertFalse(provider.supportsDurableTransferReceipts());
    }
}
