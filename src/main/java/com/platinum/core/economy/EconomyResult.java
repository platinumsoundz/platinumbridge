package com.platinum.core.economy;

import java.math.BigDecimal;

public record EconomyResult(
        Status status,
        String transactionId,
        String providerId,
        BigDecimal amount,
        BigDecimal balanceAfter,
        String message
) {
    public enum Status {
        SUCCESS,
        INVALID_AMOUNT,
        INVALID_ACCOUNT,
        NO_PROVIDER,
        DUPLICATE_TRANSACTION,
        INSUFFICIENT_FUNDS,
        PROVIDER_REJECTED,
        PROVIDER_ERROR
    }

    public boolean successful() {
        return status == Status.SUCCESS;
    }
}
