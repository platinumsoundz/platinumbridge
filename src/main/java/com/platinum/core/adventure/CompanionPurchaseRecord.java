package com.platinum.core.adventure;

import java.util.Objects;
import java.util.UUID;

/** Durable, owner-bound state for one in-game companion purchase. */
public record CompanionPurchaseRecord(
        UUID purchaseId,
        UUID ownerId,
        String catalogueId,
        long price,
        String providerId,
        String debitTransactionId,
        String refundTransactionId,
        Status status,
        long updatedAtMillis
) {
    public enum Status { PREPARED, DEBITED, GRANTED, REFUNDED, ABORTED, REVIEW_REQUIRED }

    public CompanionPurchaseRecord {
        Objects.requireNonNull(purchaseId, "purchaseId");
        Objects.requireNonNull(ownerId, "ownerId");
        if (catalogueId == null || !catalogueId.matches("[a-z0-9][a-z0-9._/-]{0,63}")
                || catalogueId.contains("..") || catalogueId.endsWith("/")) {
            throw new IllegalArgumentException("Invalid companion catalogue ID.");
        }
        if (price < 1L) throw new IllegalArgumentException("Marketplace purchase price must be at least one currency unit.");
        if (providerId == null || !providerId.matches("[a-z0-9][a-z0-9._-]{0,63}")) {
            throw new IllegalArgumentException("Invalid economy provider ID.");
        }
        if (debitTransactionId == null || !debitTransactionId.matches("companionbuy:[a-z0-9-]{36}")) {
            throw new IllegalArgumentException("Invalid companion debit transaction ID.");
        }
        if (refundTransactionId == null || !refundTransactionId.matches("companionrefund:[a-z0-9-]{36}")) {
            throw new IllegalArgumentException("Invalid companion refund transaction ID.");
        }
        Objects.requireNonNull(status, "status");
        if (updatedAtMillis < 1L) throw new IllegalArgumentException("Purchase timestamp must be positive.");
    }

    public CompanionPurchaseRecord transition(Status next, long timestamp) {
        Objects.requireNonNull(next, "next");
        if (timestamp < updatedAtMillis) throw new IllegalArgumentException("Purchase time cannot move backwards.");
        boolean allowed = switch (status) {
            case PREPARED -> next == Status.DEBITED || next == Status.ABORTED || next == Status.REVIEW_REQUIRED;
            case DEBITED -> next == Status.GRANTED || next == Status.REFUNDED || next == Status.REVIEW_REQUIRED;
            case REVIEW_REQUIRED -> next == Status.GRANTED || next == Status.REFUNDED || next == Status.ABORTED;
            case GRANTED, REFUNDED, ABORTED -> false;
        };
        if (!allowed && next != status) {
            throw new IllegalStateException("Illegal companion purchase transition: " + status + " -> " + next);
        }
        return new CompanionPurchaseRecord(purchaseId, ownerId, catalogueId, price, providerId,
                debitTransactionId, refundTransactionId, next, timestamp);
    }

    public boolean terminal() {
        return status == Status.GRANTED || status == Status.REFUNDED || status == Status.ABORTED;
    }
}
