package com.platinum.core.tombstone.recovery;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Append-only, checksum-chained journal of recovery-mailbox events.
 *
 * <p>Standalone PlatinumBridge model: pure Java, no Bukkit/Paper types and
 * no 5 Sleeves coupling. The journal is the evidence trail the coordinator
 * writes <em>before</em> acting: a DEPOSIT entry proves the PENDING receipt
 * was persisted before any item moved, and each TRANSITION entry proves the
 * order states changed in. On restart, {@link #replay(List)} re-derives the
 * last known state per operation and fails closed on any gap, reordering,
 * illegal transition or checksum mismatch, so a tampered or truncated
 * journal routes to human review instead of being trusted for a replay
 * that could duplicate items.
 *
 * <p>Persistence (file/DB append, fsync policy, rotation) belongs to an
 * adapter in the full tree; this class owns only the in-memory chain rules
 * so they can be unit-tested without a server.
 */
public final class RecoveryJournal {

    /** Hard bound so a runaway caller cannot grow the journal without limit. */
    public static final int MAX_ENTRIES = 100_000;
    /** Checksum predecessor of the first entry. */
    public static final String GENESIS_CHECKSUM = "0".repeat(64);

    public enum Kind {
        /** A new PENDING receipt was persisted for an operation. */
        DEPOSIT,
        /** A receipt changed state via a legal transition. */
        TRANSITION
    }

    /**
     * One immutable journal entry. {@code fromState} is null exactly for
     * DEPOSIT entries; {@code toState} is PENDING for DEPOSIT.
     */
    public record Entry(long sequence, Kind kind, UUID operationId,
                        RecoveryDeliveryState fromState,
                        RecoveryDeliveryState toState, long atMillis,
                        String previousChecksum, String checksum) {
        public Entry {
            Objects.requireNonNull(kind, "kind");
            Objects.requireNonNull(operationId, "operationId");
            Objects.requireNonNull(toState, "toState");
            Objects.requireNonNull(previousChecksum, "previousChecksum");
            Objects.requireNonNull(checksum, "checksum");
            if (sequence < 1L) {
                throw new IllegalArgumentException("sequence must be >= 1");
            }
            if (atMillis < 0L) {
                throw new IllegalArgumentException("atMillis must be >= 0");
            }
            if (kind == Kind.DEPOSIT
                    && (fromState != null || toState != RecoveryDeliveryState.PENDING)) {
                throw new IllegalArgumentException("DEPOSIT must enter as PENDING");
            }
            if (kind == Kind.TRANSITION && fromState == null) {
                throw new IllegalArgumentException("TRANSITION needs a fromState");
            }
        }
    }

    private final List<Entry> entries = new ArrayList<>();
    private final Map<UUID, RecoveryDeliveryState> lastStateByOperation = new HashMap<>();
    private long lastAtMillis = 0L;

    /** Rebuild a journal from persisted entries, verifying the whole chain. */
    public static RecoveryJournal restore(List<Entry> persisted) {
        RecoveryJournal journal = new RecoveryJournal();
        Map<UUID, RecoveryDeliveryState> replayed = replay(persisted);
        journal.entries.addAll(persisted);
        journal.lastStateByOperation.putAll(replayed);
        if (!persisted.isEmpty()) {
            journal.lastAtMillis = persisted.get(persisted.size() - 1).atMillis();
        }
        return journal;
    }

    /** Record that a PENDING receipt was persisted. Duplicate deposits reject. */
    public Entry appendDeposit(UUID operationId, long atMillis) {
        Objects.requireNonNull(operationId, "operationId");
        if (lastStateByOperation.containsKey(operationId)) {
            throw new IllegalStateException("operation already journalled: " + operationId);
        }
        return append(Kind.DEPOSIT, operationId, null,
                RecoveryDeliveryState.PENDING, atMillis);
    }

    /**
     * Record a state change. The from-state is derived from the journal
     * itself (never trusted from the caller) and the transition must be
     * legal under {@link RecoveryDeliveryRules#mayTransition}.
     */
    public Entry appendTransition(UUID operationId, RecoveryDeliveryState toState,
                                  long atMillis) {
        Objects.requireNonNull(operationId, "operationId");
        Objects.requireNonNull(toState, "toState");
        RecoveryDeliveryState fromState = lastStateByOperation.get(operationId);
        if (fromState == null) {
            throw new IllegalStateException("unknown operation: " + operationId);
        }
        if (!RecoveryDeliveryRules.mayTransition(fromState, toState)) {
            throw new IllegalStateException(
                    "illegal transition " + fromState + " -> " + toState);
        }
        return append(Kind.TRANSITION, operationId, fromState, toState, atMillis);
    }

    private Entry append(Kind kind, UUID operationId,
                         RecoveryDeliveryState fromState,
                         RecoveryDeliveryState toState, long atMillis) {
        if (entries.size() >= MAX_ENTRIES) {
            throw new IllegalStateException("journal is full (" + MAX_ENTRIES + " entries)");
        }
        if (atMillis < lastAtMillis) {
            throw new IllegalArgumentException("journal clock moved backwards");
        }
        long sequence = entries.size() + 1L;
        String previousChecksum = entries.isEmpty()
                ? GENESIS_CHECKSUM
                : entries.get(entries.size() - 1).checksum();
        String checksum = checksum(sequence, kind, operationId, fromState,
                toState, atMillis, previousChecksum);
        Entry entry = new Entry(sequence, kind, operationId, fromState,
                toState, atMillis, previousChecksum, checksum);
        entries.add(entry);
        lastStateByOperation.put(operationId, toState);
        lastAtMillis = atMillis;
        return entry;
    }

    /** Unmodifiable view in append order; safe to hand to a persistence adapter. */
    public List<Entry> entries() {
        return Collections.unmodifiableList(entries);
    }

    /** Last journalled state for an operation, or null if never journalled. */
    public RecoveryDeliveryState lastState(UUID operationId) {
        return operationId == null ? null : lastStateByOperation.get(operationId);
    }

    /** Timestamp of the newest entry, or 0 when empty. Appends must
     *  not use an earlier clock (see append rules). */
    public long lastAtMillis() {
        return lastAtMillis;
    }

    /**
     * Verify a persisted journal and re-derive last state per operation.
     * Fails closed (IllegalArgumentException) on: null/oversize input,
     * sequence gaps or reordering, broken checksum chain, checksum
     * mismatch, backwards clock, duplicate deposit, transition for an
     * unknown operation, a from-state that disagrees with the replayed
     * state, or an illegal transition.
     */
    public static Map<UUID, RecoveryDeliveryState> replay(List<Entry> persisted) {
        if (persisted == null) {
            throw new IllegalArgumentException("persisted journal is null");
        }
        if (persisted.size() > MAX_ENTRIES) {
            throw new IllegalArgumentException("journal exceeds " + MAX_ENTRIES + " entries");
        }
        Map<UUID, RecoveryDeliveryState> states = new HashMap<>();
        String previousChecksum = GENESIS_CHECKSUM;
        long lastAtMillis = 0L;
        long expectedSequence = 1L;
        for (Entry entry : persisted) {
            if (entry == null) {
                throw new IllegalArgumentException("null journal entry");
            }
            if (entry.sequence() != expectedSequence) {
                throw new IllegalArgumentException(
                        "sequence gap at " + entry.sequence() + ", expected " + expectedSequence);
            }
            if (!previousChecksum.equals(entry.previousChecksum())) {
                throw new IllegalArgumentException(
                        "checksum chain broken at sequence " + entry.sequence());
            }
            String recomputed = checksum(entry.sequence(), entry.kind(),
                    entry.operationId(), entry.fromState(), entry.toState(),
                    entry.atMillis(), entry.previousChecksum());
            if (!recomputed.equals(entry.checksum())) {
                throw new IllegalArgumentException(
                        "checksum mismatch at sequence " + entry.sequence());
            }
            if (entry.atMillis() < lastAtMillis) {
                throw new IllegalArgumentException(
                        "journal clock moved backwards at sequence " + entry.sequence());
            }
            if (entry.kind() == Kind.DEPOSIT) {
                if (states.putIfAbsent(entry.operationId(), entry.toState()) != null) {
                    throw new IllegalArgumentException(
                            "duplicate deposit for " + entry.operationId());
                }
            } else {
                RecoveryDeliveryState current = states.get(entry.operationId());
                if (current == null) {
                    throw new IllegalArgumentException(
                            "transition for unknown operation " + entry.operationId());
                }
                if (current != entry.fromState()) {
                    throw new IllegalArgumentException(
                            "from-state disagrees with replay at sequence " + entry.sequence());
                }
                if (!RecoveryDeliveryRules.mayTransition(current, entry.toState())) {
                    throw new IllegalArgumentException(
                            "illegal transition at sequence " + entry.sequence());
                }
                states.put(entry.operationId(), entry.toState());
            }
            previousChecksum = entry.checksum();
            lastAtMillis = entry.atMillis();
            expectedSequence++;
        }
        return Collections.unmodifiableMap(states);
    }

    static String checksum(long sequence, Kind kind, UUID operationId,
                           RecoveryDeliveryState fromState,
                           RecoveryDeliveryState toState, long atMillis,
                           String previousChecksum) {
        String canonical = "PB-JRNL/1|" + sequence + "|" + kind + "|" + operationId
                + "|" + (fromState == null ? "-" : fromState.name())
                + "|" + toState.name() + "|" + atMillis + "|" + previousChecksum;
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(canonical.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                hex.append(Character.forDigit((b >> 4) & 0xF, 16));
                hex.append(Character.forDigit(b & 0xF, 16));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            // SHA-256 is guaranteed on every Java runtime; never degrade to
            // an unchecksummed journal.
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
