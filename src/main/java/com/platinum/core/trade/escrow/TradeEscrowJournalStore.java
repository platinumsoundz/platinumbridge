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
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * File-backed persistence adapter for {@link TradeEscrowJournal}: one
 * {@code PB-TESC-JRNL/1} line per entry, append-ordered, checksum
 * chain and phase order re-verified on every load via
 * {@link TradeEscrowJournal#restore}. Pure Java I/O, no Bukkit/Paper
 * types and no 5 Sleeves coupling (standalone PlatinumBridge); the
 * trade GUI / inventory hand-off adapter belongs to the full tree
 * and must keep this I/O off the server tick thread. Trading stays
 * disabled for public use until full-tree acceptance.
 *
 * <p>Safety contract, mirroring the recovery journal store:
 * <ul>
 *   <li>Append-before-report: a phase is written (temp file, forced
 *       to disk, re-parsed and chain-verified, atomic replace,
 *       previous valid file kept as {@code .bak}) before it is
 *       reported; on write failure the in-memory journal rolls
 *       back, so memory never claims a phase the disk does not
 *       hold. COMMIT_INTENT/RETURN_INTENT must be journalled through
 *       here before any hand-off is attempted.</li>
 *   <li>Loading fails closed: corrupt primary falls back to a valid
 *       backup; both corrupt (or a symlink/non-regular file) throws
 *       instead of starting an empty journal that would overwrite
 *       the evidence trail.</li>
 *   <li>Bounded: at most {@link TradeEscrowJournal#MAX_ENTRIES}
 *       entries and 32 MiB; a full journal rejects appends rather
 *       than rotating/truncating history silently.</li>
 *   <li>Record format is strict: exact field count, canonical
 *       UUID/enum/checksum spellings; anything else is corruption,
 *       never best-effort parsed.</li>
 * </ul>
 *
 * <p>All public methods are synchronized.
 */
public final class TradeEscrowJournalStore {

    private static final long MAX_FILE_BYTES = 32L * 1024L * 1024L;
    private static final String HEADER = "PB-TESC-JRNL/1";

    private final Path file;
    private TradeEscrowJournal journal;
    private final boolean recoveredFromBackup;

    public TradeEscrowJournalStore(Path file) throws IOException {
        this.file = Objects.requireNonNull(file, "file").toAbsolutePath().normalize();
        TradeEscrowJournal loaded = TradeEscrowJournal.restore(List.of());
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

    public synchronized List<TradeEscrowJournal.Entry> entries() {
        return journal.entries();
    }

    public synchronized boolean isComplete(UUID tradeId) {
        return journal.isComplete(tradeId);
    }

    /** Timestamp of the newest entry, or 0 when empty. */
    public synchronized long lastAtMillis() {
        return journal.lastAtMillis();
    }

    /**
     * Journal one phase; persisted before returning. An illegal phase
     * (or a failed write) leaves memory exactly as disk holds it.
     */
    public synchronized TradeEscrowJournal.Entry append(
            UUID tradeId, TradeEscrowJournal.Phase phase,
            TradeEscrowRules.Side side, long offerVersion, long atMillis)
            throws IOException {
        List<TradeEscrowJournal.Entry> before = journal.entries();
        TradeEscrowJournal.Entry entry;
        try {
            entry = journal.append(tradeId, phase, side, offerVersion, atMillis);
        } catch (RuntimeException illegal) {
            // Validation may have touched derived state before
            // rejecting; rebuild from the untouched entry list.
            journal = TradeEscrowJournal.restore(before);
            throw illegal;
        }
        try {
            persist();
        } catch (IOException failure) {
            journal = TradeEscrowJournal.restore(before);
            throw failure;
        }
        return entry;
    }

    /** How journal and escrow record store disagree about one trade. */
    public enum DivergenceKind {
        /** Journalled, but no escrow record exists: never deliver from journal alone. */
        MISSING_RECORD,
        /** Record exists with no journal entry: its history is unproven. */
        RECORD_NOT_JOURNALLED,
        /** Both exist but the record state contradicts the journalled phases. */
        STATE_DIVERGED
    }

    /** One divergence; the absent side's state is null. */
    public record Divergence(UUID tradeId, DivergenceKind kind,
                             TradeEscrowState journalState,
                             TradeEscrowState recordState) {
    }

    /**
     * Read-only reconciliation against the escrow record store:
     * derive each trade's expected state from its journalled phases
     * and report every trade the two stores disagree on, sorted by
     * trade id. Writes nothing and flags nothing: which side is
     * truth is a coordinator/human decision, and an ambiguous trade
     * routes to review rather than replay. An empty result means
     * the stores agree exactly.
     */
    public synchronized List<Divergence> reconcileWith(TradeEscrowStore recordStore) {
        Objects.requireNonNull(recordStore, "recordStore");
        Map<UUID, TradeEscrowState> journalStates = journalStates();
        Map<UUID, TradeEscrowState> recordStates = new HashMap<>();
        for (TradeEscrowRecord record : recordStore.records()) {
            recordStates.put(record.tradeId(), record.state());
        }
        Set<UUID> tradeIds = new HashSet<>(journalStates.keySet());
        tradeIds.addAll(recordStates.keySet());
        List<UUID> sorted = new ArrayList<>(tradeIds);
        sorted.sort((a, b) -> a.toString().compareTo(b.toString()));
        List<Divergence> divergences = new ArrayList<>();
        for (UUID tradeId : sorted) {
            TradeEscrowState journalState = journalStates.get(tradeId);
            TradeEscrowState recordState = recordStates.get(tradeId);
            if (journalState == null) {
                divergences.add(new Divergence(tradeId,
                        DivergenceKind.RECORD_NOT_JOURNALLED, null, recordState));
            } else if (recordState == null) {
                divergences.add(new Divergence(tradeId,
                        DivergenceKind.MISSING_RECORD, journalState, null));
            } else if (!consistent(journalState, recordState)) {
                divergences.add(new Divergence(tradeId,
                        DivergenceKind.STATE_DIVERGED, journalState, recordState));
            }
        }
        return List.copyOf(divergences);
    }

    /**
     * A record may lag the journal by the one write that a crash
     * could have interrupted (intent journalled, record not yet
     * updated), but never lead it or contradict a terminal phase.
     */
    private static boolean consistent(TradeEscrowState journalState,
                                      TradeEscrowState recordState) {
        return switch (journalState) {
            case OPEN -> recordState == TradeEscrowState.OPEN;
            case COMMITTING -> recordState == TradeEscrowState.OPEN
                    || recordState == TradeEscrowState.COMMITTING;
            case RETURNING -> recordState == TradeEscrowState.OPEN
                    || recordState == TradeEscrowState.RETURNING;
            case COMMITTED -> recordState == TradeEscrowState.COMMITTING
                    || recordState == TradeEscrowState.COMMITTED;
            case RETURNED -> recordState == TradeEscrowState.RETURNING
                    || recordState == TradeEscrowState.RETURNED;
            case REVIEW_REQUIRED -> recordState == TradeEscrowState.REVIEW_REQUIRED
                    || recordState == TradeEscrowState.OPEN
                    || recordState == TradeEscrowState.COMMITTING
                    || recordState == TradeEscrowState.RETURNING;
        };
    }

    private Map<UUID, TradeEscrowState> journalStates() {
        Map<UUID, EnumSet<TradeEscrowRules.Side>> delivered = new HashMap<>();
        Map<UUID, EnumSet<TradeEscrowRules.Side>> returned = new HashMap<>();
        Map<UUID, TradeEscrowState> states = new HashMap<>();
        for (TradeEscrowJournal.Entry entry : journal.entries()) {
            UUID tradeId = entry.tradeId();
            switch (entry.phase()) {
                case ESCROW_PERSISTED, OFFER_CHANGED, CONFIRMED ->
                        states.putIfAbsent(tradeId, TradeEscrowState.OPEN);
                case COMMIT_INTENT -> states.put(tradeId, TradeEscrowState.COMMITTING);
                case RETURN_INTENT -> states.put(tradeId, TradeEscrowState.RETURNING);
                case DELIVERED -> {
                    EnumSet<TradeEscrowRules.Side> sides = delivered.computeIfAbsent(
                            tradeId, id -> EnumSet.noneOf(TradeEscrowRules.Side.class));
                    sides.add(entry.side());
                    states.put(tradeId, sides.size() == 2
                            ? TradeEscrowState.COMMITTED : TradeEscrowState.COMMITTING);
                }
                case RETURNED -> {
                    EnumSet<TradeEscrowRules.Side> sides = returned.computeIfAbsent(
                            tradeId, id -> EnumSet.noneOf(TradeEscrowRules.Side.class));
                    sides.add(entry.side());
                    states.put(tradeId, sides.size() == 2
                            ? TradeEscrowState.RETURNED : TradeEscrowState.RETURNING);
                }
                case REVIEW_FLAGGED -> states.put(tradeId, TradeEscrowState.REVIEW_REQUIRED);
            }
        }
        return states;
    }

    static String encode(TradeEscrowJournal.Entry entry) {
        return HEADER + '|' + entry.sequence() + '|' + entry.tradeId()
                + '|' + entry.phase()
                + '|' + (entry.side() == null ? "-" : entry.side().name())
                + '|' + entry.offerVersion() + '|' + entry.atMillis()
                + '|' + entry.previousChecksum() + '|' + entry.checksum();
    }

    static TradeEscrowJournal.Entry decode(String line) {
        if (line == null) {
            throw new IllegalArgumentException("null journal line");
        }
        String[] parts = line.split("\\|", -1);
        if (parts.length != 9 || !HEADER.equals(parts[0])) {
            throw new IllegalArgumentException("not a PB-TESC-JRNL/1 record");
        }
        try {
            long sequence = Long.parseLong(parts[1]);
            UUID tradeId = UUID.fromString(parts[2]);
            if (!tradeId.toString().equals(parts[2])) {
                throw new IllegalArgumentException("non-canonical trade id");
            }
            TradeEscrowJournal.Phase phase = TradeEscrowJournal.Phase.valueOf(parts[3]);
            TradeEscrowRules.Side side = "-".equals(parts[4])
                    ? null : TradeEscrowRules.Side.valueOf(parts[4]);
            long offerVersion = Long.parseLong(parts[5]);
            long atMillis = Long.parseLong(parts[6]);
            for (String checksum : new String[] {parts[7], parts[8]}) {
                if (checksum.length() != 64
                        || !checksum.chars().allMatch(c ->
                                (c >= '0' && c <= '9') || (c >= 'a' && c <= 'f'))) {
                    throw new IllegalArgumentException("checksum is not lowercase sha256 hex");
                }
            }
            TradeEscrowJournal.Entry entry = new TradeEscrowJournal.Entry(sequence,
                    tradeId, phase, side, offerVersion, atMillis, parts[7], parts[8]);
            if (!encode(entry).equals(line)) {
                throw new IllegalArgumentException("non-canonical journal record");
            }
            return entry;
        } catch (IllegalArgumentException corrupt) {
            throw new IllegalArgumentException("corrupt journal record", corrupt);
        }
    }

    private TradeEscrowJournal loadFrom(Path source) throws IOException {
        if (Files.isSymbolicLink(source)
                || !Files.isRegularFile(source, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("journal store is not a safe regular file: "
                    + source.getFileName());
        }
        if (Files.size(source) > MAX_FILE_BYTES) {
            throw new IOException("journal store exceeds 32 MiB: " + source.getFileName());
        }
        List<String> lines = Files.readAllLines(source, StandardCharsets.UTF_8);
        if (lines.size() > TradeEscrowJournal.MAX_ENTRIES) {
            throw new IOException("journal holds too many entries: " + lines.size());
        }
        List<TradeEscrowJournal.Entry> decoded = new ArrayList<>(lines.size());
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
            // duplicate deposits and phase legality (including both
            // confirmations before COMMIT_INTENT).
            return TradeEscrowJournal.restore(decoded);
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
        for (TradeEscrowJournal.Entry entry : journal.entries()) {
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
            TradeEscrowJournal check = loadFrom(temporary);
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
