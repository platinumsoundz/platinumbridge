package com.platinum.core.tombstone.recovery;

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
import java.util.Set;
import java.util.UUID;

/**
 * File-backed persistence adapter for recovery-mailbox receipts: the
 * wiring between {@link RecoveryDeliveryRules} (decisions) and
 * {@link RecoveryReceiptCodec} (record format). Pure Java I/O, no
 * Bukkit/Paper types and no 5 Sleeves coupling, so the delivery
 * adapter (inventory hand-off, menus, death capture) can be built
 * on top without this class knowing about any of it.
 *
 * <p>Safety contract, mirroring the existing atomic config store:
 * <ul>
 *   <li>Every mutation is persisted (temp file, forced to disk,
 *       re-validated, atomic replace, previous valid file kept as
 *       {@code .bak}) <em>before</em> it is reported as done. If the
 *       write fails, the in-memory change is rolled back, so memory
 *       never claims a delivery the disk does not know about.</li>
 *   <li>Loading fails closed: a corrupt primary falls back to a
 *       valid backup; if both are corrupt, construction throws
 *       instead of starting empty and overwriting the evidence.</li>
 *   <li>Deposit/transition legality is decided only by
 *       {@link RecoveryDeliveryRules}; this class adds no weaker
 *       path. Receipts are owner-only and never transferable.</li>
 *   <li>Bounded: at most {@link #MAX_RECEIPTS} receipts and an
 *       8 MiB file; a full mailbox rejects new deposits rather
 *       than evicting undelivered items.</li>
 * </ul>
 *
 * <p>All public methods are synchronized; callers must still keep
 * file I/O off the server tick thread (module lifecycle owns that).
 */
public final class RecoveryReceiptStore {

    public static final int MAX_RECEIPTS = 10_000;
    private static final long MAX_FILE_BYTES = 8L * 1024L * 1024L;

    /** Outcome of an owner-driven transition attempt. */
    public enum TransitionResult {
        APPLIED,
        NOT_FOUND,
        NOT_OWNER,
        ILLEGAL_TRANSITION
    }

    private final Path file;
    private final int maxReceipts;
    private final Map<UUID, RecoveryMailboxReceipt> receipts = new LinkedHashMap<>();
    private final boolean recoveredFromBackup;

    public RecoveryReceiptStore(Path file) throws IOException {
        this(file, MAX_RECEIPTS);
    }

