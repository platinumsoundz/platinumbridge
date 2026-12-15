package com.platinum.core.tombstone.recovery;

import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Immutable, idempotent receipt for one tombstone item delivery.
 *
 * <p>Identity is the caller-supplied {@code operationId} (one per retrieval
 * attempt, stable across retries). The payload itself is not stored here:
 * only its SHA-256 and byte length, so a retry can prove it is the same
 * delivery and a conflicting reuse of the operation id is detectable.
 * Payload bounds mirror the tombstone record bound (2 MiB).
 */
public final class RecoveryMailboxReceipt {

    public static final int MAX_PAYLOAD_BYTES = 2 * 1024 * 1024;
    private static final Pattern SHA_256 = Pattern.compile("[a-f0-9]{64}");

    private final UUID operationId;
    private final UUID tombstoneId;
    private final UUID ownerId;
    private final String payloadSha256;
    private final int payloadBytes;
    private final long createdAtMillis;
    private final RecoveryDeliveryState state;
    private final long stateChangedAtMillis;

    public RecoveryMailboxReceipt(UUID operationId, UUID tombstoneId, UUID ownerId,
                                  String payloadSha256, int payloadBytes,
                                  long createdAtMillis, RecoveryDeliveryState state,
                                  long stateChangedAtMillis) {
        this.operationId = Objects.requireNonNull(operationId, "operationId");
        this.tombstoneId = Objects.requireNonNull(tombstoneId, "tombstoneId");
        this.ownerId = Objects.requireNonNull(ownerId, "ownerId");
        if (payloadSha256 == null || !SHA_256.matcher(payloadSha256).matches()) {
            throw new IllegalArgumentException("payloadSha256 must be 64 lowercase hex chars");
        }
        if (payloadBytes < 0 || payloadBytes > MAX_PAYLOAD_BYTES) {
            throw new IllegalArgumentException("payloadBytes out of bounds: " + payloadBytes);
        }
        if (createdAtMillis < 0L) {
            throw new IllegalArgumentException("createdAtMillis must be >= 0");
        }
        if (stateChangedAtMillis < createdAtMillis) {
            throw new IllegalArgumentException("stateChangedAtMillis before createdAtMillis");
        }
        this.payloadSha256 = payloadSha256;
        this.payloadBytes = payloadBytes;
        this.createdAtMillis = createdAtMillis;
        this.state = Objects.requireNonNull(state, "state");
        this.stateChangedAtMillis = stateChangedAtMillis;
    }

    public static RecoveryMailboxReceipt pending(UUID operationId, UUID tombstoneId, UUID ownerId,
                                                 String payloadSha256, int payloadBytes,
                                                 long createdAtMillis) {
        return new RecoveryMailboxReceipt(operationId, tombstoneId, ownerId, payloadSha256,
                payloadBytes, createdAtMillis, RecoveryDeliveryState.PENDING, createdAtMillis);
    }

    /** Copy in a new state; identity, owner and payload fingerprint never change. */
    public RecoveryMailboxReceipt withState(RecoveryDeliveryState next, long nowMillis) {
        Objects.requireNonNull(next, "next");
        if (nowMillis < stateChangedAtMillis) {
            throw new IllegalArgumentException("state change clock moved backwards");
        }
        return new RecoveryMailboxReceipt(operationId, tombstoneId, ownerId, payloadSha256,
                payloadBytes, createdAtMillis, next, nowMillis);
    }

    /**
     * True when {@code other} is the same delivery retried: same operation,
     * tombstone, owner and payload fingerprint. State/timestamps may differ.
     */
    public boolean isSameDeliveryAs(RecoveryMailboxReceipt other) {
        return other != null
                && operationId.equals(other.operationId)
                && tombstoneId.equals(other.tombstoneId)
                && ownerId.equals(other.ownerId)
                && payloadSha256.equals(other.payloadSha256)
                && payloadBytes == other.payloadBytes;
    }

    public UUID operationId() { return operationId; }
    public UUID tombstoneId() { return tombstoneId; }
    public UUID ownerId() { return ownerId; }
    public String payloadSha256() { return payloadSha256; }
    public int payloadBytes() { return payloadBytes; }
    public long createdAtMillis() { return createdAtMillis; }
    public RecoveryDeliveryState state() { return state; }
    public long stateChangedAtMillis() { return stateChangedAtMillis; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof RecoveryMailboxReceipt other)) return false;
        return payloadBytes == other.payloadBytes
                && createdAtMillis == other.createdAtMillis
                && stateChangedAtMillis == other.stateChangedAtMillis
                && operationId.equals(other.operationId)
                && tombstoneId.equals(other.tombstoneId)
                && ownerId.equals(other.ownerId)
                && payloadSha256.equals(other.payloadSha256)
                && state == other.state;
    }

    @Override
    public int hashCode() {
        return Objects.hash(operationId, tombstoneId, ownerId, payloadSha256, payloadBytes,
                createdAtMillis, state, stateChangedAtMillis);
    }

    @Override
    public String toString() {
        return "RecoveryMailboxReceipt[op=" + operationId + ", tombstone=" + tombstoneId
                + ", state=" + state + ", payloadBytes=" + payloadBytes + "]";
    }
}
