package com.platinum.core.economy;

import java.math.BigDecimal;
import java.util.UUID;

/** Player-facing view of an immutable journal entry; sequence is newest-first journal order. */
public record EconomyReceipt(long sequence, String transactionId, Direction direction,
                             BigDecimal amount, BigDecimal fee, UUID counterparty,
                             BigDecimal balanceBefore, BigDecimal balanceAfter) {
    public enum Direction { DEPOSIT, WITHDRAWAL, SENT, RECEIVED, FEE_CREDIT }
}
