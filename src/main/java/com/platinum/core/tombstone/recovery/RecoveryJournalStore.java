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
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Objects;
import java.util.UUID;

/**
 * File-backed persistence adapter for {@link RecoveryJournal}: one
 * {@code PB-JRNL/1} line per entry, append-ordered, checksum chain
 * re-verified on every load via {@link RecoveryJournal#restore}.
 * Pure Java I/O, no Bukkit/Paper types and no 5 Sleeves coupling
 * (standalone PlatinumBridge); the Paper hand-off adapter and tick
 * scheduling belong to the full tree and must keep this I/O off the
 * server tick thread.
 *
 * <p>Safety contract, mirroring {@link RecoveryReceiptStore}:
 * <ul>
 *   <li>Append-before-report: a deposit/transition is written
 *       (temp file, forced to disk, re-parsed and chain-verified,
 *       atomic replace, previous valid file kept as {@code .bak})
 *       before it is reported; on write failure the in-memory
 *       journal rolls back, so memory never claims an entry the
 *       disk does not hold. Full-file rewrite per append is
 *       deliberate at this scale (bounded below); switch to true
 *       append+fsync only with crash tests in the full tree.</li>
 *   <li>Loading fails closed: corrupt primary falls back to a
 *       valid backup; both corrupt (or a symlink/non-regular
 *       file) throws instead of starting an empty journal that
 *       would overwrite the evidence trail.</li>
 *   <li>Bounded: at most {@link RecoveryJournal#MAX_ENTRIES}
 *       entries and 32 MiB; a full journal rejects appends rather
 *       than rotating/truncating history silently (rotation is an
 *       operator decision with its own checkpoint record).</li>
 *   <li>Record format is strict: exact field count, canonical
 *       UUID/enum/checksum spellings; anything else is corruption,
 *       never best-effort parsed.</li>
 * </ul>
 *
 * <p>All public methods are synchronized.
 */
public final class RecoveryJournalStore {

    private static final long MAX_FILE_BYTES = 32L * 1024L * 1024L;
    private static final String HEADER = "PB-JRNL/1";

    private final Path file;
    private RecoveryJournal journal;
    private final boolean recoveredFromBackup;

    public RecoveryJournalStore(Path file) throws IOException {
        this.file = Objects.requireNonNull(file, "file").toAbsolutePath().normalize();
        RecoveryJournal loaded = new RecoveryJournal();
        boolean recovered = false;
        if (Files.exists(this.file, LinkOption.NOFOLLOW_LINKS)) {
            try {
                loaded = loadFrom(this.file);
            } catch (IOException primaryFailure) {
                Path backup = backupPath();
                if (!Files.exists(backup, LinkOption.NOFOLLOW_LINKS)) {
                    throw primaryFailure;
                }
                try {
                    loaded = loadFrom(backup);
                } catch (IOException backupFailure) {
                    backupFailure.addSuppressed(primaryFailure);
                    throw backupFailure;
                }
                recovered = true;
            }
        }
        this.journal = loaded;
        this.recoveredFromBackup = recovered;
    }

    /** True when the primary file was corrupt and the backup was used. */
    public boolean recoveredFromBackup() {
        return recoveredFromBackup;
    }

    public synchronized int size() {
        return journal.entries().size();
    }

    public synchronized List<RecoveryJournal.Entry> entries() {
        return List.copyOf(journal.entries());
    }

    public synchronized RecoveryDeliveryState lastState(UUID operationId) {
        return journal.lastState(operationId);
    }

    /** Timestamp of the newest entry, or 0 when empty. */
    public synchronized long lastAtMillis() {
        return journal.lastAtMillis();
    }

    /** How journal and receipt store disagree about one operation. */
    public enum DivergenceKind {
        /** Journalled, but no receipt exists: never deliver from journal alone. */
        MISSING_RECEIPT,
        /** Receipt exists with no journal entry: its history is unproven. */
        RECEIPT_NOT_JOURNALLED,
        /** Both exist but last states differ (crash between the two writes). */
        STATE_DIVERGED
    }

