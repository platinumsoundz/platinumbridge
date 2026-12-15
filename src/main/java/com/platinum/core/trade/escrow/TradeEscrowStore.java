package com.platinum.core.trade.escrow;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * File-backed persistence adapter for trade escrow records: the wiring
 * between {@link TradeEscrowRules} (decisions), {@link TradeEscrowCodec}
 * (PB-TESC/1 record format) and disk. Pure Java I/O, no Bukkit/Paper
 * types and no 5 Sleeves coupling; the trade GUI / inventory hand-off
 * adapter builds on top without this class knowing about it. Trading
 * stays disabled for public use until full-tree acceptance.
 *
 * <p>Safety contract, mirroring the recovery-mailbox receipt store:
 * <ul>
 *   <li>Every mutation is persisted (temp file, forced to disk,
 *       re-validated, atomic replace, previous valid file kept as
 *       {@code .bak}) <em>before</em> it is reported as done. If the
 *       write fails, the in-memory change is rolled back, so memory
 *       never claims an escrow state the disk does not know about —
 *       {@link TradeEscrowRules#mayRemoveFromInventory} may only be
 *       consulted after {@link #insert} returns.</li>
 *   <li>Loading fails closed: a corrupt primary falls back to a valid
 *       backup; if both are corrupt, construction throws instead of
 *       starting empty and overwriting the evidence.</li>
 *   <li>Updates cannot rewrite history: same trade, players and
 *       creation time; offer version and update time never go
 *       backwards; state moves only along OPEN -&gt; COMMITTING /
 *       RETURNING -&gt; terminal (or REVIEW_REQUIRED from any
 *       non-terminal state); a terminal record is immutable.</li>
 *   <li>Bounded: at most {@link #MAX_ESCROWS} records and an 8 MiB
 *       file; a full store rejects new escrows rather than evicting
 *       undelivered offers.</li>
 * </ul>
 *
 * <p>All public methods are synchronized; callers must still keep
 * file I/O off the server tick thread (module lifecycle owns that).
 * The phase journal ({@link TradeEscrowJournal}) persistence adapter
 * is separate future work; this store persists records only.
 */
public final class TradeEscrowStore {

    public static final int MAX_ESCROWS = 10_000;
    private static final long MAX_FILE_BYTES = 8L * 1024L * 1024L;

    /** Outcome of presenting a record to {@link #insert} / {@link #update}. */
    public enum WriteResult {
        APPLIED,
        /** Identical record already stored; nothing written. */
        IDEMPOTENT_RETRY,
        NOT_FOUND,
        /** Would rewrite history (identity, version, time, state, terminal). */
        CONFLICT_REJECT
    }

    private final Path file;
    private final int maxEscrows;
    private final Map<UUID, TradeEscrowRecord> records = new LinkedHashMap<>();
    private final boolean recoveredFromBackup;

    public TradeEscrowStore(Path file) throws IOException {
        this(file, MAX_ESCROWS);
    }

    TradeEscrowStore(Path file, int maxEscrows) throws IOException {
        this.file = Objects.requireNonNull(file, "file").toAbsolutePath().normalize();
        if (maxEscrows < 1) {
            throw new IllegalArgumentException("maxEscrows must be >= 1");
        }
        this.maxEscrows = maxEscrows;
        boolean recovered = false;
        if (Files.exists(this.file, LinkOption.NOFOLLOW_LINKS)) {
            try {
                loadInto(this.file);
            } catch (IOException primaryFailure) {
                Path backup = backupPath();
                if (!Files.exists(backup, LinkOption.NOFOLLOW_LINKS)) {
                    throw primaryFailure;
                }
                records.clear();
                try {
                    loadInto(backup);
                } catch (IOException backupFailure) {
                    backupFailure.addSuppressed(primaryFailure);
                    throw backupFailure;
                }
                recovered = true;
            }
        }
        this.recoveredFromBackup = recovered;
    }

    /** True when the primary file was corrupt and the backup was used. */
    public boolean recoveredFromBackup() {
        return recoveredFromBackup;
    }

    public synchronized int size() {
        return records.size();
    }

    public synchronized Optional<TradeEscrowRecord> find(UUID tradeId) {
        return Optional.ofNullable(records.get(tradeId));
    }

    /** Unmodifiable snapshot of every record, insertion order (bounded). */
    public synchronized List<TradeEscrowRecord> records() {
        return List.copyOf(records.values());
    }

    /** Non-terminal escrows involving one player, oldest first. */
    public synchronized List<TradeEscrowRecord> openForPlayer(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        List<TradeEscrowRecord> open = new ArrayList<>();
        for (TradeEscrowRecord record : records.values()) {
            if (!record.isTerminal()
                    && (record.playerA().equals(playerId) || record.playerB().equals(playerId))) {
                open.add(record);
            }
        }
        open.sort(Comparator.comparingLong(TradeEscrowRecord::createdAtMillis)
                .thenComparing(r -> r.tradeId().toString()));
        return List.copyOf(open);
    }

    /**
     * Persist a newly opened escrow before any item moves. Re-presenting
     * the identical record is an idempotent retry; a different record
     * under the same trade id is a conflict and writes nothing.
     *
     * @throws IllegalStateException if the store is full (fail closed;
     *         undelivered escrows are never evicted)
     */
    public synchronized WriteResult insert(TradeEscrowRecord presented) throws IOException {
        Objects.requireNonNull(presented, "presented");
        TradeEscrowRecord stored = records.get(presented.tradeId());
        if (stored != null) {
            return stored.equals(presented)
                    ? WriteResult.IDEMPOTENT_RETRY : WriteResult.CONFLICT_REJECT;
        }
        if (presented.state() != TradeEscrowState.OPEN) {
            return WriteResult.CONFLICT_REJECT;
        }
        if (records.size() >= maxEscrows) {
            throw new IllegalStateException("trade escrow store full (" + maxEscrows + ")");
        }
        records.put(presented.tradeId(), presented);
        try {
            persist();
        } catch (IOException failure) {
            records.remove(presented.tradeId());
            throw failure;
        }
        return WriteResult.APPLIED;
    }

    /**
     * Persist the next state of an existing escrow (offer change,
     * confirmation, commit/return intent, delivery/return evidence,
     * review flag). History-rewriting updates are rejected and write
     * nothing; see the class contract for the exact guards.
     */
    public synchronized WriteResult update(TradeEscrowRecord presented) throws IOException {
        Objects.requireNonNull(presented, "presented");
        TradeEscrowRecord stored = records.get(presented.tradeId());
        if (stored == null) {
            return WriteResult.NOT_FOUND;
        }
        if (stored.equals(presented)) {
            return WriteResult.IDEMPOTENT_RETRY;
        }
        if (!mayReplace(stored, presented)) {
            return WriteResult.CONFLICT_REJECT;
        }
        records.put(presented.tradeId(), presented);
        try {
            persist();
        } catch (IOException failure) {
            records.put(stored.tradeId(), stored);
            throw failure;
        }
        return WriteResult.APPLIED;
    }

    private static boolean mayReplace(TradeEscrowRecord stored, TradeEscrowRecord next) {
        if (stored.isTerminal()) {
            return false;
        }
        if (!stored.playerA().equals(next.playerA())
                || !stored.playerB().equals(next.playerB())
                || stored.createdAtMillis() != next.createdAtMillis()
                || next.offerVersion() < stored.offerVersion()
                || next.updatedAtMillis() < stored.updatedAtMillis()) {
            return false;
        }
        // Delivery/return evidence, once recorded, can never be un-recorded.
        if ((stored.deliveredToA() && !next.deliveredToA())
                || (stored.deliveredToB() && !next.deliveredToB())
                || (stored.returnedToA() && !next.returnedToA())
                || (stored.returnedToB() && !next.returnedToB())) {
            return false;
        }
        return switch (stored.state()) {
            case OPEN -> next.state() == TradeEscrowState.OPEN
                    || next.state() == TradeEscrowState.COMMITTING
                    || next.state() == TradeEscrowState.RETURNING
                    || next.state() == TradeEscrowState.REVIEW_REQUIRED;
            case COMMITTING -> next.state() == TradeEscrowState.COMMITTING
                    || next.state() == TradeEscrowState.COMMITTED
                    || next.state() == TradeEscrowState.REVIEW_REQUIRED;
            case RETURNING -> next.state() == TradeEscrowState.RETURNING
                    || next.state() == TradeEscrowState.RETURNED
                    || next.state() == TradeEscrowState.REVIEW_REQUIRED;
            case COMMITTED, RETURNED, REVIEW_REQUIRED -> false;
        };
    }

    /**
     * Startup reconciliation over every stored escrow. Ambiguous
     * COMMITTING/RETURNING escrows are persisted as REVIEW_REQUIRED
     * here, so a later restart cannot replay them by accident; OPEN
     * escrows are reported for return to owners and state-projection
     * catch-ups are reported, never silently applied. If persisting
     * the review flags fails, all of them roll back.
     */
    public synchronized Map<UUID, TradeEscrowRules.RecoveryAction> reconcileAll(
            long nowMillis) throws IOException {
        Map<UUID, TradeEscrowRules.RecoveryAction> actions = new LinkedHashMap<>();
        Map<UUID, TradeEscrowRecord> flagged = new LinkedHashMap<>();
        for (TradeEscrowRecord record : records.values()) {
            TradeEscrowRules.RecoveryAction action = TradeEscrowRules.reconcile(record);
            actions.put(record.tradeId(), action);
            if (action == TradeEscrowRules.RecoveryAction.REVIEW_REQUIRED
                    && !record.isTerminal()) {
                if (nowMillis < record.updatedAtMillis()) {
                    throw new IllegalArgumentException(
                            "reconcile time before last update for " + record.tradeId());
                }
                flagged.put(record.tradeId(),
                        TradeEscrowRules.flagForReview(record, nowMillis));
            }
        }
        if (!flagged.isEmpty()) {
            Map<UUID, TradeEscrowRecord> before = new LinkedHashMap<>(records);
            records.putAll(flagged);
            try {
                persist();
            } catch (IOException failure) {
                records.clear();
                records.putAll(before);
                throw failure;
            }
        }
        return Map.copyOf(actions);
    }

    private void loadInto(Path source) throws IOException {
        if (Files.isSymbolicLink(source)
                || !Files.isRegularFile(source, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("escrow store is not a safe regular file: "
                    + source.getFileName());
        }
        if (Files.size(source) > MAX_FILE_BYTES) {
            throw new IOException("escrow store exceeds 8 MiB: " + source.getFileName());
        }
        List<String> lines = Files.readAllLines(source, StandardCharsets.UTF_8);
        if (lines.size() > maxEscrows) {
            throw new IOException("escrow store holds too many records: " + lines.size());
        }
        for (String line : lines) {
            TradeEscrowRecord record;
            try {
                record = TradeEscrowCodec.decode(line);
            } catch (IllegalArgumentException corrupt) {
                throw new IOException("corrupt escrow record in "
                        + source.getFileName(), corrupt);
            }
            if (records.putIfAbsent(record.tradeId(), record) != null) {
                throw new IOException("duplicate trade id in " + source.getFileName()
                        + ": " + record.tradeId());
            }
        }
    }

    private void persist() throws IOException {
        Path parent = file.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Path temporary = temporaryPath();
        Path backup = backupPath();
        if (Files.isSymbolicLink(file) || Files.isSymbolicLink(temporary)
                || Files.isSymbolicLink(backup)) {
            throw new IOException("escrow store paths must not be symbolic links");
        }
        List<TradeEscrowRecord> sorted = new ArrayList<>(records.values());
        sorted.sort(Comparator.comparingLong(TradeEscrowRecord::createdAtMillis)
                .thenComparing(r -> r.tradeId().toString()));
        StringBuilder content = new StringBuilder();
        for (TradeEscrowRecord record : sorted) {
            content.append(TradeEscrowCodec.encode(record)).append('\n');
        }
        byte[] bytes = content.toString().getBytes(StandardCharsets.UTF_8);
        if (bytes.length > MAX_FILE_BYTES) {
            throw new IOException("escrow store would exceed 8 MiB");
        }
        try {
            Files.write(temporary, bytes, StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);
            try (FileChannel channel = FileChannel.open(temporary, StandardOpenOption.WRITE)) {
                channel.force(true);
            }
            // Re-validate what actually landed before it becomes truth.
            Map<UUID, TradeEscrowRecord> check = new LinkedHashMap<>();
            for (String line : Files.readAllLines(temporary, StandardCharsets.UTF_8)) {
                TradeEscrowRecord decoded = TradeEscrowCodec.decode(line);
                if (check.putIfAbsent(decoded.tradeId(), decoded) != null) {
                    throw new IOException("duplicate trade id while persisting");
                }
            }
            if (!check.equals(records)) {
                throw new IOException("persisted escrows do not match in-memory state");
            }
            if (Files.exists(file, LinkOption.NOFOLLOW_LINKS)) {
                // Only a file that still parses may become the backup.
                Map<UUID, TradeEscrowRecord> current = new LinkedHashMap<>(records);
                records.clear();
                boolean primaryValid;
                try {
                    loadInto(file);
                    primaryValid = true;
                } catch (IOException corruptPrimary) {
                    primaryValid = false;
                } finally {
                    records.clear();
                    records.putAll(current);
                }
                if (primaryValid) {
                    Files.copy(file, backup, StandardCopyOption.REPLACE_EXISTING);
                }
            }
            try {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException unsupported) {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IllegalArgumentException corrupt) {
            throw new IOException("escrow record failed re-validation", corrupt);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private Path temporaryPath() {
        return file.resolveSibling(file.getFileName() + ".tmp");
    }

    private Path backupPath() {
        return file.resolveSibling(file.getFileName() + ".bak");
    }
}
