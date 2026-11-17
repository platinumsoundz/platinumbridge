package com.platinum.core.economy;

import java.math.BigDecimal;

/** Result returned by a provider that commits balance and transaction ID together. */
public record EconomyTransactionOutcome(Status status, BigDecimal balanceAfter) {
    public enum Status {
        APPLIED,
        DUPLICATE,
        INSUFFICIENT_FUNDS
    }
}