    /** One divergence; the absent side's state is null. */
    public record Divergence(UUID operationId, DivergenceKind kind,
                             RecoveryDeliveryState journalState,
                             RecoveryDeliveryState receiptState) {
    }

    /**
     * Read-only reconciliation against the receipt store: re-verify the
     * chain ({@link RecoveryJournal#replay}) and report every operation
     * the two stores disagree on, sorted by operation id. Deliberately
     * writes nothing and flags nothing: this adapter does not guess
     * which side is truth. {@link RecoveryDeliveryCoordinator} fixes
     * the receipt-vs-journal write order and repairs the divergences
     * that are provably a crash between the two writes
     * ({@code reconcileJournal}); the rest go to human review. An
     * empty result means the stores agree exactly.
     */
    public synchronized List<Divergence> reconcileWith(
            RecoveryReceiptStore receiptStore) {
        Objects.requireNonNull(receiptStore, "receiptStore");
        Map<UUID, RecoveryDeliveryState> journalStates =
                RecoveryJournal.replay(journal.entries());
        Map<UUID, RecoveryDeliveryState> receiptStates = new HashMap<>();
        for (RecoveryMailboxReceipt receipt : receiptStore.receipts()) {
            receiptStates.put(receipt.operationId(), receipt.state());
        }
        Set<UUID> operationIds = new HashSet<>(journalStates.keySet());
        operationIds.addAll(receiptStates.keySet());
        List<UUID> sorted = new ArrayList<>(operationIds);
        sorted.sort((a, b) -> a.toString().compareTo(b.toString()));
        List<Divergence> divergences = new ArrayList<>();
        for (UUID operationId : sorted) {
            RecoveryDeliveryState journalState = journalStates.get(operationId);
            RecoveryDeliveryState receiptState = receiptStates.get(operationId);
            if (journalState == null) {
                divergences.add(new Divergence(operationId,
                        DivergenceKind.RECEIPT_NOT_JOURNALLED, null, receiptState));
            } else if (receiptState == null) {
                divergences.add(new Divergence(operationId,
                        DivergenceKind.MISSING_RECEIPT, journalState, null));
            } else if (journalState != receiptState) {
                divergences.add(new Divergence(operationId,
                        DivergenceKind.STATE_DIVERGED, journalState, receiptState));
            }
        }
        return List.copyOf(divergences);
    }

    /** Journal a persisted PENDING receipt; persisted before returning. */
    public synchronized RecoveryJournal.Entry appendDeposit(
            UUID operationId, long atMillis) throws IOException {
        return appendAndPersist(() -> journal.appendDeposit(operationId, atMillis));
    }

    /** Journal a legal transition; persisted before returning. */
    public synchronized RecoveryJournal.Entry appendTransition(
            UUID operationId, RecoveryDeliveryState toState, long atMillis)
            throws IOException {
        return appendAndPersist(
                () -> journal.appendTransition(operationId, toState, atMillis));
    }

    private interface AppendAction {
        RecoveryJournal.Entry run();
    }

    private RecoveryJournal.Entry appendAndPersist(AppendAction action)
            throws IOException {
        List<RecoveryJournal.Entry> before = List.copyOf(journal.entries());
        RecoveryJournal.Entry entry = action.run();
        try {
            persist();
        } catch (IOException failure) {
            // Roll memory back to exactly what disk still holds.
            journal = RecoveryJournal.restore(before);
            throw failure;
        }
        return entry;
    }

    static String encode(RecoveryJournal.Entry entry) {
        return HEADER + '|' + entry.sequence() + '|' + entry.kind()
                + '|' + entry.operationId()
                + '|' + (entry.fromState() == null ? "-" : entry.fromState().name())
                + '|' + entry.toState().name() + '|' + entry.atMillis()
                + '|' + entry.previousChecksum() + '|' + entry.checksum();
    }

