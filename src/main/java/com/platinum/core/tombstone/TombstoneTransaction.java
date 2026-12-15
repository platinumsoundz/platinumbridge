package com.platinum.core.tombstone;

import java.util.Objects;
import java.util.UUID;

/**
 * Durable marker for a tombstone create/retrieve operation.
 *
 * <p>The phase deliberately records ambiguity instead of guessing after a
 * crash. In particular, a retrieval interrupted after delivery may never be
 * replayed automatically.</p>
 */
public final class TombstoneTransaction {
    public enum Kind { CREATE, RETRIEVE }
    public enum Phase {
        PREPARED,
        DATA_COMMITTED,
        SOURCE_CLEANUP_REQUIRED,
        DELIVERY_REVIEW_REQUIRED,
        COMPLETE
    }

    private final UUID transactionId;
    private final UUID tombstoneId;
    private final UUID ownerId;
    private final Kind kind;
    private final Phase phase;
    private final long createdAtEpochMillis;
    private final long updatedAtEpochMillis;
    private final long revision;

    public TombstoneTransaction(UUID transactionId, UUID tombstoneId, UUID ownerId,
                                Kind kind, Phase phase, long createdAtEpochMillis,
                                long updatedAtEpochMillis, long revision) {
        this.transactionId = Objects.requireNonNull(transactionId, "transactionId");
        this.tombstoneId = Objects.requireNonNull(tombstoneId, "tombstoneId");
        this.ownerId = Objects.requireNonNull(ownerId, "ownerId");
        this.kind = Objects.requireNonNull(kind, "kind");
        this.phase = Objects.requireNonNull(phase, "phase");
        if (createdAtEpochMillis <= 0L || updatedAtEpochMillis < createdAtEpochMillis) {
            throw new IllegalArgumentException("Invalid transaction timestamps.");
        }
        if (revision < 0L) throw new IllegalArgumentException("Revision cannot be negative.");
        this.createdAtEpochMillis = createdAtEpochMillis;
        this.updatedAtEpochMillis = updatedAtEpochMillis;
        this.revision = revision;
        validatePhase(kind, phase);
    }

    public static TombstoneTransaction begin(UUID tombstoneId, UUID ownerId, Kind kind, long now) {
        return new TombstoneTransaction(UUID.randomUUID(), tombstoneId, ownerId,
                kind, Phase.PREPARED, now, now, 0L);
    }

    public TombstoneTransaction advance(Phase next, long now) {
        Objects.requireNonNull(next, "next");
        if (now < updatedAtEpochMillis) throw new IllegalArgumentException("Transaction time cannot move backwards.");
        boolean allowed = switch (kind) {
            case CREATE -> (phase == Phase.PREPARED && next == Phase.DATA_COMMITTED)
                    || (phase == Phase.DATA_COMMITTED && next == Phase.SOURCE_CLEANUP_REQUIRED)
                    || (phase == Phase.SOURCE_CLEANUP_REQUIRED && next == Phase.COMPLETE);
            case RETRIEVE -> (phase == Phase.PREPARED && next == Phase.DATA_COMMITTED)
                    || (phase == Phase.PREPARED && next == Phase.DELIVERY_REVIEW_REQUIRED)
                    || (phase == Phase.DATA_COMMITTED && next == Phase.COMPLETE);
        };
        if (!allowed) throw new IllegalStateException("Illegal " + kind + " transition: " + phase + " -> " + next);
        return new TombstoneTransaction(transactionId, tombstoneId, ownerId, kind, next,
                createdAtEpochMillis, now, revision + 1L);
    }

    private static void validatePhase(Kind kind, Phase phase) {
        if (kind == Kind.CREATE && phase == Phase.DELIVERY_REVIEW_REQUIRED) {
            throw new IllegalArgumentException("Create transaction cannot enter retrieval review.");
        }
        if (kind == Kind.RETRIEVE && phase == Phase.SOURCE_CLEANUP_REQUIRED) {
            throw new IllegalArgumentException("Retrieve transaction cannot enter create cleanup.");
        }
    }

    public UUID transactionId() { return transactionId; }
    public UUID tombstoneId() { return tombstoneId; }
    public UUID ownerId() { return ownerId; }
    public Kind kind() { return kind; }
    public Phase phase() { return phase; }
    public long createdAtEpochMillis() { return createdAtEpochMillis; }
    public long updatedAtEpochMillis() { return updatedAtEpochMillis; }
    public long revision() { return revision; }
}
