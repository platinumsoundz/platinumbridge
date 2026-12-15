package com.platinum.core.trade.escrow;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Append-only, checksum-chained journal of trade-escrow phases, mirroring
 * the tombstone recovery journal pattern.
 *
 * <p>The journal is written <em>before</em> acting: ESCROW_PERSISTED proves
 * the escrow was durable before items left inventories, COMMIT_INTENT /
 * RETURN_INTENT prove which outcome was chosen before any hand-off, and
 * DELIVERED / RETURNED record each confirmed hand-off. Replay re-derives
 * per-trade phase state and fails closed on gaps, reordering, checksum
 * mismatch, backwards clock or illegal phase order (for example a commit
 * intent without both sides confirming the current offer version), so a
 * tampered or truncated journal routes to human review instead of being
 * trusted for a replay that could duplicate items.
 *
 * <p>In-memory chain rules only; file persistence belongs to an adapter in
 * the full tree. Pure Java, no Bukkit/Paper types, no 5 Sleeves coupling.
 */
public final class TradeEscrowJournal {

    public static final int MAX_ENTRIES = 100_000;
    public static final String GENESIS_CHECKSUM = "0".repeat(64);

    public enum Phase {
        ESCROW_PERSISTED,
        OFFER_CHANGED,
        CONFIRMED,
        COMMIT_INTENT,
        DELIVERED,
        RETURN_INTENT,
        RETURNED,
        REVIEW_FLAGGED
    }

    /**
     * One immutable entry. {@code side} is non-null exactly for CONFIRMED,
     * DELIVERED and RETURNED; {@code offerVersion} is the version the phase
     * refers to (for OFFER_CHANGED, the new version).
     */
    public record Entry(long sequence, UUID tradeId, Phase phase,
                        TradeEscrowRules.Side side, long offerVersion,
                        long atMillis, String previousChecksum, String checksum) {
        public Entry {
            Objects.requireNonNull(tradeId, "tradeId");
            Objects.requireNonNull(phase, "phase");
            Objects.requireNonNull(previousChecksum, "previousChecksum");
            Objects.requireNonNull(checksum, "checksum");
            if (sequence < 1L || offerVersion < 1L || atMillis < 0L) {
                throw new IllegalArgumentException("entry fields out of bounds");
            }
            boolean sidePhase = phase == Phase.CONFIRMED
                    || phase == Phase.DELIVERED || phase == Phase.RETURNED;
            if (sidePhase != (side != null)) {
                throw new IllegalArgumentException("side presence does not match phase");
            }
        }
    }

    /** Derived per-trade state used to validate the next phase. */
    private static final class TradeState {
        long currentVersion = 1L;
        final EnumSet<TradeEscrowRules.Side> confirmed =
                EnumSet.noneOf(TradeEscrowRules.Side.class);
        final EnumSet<TradeEscrowRules.Side> delivered =
                EnumSet.noneOf(TradeEscrowRules.Side.class);
        final EnumSet<TradeEscrowRules.Side> returned =
                EnumSet.noneOf(TradeEscrowRules.Side.class);
        boolean commitIntent;
        boolean returnIntent;
        boolean review;
    }

    private final List<Entry> entries = new ArrayList<>();
    private final Map<UUID, TradeState> trades = new HashMap<>();
    private long lastAtMillis = 0L;

    /** Rebuild from persisted entries, verifying chain and phase order. */
    public static TradeEscrowJournal restore(List<Entry> persisted) {
        Objects.requireNonNull(persisted, "persisted");
        if (persisted.size() > MAX_ENTRIES) {
            throw new IllegalArgumentException("journal exceeds bound");
        }
        TradeEscrowJournal journal = new TradeEscrowJournal();
        String previous = GENESIS_CHECKSUM;
        long expectedSequence = 1L;
        for (Entry entry : persisted) {
            Objects.requireNonNull(entry, "entry");
            if (entry.sequence() != expectedSequence
                    || !entry.previousChecksum().equals(previous)
                    || !entry.checksum().equals(checksumOf(entry.sequence(), entry.tradeId(),
                            entry.phase(), entry.side(), entry.offerVersion(),
                            entry.atMillis(), entry.previousChecksum()))) {
                throw new IllegalArgumentException(
                        "journal chain broken at sequence " + entry.sequence());
            }
            journal.applyValidated(entry);
            journal.entries.add(entry);
            previous = entry.checksum();
            expectedSequence++;
        }
        return journal;
    }