    static RecoveryJournal.Entry decode(String line) {
        if (line == null) {
            throw new IllegalArgumentException("null journal line");
        }
        String[] parts = line.split("\\|", -1);
        if (parts.length != 9 || !HEADER.equals(parts[0])) {
            throw new IllegalArgumentException("not a PB-JRNL/1 record");
        }
        try {
            long sequence = Long.parseLong(parts[1]);
            RecoveryJournal.Kind kind = RecoveryJournal.Kind.valueOf(parts[2]);
            UUID operationId = UUID.fromString(parts[3]);
            if (!operationId.toString().equals(parts[3])) {
                throw new IllegalArgumentException("non-canonical operation id");
            }
            RecoveryDeliveryState fromState = "-".equals(parts[4])
                    ? null : RecoveryDeliveryState.valueOf(parts[4]);
            RecoveryDeliveryState toState = RecoveryDeliveryState.valueOf(parts[5]);
            long atMillis = Long.parseLong(parts[6]);
            for (String checksum : new String[] {parts[7], parts[8]}) {
                if (checksum.length() != 64
                        || !checksum.chars().allMatch(c ->
                                (c >= '0' && c <= '9') || (c >= 'a' && c <= 'f'))) {
                    throw new IllegalArgumentException("checksum is not lowercase sha256 hex");
                }
            }
            RecoveryJournal.Entry entry = new RecoveryJournal.Entry(sequence, kind,
                    operationId, fromState, toState, atMillis, parts[7], parts[8]);
            if (!encode(entry).equals(line)) {
                throw new IllegalArgumentException("non-canonical journal record");
            }
            return entry;
        } catch (IllegalArgumentException corrupt) {
            throw new IllegalArgumentException("corrupt journal record", corrupt);
        }
    }

    private RecoveryJournal loadFrom(Path source) throws IOException {
        if (Files.isSymbolicLink(source)
                || !Files.isRegularFile(source, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("journal store is not a safe regular file: "
                    + source.getFileName());
        }
        if (Files.size(source) > MAX_FILE_BYTES) {
            throw new IOException("journal store exceeds 32 MiB: " + source.getFileName());
        }
        List<String> lines = Files.readAllLines(source, StandardCharsets.UTF_8);
        if (lines.size() > RecoveryJournal.MAX_ENTRIES) {
            throw new IOException("journal holds too many entries: " + lines.size());
        }
        List<RecoveryJournal.Entry> decoded = new ArrayList<>(lines.size());
        for (String line : lines) {
            try {
                decoded.add(decode(line));
            } catch (IllegalArgumentException corrupt) {
                throw new IOException("corrupt journal record in "
                        + source.getFileName(), corrupt);
            }
        }
        try {
            // Whole-chain verification: sequence, checksums, clock,
            // duplicate deposits and transition legality.
            return RecoveryJournal.restore(decoded);
        } catch (IllegalArgumentException corrupt) {
            throw new IOException("journal chain failed verification in "
                    + source.getFileName(), corrupt);
        }
    }

    private void persist() throws IOException {
        Path parent = file.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
        Path backup = backupPath();
        if (Files.isSymbolicLink(file) || Files.isSymbolicLink(temporary)
                || Files.isSymbolicLink(backup)) {
            throw new IOException("journal store paths must not be symbolic links");
        }
        StringBuilder content = new StringBuilder();
        for (RecoveryJournal.Entry entry : journal.entries()) {
            content.append(encode(entry)).append('\n');
        }
        byte[] bytes = content.toString().getBytes(StandardCharsets.UTF_8);
        if (bytes.length > MAX_FILE_BYTES) {
            throw new IOException("journal store would exceed 32 MiB");
        }
        try {
            Files.write(temporary, bytes, StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);
            try (FileChannel channel = FileChannel.open(temporary, StandardOpenOption.WRITE)) {
                channel.force(true);
            }
            // Re-verify what actually landed before it becomes truth.
            RecoveryJournal check = loadFrom(temporary);
            if (!check.entries().equals(journal.entries())) {
                throw new IOException("persisted journal does not match in-memory state");
            }
            if (Files.exists(file, LinkOption.NOFOLLOW_LINKS)) {
                boolean primaryValid;
                try {
                    loadFrom(file);
                    primaryValid = true;
                } catch (IOException corruptPrimary) {
                    primaryValid = false;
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
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private Path backupPath() {
        return file.resolveSibling(file.getFileName() + ".bak");
    }
}
