package com.platinum.core.review;

import com.platinum.core.review.OperatorReviewQueue.Entry;
import com.platinum.core.review.OperatorReviewQueue.Source;
import com.platinum.core.review.OperatorReviewResolution.Decision;
import com.platinum.core.review.OperatorReviewResolution.DecisionRequest;
import com.platinum.core.review.OperatorReviewResolution.Outcome;
import com.platinum.core.review.OperatorReviewResolution.Proposal;
import com.platinum.core.review.OperatorReviewResolution.ProposalKind;
import com.platinum.core.review.OperatorReviewResolution.Status;
import com.platinum.core.review.OperatorReviewResolutionLedger.AuditEntry;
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
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * File-backed persistence adapter for
 * {@link OperatorReviewResolutionLedger}: one {@code PB-ORRL/1} line
 * per audit entry, append-ordered, whole hash chain and decision
 * semantics re-verified on every load via
 * {@link OperatorReviewResolutionLedger#restore}. Pure Java I/O, no
 * Bukkit/Paper types and no 5 Sleeves coupling (standalone
 * PlatinumBridge); the operator menu/command wiring belongs to the
 * full tree and must keep this I/O off the server tick thread.
 * Trading stays disabled for public use until full-tree acceptance.
 *
 * <p>Safety contract, mirroring the recovery/escrow journal stores:
 * <ul>
 *   <li>Append-before-report: a decision that appends to the audit is
 *       written (temp file, forced to disk, re-parsed and
 *       chain-verified, atomic replace, previous valid file kept as
 *       {@code .bak}) before its outcome is returned, so
 *       {@code coordinatorMustApply} is only ever reported for a
 *       resolution the disk already holds. On write failure the
 *       in-memory ledger rolls back and the outcome is not reported:
 *       memory never claims a resolution the disk does not hold, and
 *       the exactly-once slot is not consumed by an unpersisted
 *       approval. Outcomes that append nothing (exact retry,
 *       audit-full) need no write and never authorise applying
 *       anything.</li>
 *   <li>Loading fails closed: corrupt primary falls back to a valid
 *       backup; both corrupt (or a symlink/non-regular file) throws
 *       instead of starting an empty ledger that would resurrect
 *       already-resolved entries. A missing or rolled-back primary
 *       (a strict prefix of the backup, including an empty/truncated
 *       file) recovers the newer backup; a primary and backup that
 *       diverge (neither is a prefix of the other) throw rather than
 *       silently choosing one history. A corrupt backup beside a
 *       valid primary is ignored and repaired on the next persist.</li>
 *   <li>Bounded: at most the configured audit cap (default
 *       {@link OperatorReviewResolutionLedger#DEFAULT_MAX_AUDIT_ENTRIES},
 *       hard max {@link OperatorReviewResolutionLedger#MAX_AUDIT_ENTRIES})
 *       entries and 32 MiB; a full ledger rejects new decisions
 *       rather than rotating/truncating history silently.</li>
 *   <li>Record format is strict: exact field count, canonical
 *       UUID/enum/number/hash spellings, clean state/reason fields;
 *       anything else is corruption, never best-effort parsed. The
 *       ledger invariants survive the round trip: REPLAY_HANDOFF is
 *       never an approved/persisted terminal, evidence and
 *       exactly-once terminal semantics are re-validated on load
 *       (four-eyes is enforced at resolve time, before persisting;
 *       severity is not stored in the audit).</li>
 * </ul>
 *
 * <p>All public methods are synchronized.
 */
public final class OperatorReviewResolutionLedgerStore {

    private static final long MAX_FILE_BYTES = 32L * 1024L * 1024L;
    private static final int MAX_LINE_CHARS = 2_048;
    private static final String HEADER = "PB-ORRL/1";

    private final Path file;
    private final int maxAuditEntries;
    private OperatorReviewResolutionLedger ledger;
    private final boolean recoveredFromBackup;

    public OperatorReviewResolutionLedgerStore(Path file) throws IOException {
        this(file, OperatorReviewResolutionLedger.DEFAULT_MAX_AUDIT_ENTRIES);
    }

    public OperatorReviewResolutionLedgerStore(Path file, int maxAuditEntries)
            throws IOException {
        this.file = Objects.requireNonNull(file, "file").toAbsolutePath().normalize();
        // Constructor validates the cap bounds.
        OperatorReviewResolutionLedger empty =
                new OperatorReviewResolutionLedger(maxAuditEntries);
        this.maxAuditEntries = maxAuditEntries;
        Path backup = backupPath();
        boolean primaryExists = Files.exists(this.file, LinkOption.NOFOLLOW_LINKS);
        boolean backupExists = Files.exists(backup, LinkOption.NOFOLLOW_LINKS);
        OperatorReviewResolutionLedger loaded = empty;
        boolean recovered = false;
        if (!primaryExists && backupExists) {
            // Deleted primary must not resurrect resolved entries.
            loaded = loadFrom(backup);
            recovered = true;
        } else if (primaryExists) {
            try {
                loaded = loadFrom(this.file);
            } catch (IOException primaryFailure) {
                if (!backupExists) {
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
            if (!recovered && backupExists) {
                OperatorReviewResolutionLedger backupLedger = null;
                try {
                    backupLedger = loadFrom(backup);
                } catch (IOException corruptBackup) {
                    // Valid primary is the truth; next persist repairs .bak.
                    backupLedger = null;
                }
                if (backupLedger != null
                        && !isPrefix(backupLedger.audit(), loaded.audit())) {
                    if (isPrefix(loaded.audit(), backupLedger.audit())) {
                        // Primary was rolled back/truncated behind the
                        // backup: the backup is the newer history.
                        loaded = backupLedger;
                        recovered = true;
                    } else {
                        throw new IOException(
                                "resolution ledger and backup diverge: "
                                        + this.file.getFileName());
                    }
                }
            }
        }
        this.ledger = loaded;
        this.recoveredFromBackup = recovered;
    }

    /** True when the backup supplied the loaded history. */
    public boolean recoveredFromBackup() {
        return recoveredFromBackup;
    }

    public synchronized int size() {
        return ledger.audit().size();
    }

    public synchronized List<AuditEntry> audit() {
        return ledger.audit();
    }

    public synchronized Optional<AuditEntry> terminalResolution(Source source, UUID id) {
        return ledger.terminalResolution(source, id);
    }

    /**
     * Evaluate, audit and persist one decision; the outcome is only
     * reported after the audit append is durable. A failed write
     * rolls the in-memory ledger back and throws, so the caller must
     * not apply anything for that attempt.
     */
    public synchronized Outcome resolve(Entry entry, Proposal proposal,
                                        DecisionRequest request, long nowMillis)
            throws IOException {
        List<AuditEntry> before = ledger.audit();
        Outcome outcome;
        try {
            outcome = ledger.resolve(entry, proposal, request, nowMillis);
        } catch (RuntimeException illegal) {
            ledger = OperatorReviewResolutionLedger.restore(before, maxAuditEntries);
            throw illegal;
        }
        if (ledger.audit().size() == before.size()) {
            // Exact retry / audit-full / conflict against a full audit:
            // nothing appended, nothing to persist, and such outcomes
            // never carry coordinatorMustApply.
            return outcome;
        }
        try {
            persist();
        } catch (IOException failure) {
            ledger = OperatorReviewResolutionLedger.restore(before, maxAuditEntries);
            throw failure;
        }
        return outcome;
    }

    private static boolean isPrefix(List<AuditEntry> prefix, List<AuditEntry> full) {
        return prefix.size() <= full.size()
                && full.subList(0, prefix.size()).equals(prefix);
    }

    static String encode(AuditEntry entry) {
        return HEADER + '|' + entry.seq() + '|' + entry.source() + '|' + entry.id()
                + '|' + entry.expectedState() + '|' + entry.kind()
                + '|' + entry.decision() + '|' + entry.proposerId()
                + '|' + entry.operatorId() + '|'
                + (entry.evidenceFingerprint() == null
                        ? "none" : entry.evidenceFingerprint())
                + '|' + entry.status() + '|' + entry.code() + '|' + entry.reason()
                + '|' + entry.atMillis() + '|' + entry.prevHash() + '|' + entry.hash();
    }

    static AuditEntry decode(String line) {
        if (line == null || line.length() > MAX_LINE_CHARS) {
            throw new IllegalArgumentException("null or oversized ledger line");
        }
        String[] parts = line.split("\\|", -1);
        if (parts.length != 16 || !HEADER.equals(parts[0])) {
            throw new IllegalArgumentException("not a PB-ORRL/1 record");
        }
        try {
            long seq = Long.parseLong(parts[1]);
            Source source = Source.valueOf(parts[2]);
            UUID id = canonicalUuid(parts[3]);
            ProposalKind kind = ProposalKind.valueOf(parts[5]);
            Decision decision = Decision.valueOf(parts[6]);
            UUID proposerId = canonicalUuid(parts[7]);
            UUID operatorId = canonicalUuid(parts[8]);
            String evidence = "none".equals(parts[9]) ? null : parts[9];
            Status status = Status.valueOf(parts[10]);
            long atMillis = Long.parseLong(parts[13]);
            AuditEntry entry = new AuditEntry(seq, source, id, parts[4], kind,
                    decision, proposerId, operatorId, evidence, status, parts[11],
                    parts[12], atMillis, parts[14], parts[15]);
            OperatorReviewResolutionLedger.validateFields(entry);
            if (!encode(entry).equals(line)) {
                throw new IllegalArgumentException("non-canonical ledger record");
            }
            return entry;
        } catch (IllegalArgumentException corrupt) {
            throw new IllegalArgumentException("corrupt ledger record", corrupt);
        }
    }

    private static UUID canonicalUuid(String text) {
        UUID uuid = UUID.fromString(text);
        if (!uuid.toString().equals(text)) {
            throw new IllegalArgumentException("non-canonical uuid");
        }
        return uuid;
    }

    private OperatorReviewResolutionLedger loadFrom(Path source) throws IOException {
        if (Files.isSymbolicLink(source)
                || !Files.isRegularFile(source, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("resolution ledger is not a safe regular file: "
                    + source.getFileName());
        }
        if (Files.size(source) > MAX_FILE_BYTES) {
            throw new IOException(
                    "resolution ledger exceeds 32 MiB: " + source.getFileName());
        }
        List<String> lines = Files.readAllLines(source, StandardCharsets.UTF_8);
        if (lines.size() > maxAuditEntries) {
            throw new IOException(
                    "resolution ledger holds too many entries: " + lines.size());
        }
        List<AuditEntry> decoded = new ArrayList<>(lines.size());
        for (String line : lines) {
            try {
                decoded.add(decode(line));
            } catch (IllegalArgumentException corrupt) {
                throw new IOException("corrupt ledger record in "
                        + source.getFileName(), corrupt);
            }
        }
        try {
            // Whole-chain verification: sequence, hashes, field shape
            // and decision semantics (never-approved replay, evidence,
            // exactly-once terminal, conflict-after-terminal only).
            return OperatorReviewResolutionLedger.restore(decoded, maxAuditEntries);
        } catch (IllegalArgumentException corrupt) {
            throw new IOException("ledger chain failed verification in "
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
            throw new IOException("resolution ledger paths must not be symbolic links");
        }
        StringBuilder content = new StringBuilder();
        for (AuditEntry entry : ledger.audit()) {
            content.append(encode(entry)).append('\n');
        }
        byte[] bytes = content.toString().getBytes(StandardCharsets.UTF_8);
        if (bytes.length > MAX_FILE_BYTES) {
            throw new IOException("resolution ledger would exceed 32 MiB");
        }
        try {
            Files.write(temporary, bytes, StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);
            try (FileChannel channel = FileChannel.open(temporary, StandardOpenOption.WRITE)) {
                channel.force(true);
            }
            OperatorReviewResolutionLedger check = loadFrom(temporary);
            if (!check.audit().equals(ledger.audit())) {
                throw new IOException(
                        "persisted ledger does not match in-memory state");
            }
            if (Files.exists(file, LinkOption.NOFOLLOW_LINKS)) {
                List<AuditEntry> primaryAudit = null;
                try {
                    primaryAudit = loadFrom(file).audit();
                } catch (IOException corruptPrimary) {
                    primaryAudit = null;
                }
                if (primaryAudit != null && backupMayBeOverwritten(primaryAudit)) {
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

    /**
     * The backup may only be replaced by a primary that extends it
     * (or when the backup is missing/corrupt and the copy repairs
     * it). After recovering a rolled-back primary from a newer
     * backup, copying that short primary over the backup before the
     * atomic replace would open a crash window that loses history.
     */
    private boolean backupMayBeOverwritten(List<AuditEntry> primaryAudit) {
        Path backup = backupPath();
        if (!Files.exists(backup, LinkOption.NOFOLLOW_LINKS)) {
            return true;
        }
        try {
            return isPrefix(loadFrom(backup).audit(), primaryAudit);
        } catch (IOException corruptBackup) {
            return true;
        }
    }

    private Path backupPath() {
        return file.resolveSibling(file.getFileName() + ".bak");
    }
}