    /** Append one phase; illegal phase order is rejected before anything is added. */
    public synchronized Entry append(UUID tradeId, Phase phase,
                                     TradeEscrowRules.Side side, long offerVersion,
                                     long atMillis) {
        Objects.requireNonNull(tradeId, "tradeId");
        Objects.requireNonNull(phase, "phase");
        if (entries.size() >= MAX_ENTRIES) {
            throw new IllegalStateException("journal is full; rotation is an operator decision");
        }
        if (atMillis < lastAtMillis) {
            throw new IllegalArgumentException("journal clock moved backwards");
        }
        long sequence = entries.size() + 1L;
        String previous = entries.isEmpty()
                ? GENESIS_CHECKSUM : entries.get(entries.size() - 1).checksum();
        Entry entry = new Entry(sequence, tradeId, phase, side, offerVersion, atMillis,
                previous, checksumOf(sequence, tradeId, phase, side, offerVersion,
                        atMillis, previous));
        applyValidated(entry);
        entries.add(entry);
        return entry;
    }

    private void applyValidated(Entry entry) {
        if (entry.atMillis() < lastAtMillis) {
            throw new IllegalArgumentException("journal clock moved backwards");
        }
        TradeState state = trades.get(entry.tradeId());
        switch (entry.phase()) {
            case ESCROW_PERSISTED -> {
                if (state != null || entry.offerVersion() != 1L) {
                    throw new IllegalArgumentException("duplicate or non-initial escrow deposit");
                }
                trades.put(entry.tradeId(), new TradeState());
            }
            case OFFER_CHANGED -> {
                requireTrading(state, entry);
                if (entry.offerVersion() != state.currentVersion + 1L) {
                    throw new IllegalArgumentException("offer version must increase by one");
                }
                state.currentVersion = entry.offerVersion();
                state.confirmed.clear();
            }
            case CONFIRMED -> {
                requireTrading(state, entry);
                if (entry.offerVersion() != state.currentVersion) {
                    throw new IllegalArgumentException("confirmation for stale offer version");
                }
                state.confirmed.add(entry.side());
            }
            case COMMIT_INTENT -> {
                requireTrading(state, entry);
                if (entry.offerVersion() != state.currentVersion
                        || state.confirmed.size() != 2) {
                    throw new IllegalArgumentException(
                            "commit intent requires both sides confirming the current version");
                }
                state.commitIntent = true;
            }
            case DELIVERED -> {
                if (state == null || !state.commitIntent || state.review
                        || entry.offerVersion() != state.currentVersion
                        || !state.delivered.add(entry.side())) {
                    throw new IllegalArgumentException("illegal or duplicate delivery");
                }
            }
            case RETURN_INTENT -> {
                requireTrading(state, entry);
                if (entry.offerVersion() != state.currentVersion) {
                    throw new IllegalArgumentException("return intent for stale offer version");
                }
                state.returnIntent = true;
            }
            case RETURNED -> {
                if (state == null || !state.returnIntent || state.review
                        || entry.offerVersion() != state.currentVersion
                        || !state.returned.add(entry.side())) {
                    throw new IllegalArgumentException("illegal or duplicate return");
                }
            }
            case REVIEW_FLAGGED -> {
                if (state == null || state.review || isComplete(state)) {
                    throw new IllegalArgumentException("review flag for unknown/complete trade");
                }
                state.review = true;
            }
        }
        lastAtMillis = entry.atMillis();
    }

    private static void requireTrading(TradeState state, Entry entry) {
        if (state == null || state.commitIntent || state.returnIntent || state.review) {
            throw new IllegalArgumentException(
                    entry.phase() + " outside open trading for " + entry.tradeId());
        }
    }

    private static boolean isComplete(TradeState state) {
        return state.delivered.size() == 2 || state.returned.size() == 2;
    }

    public synchronized List<Entry> entries() {
        return List.copyOf(entries);
    }

    public synchronized long lastAtMillis() {
        return lastAtMillis;
    }

    /** True when the journal proves this trade reached a terminal outcome. */
    public synchronized boolean isComplete(UUID tradeId) {
        TradeState state = trades.get(tradeId);
        return state != null && isComplete(state);
    }

    static String checksumOf(long sequence, UUID tradeId, Phase phase,
                             TradeEscrowRules.Side side, long offerVersion,
                             long atMillis, String previousChecksum) {
        String canonical = "PB-TESC-JRNL/1|" + sequence + "|" + tradeId + "|" + phase
                + "|" + (side == null ? "-" : side.name()) + "|" + offerVersion
                + "|" + atMillis + "|" + previousChecksum;
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(
                    digest.digest(canonical.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 unavailable", impossible);
        }
    }
}
