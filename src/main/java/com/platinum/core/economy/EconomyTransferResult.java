package com.platinum.core.economy;

import java.math.BigDecimal;

/** Public result for an atomic two/three-account economy transfer. */
public record EconomyTransferResult(Status status, String transactionId, String providerId,
                                    BigDecimal amount, BigDecimal fee,
                                    BigDecimal senderBalanceAfter, BigDecimal recipientBalanceAfter,
                                    BigDecimal feeBalanceAfter, String message) {
    public enum Status {
        SUCCESS, INVALID_AMOUNT, INVALID_ACCOUNT, NO_PROVIDER,
        DUPLICATE_TRANSACTION, INSUFFICIENT_FUNDS, PROVIDER_ERROR
    }
    public boolean successful() { return status == Status.SUCCESS; }
}