    RecoveryReceiptStore(Path file, int maxReceipts) throws IOException {
        this.file = Objects.requireNonNull(file, "file").toAbsolutePath().normalize();
        if (maxReceipts < 1) {
            throw new IllegalArgumentException("maxReceipts must be >= 1");
        }
        this.maxReceipts = maxReceipts;
        boolean recovered = false;
        if (Files.exists(this.file, LinkOption.NOFOLLOW_LINKS)) {
            try {
                loadInto(this.file);
            } catch (IOException primaryFailure) {
                Path backup = backupPath();
                if (!Files.exists(backup, LinkOption.NOFOLLOW_LINKS)) {
                    throw primaryFailure;
                }
                receipts.clear();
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
        return receipts.size();
    }

    public synchronized Optional<RecoveryMailboxReceipt> find(UUID operationId) {
        return Optional.ofNullable(receipts.get(operationId));
    }

    /** Unmodifiable snapshot of every receipt, insertion order (bounded). */
    public synchronized List<RecoveryMailboxReceipt> receipts() {
        return List.copyOf(receipts.values());
    }

    /** Non-terminal receipts for one owner, oldest first. */
    public synchronized List<RecoveryMailboxReceipt> openForOwner(UUID ownerId) {
        Objects.requireNonNull(ownerId, "ownerId");
        List<RecoveryMailboxReceipt> open = new ArrayList<>();
        for (RecoveryMailboxReceipt receipt : receipts.values()) {
            if (receipt.ownerId().equals(ownerId)
                    && receipt.state() != RecoveryDeliveryState.ACKNOWLEDGED) {
                open.add(receipt);
            }
        }
        open.sort(Comparator.comparingLong(RecoveryMailboxReceipt::createdAtMillis)
                .thenComparing(r -> r.operationId().toString()));
        return List.copyOf(open);
    }

    /**
     * Present a receipt for deposit. ACCEPT_NEW is persisted before
     * returning; IDEMPOTENT_RETRY and CONFLICT_REJECT write nothing
     * and never overwrite the stored receipt.
     *
     * @throws IllegalStateException if the mailbox is full (fail
     *         closed; undelivered receipts are never evicted)
     */
    public synchronized RecoveryDeliveryRules.DepositDecision deposit(
            RecoveryMailboxReceipt presented) throws IOException {
        RecoveryMailboxReceipt stored = presented == null
                ? null : receipts.get(presented.operationId());
        RecoveryDeliveryRules.DepositDecision decision =
                RecoveryDeliveryRules.decideDeposit(stored, presented);
        if (decision != RecoveryDeliveryRules.DepositDecision.ACCEPT_NEW) {
            return decision;
        }
        if (receipts.size() >= maxReceipts) {
            throw new IllegalStateException("recovery mailbox full (" + maxReceipts + ")");
        }
        receipts.put(presented.operationId(), presented);
        try {
            persist();
        } catch (IOException failure) {
            receipts.remove(presented.operationId());
            throw failure;
        }
        return decision;
    }

    /** Owner-driven transition (delivered hand-off recorded, acknowledgement). */
    public synchronized TransitionResult transition(UUID operationId, UUID actorId,
                                                    RecoveryDeliveryState to,
                                                    long nowMillis) throws IOException {
        RecoveryMailboxReceipt stored = receipts.get(operationId);
        if (stored == null) {
            return TransitionResult.NOT_FOUND;
        }
        if (!RecoveryDeliveryRules.mayActOn(stored, actorId)) {
            return TransitionResult.NOT_OWNER;
        }
        return applyTransition(stored, to, nowMillis);
    }

    /**
     * System path: flag an ambiguous delivery for human review.
     * Deliberately separate from {@link #transition} so no actor
     * identity is needed — and so it can only ever move a receipt
     * towards REVIEW_REQUIRED, never towards delivery.
     */
    public synchronized TransitionResult flagForReview(UUID operationId,
                                                       long nowMillis) throws IOException {
        RecoveryMailboxReceipt stored = receipts.get(operationId);
        if (stored == null) {
            return TransitionResult.NOT_FOUND;
        }
        return applyTransition(stored, RecoveryDeliveryState.REVIEW_REQUIRED, nowMillis);
    }

    /**
     * System path: apply a transition the journal has already
     * committed (or that journal/receipt repair has proven), without
     * impersonating the owner. Package-private on purpose: only
     * {@link RecoveryDeliveryCoordinator} in this package may call
     * it, legality still comes from {@link RecoveryDeliveryRules},
     * and it must never be used to record a delivery the journal
     * does not already evidence.
     */
    synchronized TransitionResult applyJournalledTransition(
            UUID operationId, RecoveryDeliveryState to, long nowMillis)
            throws IOException {
        RecoveryMailboxReceipt stored = receipts.get(operationId);
        if (stored == null) {
            return TransitionResult.NOT_FOUND;
        }
        return applyTransition(stored, to, nowMillis);
    }

    /**
     * Startup reconciliation over every stored receipt. Ambiguous
     * PENDING receipts are persisted as REVIEW_REQUIRED here, so a
     * later restart cannot retry them by accident; everything else
     * is reported for the delivery adapter to act on. If persisting
     * the flags fails, all of them roll back and nothing is
     * reported as reconciled.
     *
     * @param ambiguousOperationIds operations whose hand-off may
     *        already have happened (adapter cannot prove otherwise)
     */
    public synchronized Map<UUID, RecoveryDeliveryRules.RecoveryAction> reconcileAll(
            Set<UUID> ambiguousOperationIds, long nowMillis) throws IOException {
        Objects.requireNonNull(ambiguousOperationIds, "ambiguousOperationIds");
        Map<UUID, RecoveryDeliveryRules.RecoveryAction> actions = new LinkedHashMap<>();
        Map<UUID, RecoveryMailboxReceipt> flagged = new LinkedHashMap<>();
        for (RecoveryMailboxReceipt receipt : receipts.values()) {
            RecoveryDeliveryRules.RecoveryAction action = RecoveryDeliveryRules.reconcile(
                    receipt, ambiguousOperationIds.contains(receipt.operationId()));
            actions.put(receipt.operationId(), action);
            if (action == RecoveryDeliveryRules.RecoveryAction.REVIEW_REQUIRED
                    && receipt.state() == RecoveryDeliveryState.PENDING) {
                flagged.put(receipt.operationId(),
                        receipt.withState(RecoveryDeliveryState.REVIEW_REQUIRED, nowMillis));
            }
        }
        if (!flagged.isEmpty()) {
            Map<UUID, RecoveryMailboxReceipt> before = new LinkedHashMap<>(receipts);
            receipts.putAll(flagged);
            try {
                persist();
            } catch (IOException failure) {
                receipts.clear();
                receipts.putAll(before);
                throw failure;
            }
        }
        return Map.copyOf(actions);
    }

    private TransitionResult applyTransition(RecoveryMailboxReceipt stored,
                                             RecoveryDeliveryState to,
                                             long nowMillis) throws IOException {
        if (!RecoveryDeliveryRules.mayTransition(stored.state(), to)) {
            return TransitionResult.ILLEGAL_TRANSITION;
        }
        receipts.put(stored.operationId(), stored.withState(to, nowMillis));
        try {
            persist();
        } catch (IOException failure) {
            receipts.put(stored.operationId(), stored);
            throw failure;
        }
        return TransitionResult.APPLIED;
    }

    private void loadInto(Path source) throws IOException {
        if (Files.isSymbolicLink(source)
                || !Files.isRegularFile(source, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("receipt store is not a safe regular file: "
                    + source.getFileName());
        }
        if (Files.size(source) > MAX_FILE_BYTES) {
            throw new IOException("receipt store exceeds 8 MiB: " + source.getFileName());
        }
        List<String> lines = Files.readAllLines(source, StandardCharsets.UTF_8);
        if (lines.size() > maxReceipts) {
            throw new IOException("receipt store holds too many records: " + lines.size());
        }
        for (String line : lines) {
            RecoveryMailboxReceipt receipt;
            try {
                receipt = RecoveryReceiptCodec.decode(line);
            } catch (IllegalArgumentException corrupt) {
                throw new IOException("corrupt receipt record in "
                        + source.getFileName(), corrupt);
            }
            if (receipts.putIfAbsent(receipt.operationId(), receipt) != null) {
                throw new IOException("duplicate operation id in " + source.getFileName()
                        + ": " + receipt.operationId());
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
            throw new IOException("receipt store paths must not be symbolic links");
        }
        List<RecoveryMailboxReceipt> sorted = new ArrayList<>(receipts.values());
        sorted.sort(Comparator.comparingLong(RecoveryMailboxReceipt::createdAtMillis)
                .thenComparing(r -> r.operationId().toString()));
        StringBuilder content = new StringBuilder();
        for (RecoveryMailboxReceipt receipt : sorted) {
            content.append(RecoveryReceiptCodec.encode(receipt)).append('\n');
        }
        byte[] bytes = content.toString().getBytes(StandardCharsets.UTF_8);
        if (bytes.length > MAX_FILE_BYTES) {
            throw new IOException("receipt store would exceed 8 MiB");
        }
        try {
            Files.write(temporary, bytes, StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);
            try (FileChannel channel = FileChannel.open(temporary, StandardOpenOption.WRITE)) {
                channel.force(true);
            }
            // Re-validate what actually landed before it becomes truth.
            Map<UUID, RecoveryMailboxReceipt> check = new LinkedHashMap<>();
            for (String line : Files.readAllLines(temporary, StandardCharsets.UTF_8)) {
                RecoveryMailboxReceipt decoded = RecoveryReceiptCodec.decode(line);
                if (check.putIfAbsent(decoded.operationId(), decoded) != null) {
                    throw new IOException("duplicate operation id while persisting");
                }
            }
            if (!check.equals(receipts)) {
                throw new IOException("persisted receipts do not match in-memory state");
            }
            if (Files.exists(file, LinkOption.NOFOLLOW_LINKS)) {
                // Only a file that still parses may become the backup.
                // A corrupt primary (recovered-from-backup case) is
                // replaced without touching the last good backup.
                Map<UUID, RecoveryMailboxReceipt> current = new LinkedHashMap<>(receipts);
                receipts.clear();
                boolean primaryValid;
                try {
                    loadInto(file);
                    primaryValid = true;
                } catch (IOException corruptPrimary) {
                    primaryValid = false;
                } finally {
                    receipts.clear();
                    receipts.putAll(current);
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
            throw new IOException("receipt record failed re-validation", corrupt);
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
