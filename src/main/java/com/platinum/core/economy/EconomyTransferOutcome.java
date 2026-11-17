package com.platinum.core.economy;

import java.math.BigDecimal;

/** Outcome of one durable, atomic multi-account money movement. */
public record EconomyTransferOutcome(Status status, BigDecimal senderBalanceAfter,
                                    BigDecimal recipientBalanceAfter, BigDecimal feeBalanceAfter) {
    public enum Status { APPLIED, DUPLICATE, INSUFFICIENT_FUNDS }
}
