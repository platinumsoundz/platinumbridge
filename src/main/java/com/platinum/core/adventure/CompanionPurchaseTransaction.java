package com.platinum.core.adventure;

import com.platinum.core.transaction.TransactionId;

import java.util.Objects;
import java.util.UUID;

/** Durable purchase workflow state for one in-game companion marketplace order. */
public record CompanionPurchaseTransaction(
        UUID purchaseId,
        UUID ownerId,
        String catalogueId,
        long price,
        String debitTransactionId,
        String refundTransactionId,
        State state,
        long createdAtEpochMillis,
        long updatedAtEpochMillis,
        long revision
) {
    public enum State {
        PREPARED,
        PAYMENT_COMMITTED,
        OWNERSHIP_COMMITTED,
        REFUND_REQUIRED,
        REFUNDED,
        REVIEW_REQUIRED,
        COMPLETE
    }

    public CompanionPurchaseTransaction {
        Objects.requireNonNull(purchaseId, "purchaseId");
        Objects.requireNonNull(ownerId, "ownerId");
        if (catalogueId == null || !catalogueId.matches("[a-z0-9][a-z0-9._/-]{0,63}")
                || catalogueId.contains("..") || catalogueId.endsWith("/")) {
            throw new IllegalArgumentException("Invalid companion purchase catalogue ID.");
        }
        if (price < 0L || price > 1_000_000_000L) {
            throw new IllegalArgumentException("Companion purchase price is outside the supported range.");
        }
        validateTransactionId(debitTransactionId, "debit");
        validateTransactionId(refundTransactionId, "refund");
        if (debitTransactionId.equals(refundTransactionId)) {
            throw new IllegalArgumentException("Debit and refund transaction IDs must differ.");
        }
        Objects.requireNonNull(state, "state");
        if (createdAtEpochMillis <= 0L || updatedAtEpochMillis < createdAtEpochMillis || revision < 0L) {
            throw new IllegalArgumentException("Invalid companion purchase timestamps or revision.");
        }
    }

    public static CompanionPurchaseTransaction prepared(UUID purchaseId, UUID ownerId,
                                                         String catalogueId, long price,
                                                         long nowEpochMillis) {
        String seed = purchaseId.toString();
        return new CompanionPurchaseTransaction(purchaseId, ownerId, catalogueId, price,
                TransactionId.deterministic("companion.debit", seed).toString(),
                TransactionId.deterministic("companion.refund", seed).toString(),
                State.PREPARED, nowEpochMillis, nowEpochMillis, 0L);
    }

    public CompanionPurchaseTransaction advance(State next, long nowEpochMillis) {
        Objects.requireNonNull(next, "next");
        if (nowEpochMillis < updatedAtEpochMillis) {
            throw new IllegalArgumentException("Companion purchase clock cannot move backwards.");
        }
        boolean allowed = switch (state) {
            case PREPARED -> next == State.PAYMENT_COMMITTED || next == State.REVIEW_REQUIRED;
            case PAYMENT_COMMITTED -> next == State.OWNERSHIP_COMMITTED
                    || next == State.REFUND_REQUIRED || next == State.REVIEW_REQUIRED;
            case OWNERSHIP_COMMITTED -> next == State.COMPLETE;
            case REFUND_REQUIRED -> next == State.REFUNDED || next == State.REVIEW_REQUIRED;
            case REFUNDED -> next == State.COMPLETE;
            case REVIEW_REQUIRED, COMPLETE -> false;
        };
        if (!allowed) throw new IllegalStateException("Illegal companion purchase transition: " + state + " -> " + next);
        return new CompanionPurchaseTransaction(purchaseId, ownerId, catalogueId, price,
                debitTransactionId, refundTransactionId, next,
                createdAtEpochMillis, nowEpochMillis, Math.addExact(revision, 1L));
    }

    private static void validateTransactionId(String raw, String label) {
        try {
            TransactionId parsed = TransactionId.parse(raw);
            if (!parsed.namespace().equals(label.equals("debit") ? "companion.debit" : "companion.refund")) {
                throw new IllegalArgumentException("Invalid companion purchase " + label + " transaction namespace.");
            }
        } catch (RuntimeException invalid) {
            throw new IllegalArgumentException("Invalid companion purchase " + label + " transaction ID.", invalid);
        }
    }
}
