package com.platinum.core.review;

import com.platinum.core.review.OperatorReviewAcknowledgement.Ack;
import com.platinum.core.review.OperatorReviewAcknowledgement.View;
import com.platinum.core.review.OperatorReviewEscalation.Item;
import com.platinum.core.review.OperatorReviewEscalation.Plan;
import com.platinum.core.review.OperatorReviewQueue.Source;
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
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * File-backed persistence for operator review acknowledgements
 * ({@link OperatorReviewAcknowledgement}): one strict canonical
 * {@code PB-ORACK/1} line per live ack, so a restart does not make
 * two operators chase the same entry. Pure Java I/O, no Bukkit/Paper
 * types and no 5 Sleeves coupling (standalone PlatinumBridge); the
 * operator menu/command wiring belongs to the full tree and must
 * keep this I/O off the server tick thread. Trading stays disabled
 * for public use until full-tree acceptance.
 *
 * <p>Safety contract, mirroring the other review stores:
 * <ul>
 *   <li>An ack is still seen-only: persisting one resolves, delivers,
 *       returns and replays nothing ({@code resolvesEntry} /
 *       {@code mayAutoReplay} stay enforced false in the view), and
 *       it expires on schedule whether or not the server restarts.</li>
 *   <li>{@link #acknowledge} validates the new ack against the
 *       current escalation plan through
 *       {@link OperatorReviewAcknowledgement#view} itself (item must
 *       be in the plan, lifetime capped by urgency, future-dated
 *       acks refused), so store and view cannot drift. A second live
 *       ack for one entry fails closed; only the acking operator
 *       may release their ack early.</li>
 *   <li>Persist-before-report with rollback: every mutation is
 *       written (temp file, forced to disk, re-parsed and compared,
 *       atomic replace, previous valid file kept as {@code .bak})
 *       before it is reported; a failed write restores the exact
 *       prior in-memory set and throws.</li>
 *   <li>Loading fails closed and prunes expired acks: corrupt,
 *       duplicated, over-long (beyond the absolute 24h cap),
 *       future-dated or non-canonical records are corruption, never
 *       best-effort parsed. A corrupt or missing primary falls back
 *       to a valid backup; both corrupt (or a symlink/non-regular
 *       file) throws instead of starting empty. Acks are current
 *       state, not an audit history, so a valid primary wins over
 *       the backup; the worst case of backup recovery is a released
 *       ack reappearing until its bounded expiry, which can only
 *       quiet a reminder, never resolve an entry.</li>
 *   <li>Bounded: at most
 *       {@link OperatorReviewAcknowledgement#MAX_ITEMS} acks and
 *       1 MiB.</li>
 * </ul>
 *
 * <p>All public methods are synchronized.
 */
public final class OperatorReviewAcknowledgementStore {

    private static final long MAX_FILE_BYTES = 1024L * 1024L;
    private static final int MAX_LINE_CHARS = 512;
    private static final String HEADER = "PB-ORACK/1";
    private static final Comparator<Ack> ORDER = Comparator
            .comparing((Ack ack) -> ack.source().name())
            .thenComparing(ack -> ack.id().toString());

    private final Path file;
    private List<Ack> acks;
    private final boolean recoveredFromBackup;

    public OperatorReviewAcknowledgementStore(Path file, long nowMillis)
            throws IOException {
        this.file = Objects.requireNonNull(file, "file")
                .toAbsolutePath().normalize();
        if (nowMillis < 0L) {
            throw new IllegalArgumentException("now must be >= 0");
        }
        Path backup = backupPath();
        boolean primaryExists = Files.exists(this.file,
                LinkOption.NOFOLLOW_LINKS);
        boolean backupExists = Files.exists(backup,
                LinkOption.NOFOLLOW_LINKS);
        List<Ack> loaded = List.of();
        boolean recovered = false;
        if (!primaryExists && backupExists) {
            loaded = loadFrom(backup, nowMillis);
            recovered = true;
        } else if (primaryExists) {
            try {
                loaded = loadFrom(this.file, nowMillis);
            } catch (IOException primaryFailure) {
                if (!backupExists) {
                    throw primaryFailure;
                }
                try {
                    loaded = loadFrom(backup, nowMillis);
                } catch (IOException backupFailure) {
                    backupFailure.addSuppressed(primaryFailure);
                    throw backupFailure;
                }
                recovered = true;
            }
        }
        // Expired acks resurface their item; they are dropped on
        // load and the drop becomes durable on the next mutation.
        this.acks = liveOnly(loaded, nowMillis);
        this.recoveredFromBackup = recovered;
    }

    /** True when the backup supplied the loaded acks. */
    public boolean recoveredFromBackup() {
        return recoveredFromBackup;
    }

    public synchronized int size() {
        return acks.size();
    }

    /** Live acks as loaded/last mutated, in deterministic order. */
    public synchronized List<Ack> acks() {
        return acks;
    }

    /**
     * Validate {@code ack} against {@code plan} and persist it
     * before reporting. Expired stored acks are pruned in the same
     * write. Throws (persisting nothing) for an item not in the
     * plan, an already-expired or over-cap or future-dated ack, or
     * a duplicate live ack for the entry.
     */
    public synchronized void acknowledge(Plan plan, Ack ack, long nowMillis)
            throws IOException {
        Objects.requireNonNull(plan, "plan");
        Objects.requireNonNull(ack, "ack");
        if (nowMillis < 0L) {
            throw new IllegalArgumentException("now must be >= 0");
        }
        if (ack.expiresAtMillis() <= nowMillis) {
            throw new IllegalArgumentException(
                    "acknowledgement is already expired; nothing to store");
        }
        // Reuse the view's own validation for this ack (plan
        // membership, urgency cap, clock skew) so they cannot drift.
        View view = OperatorReviewAcknowledgement.view(
                plan, List.of(ack), nowMillis);
        boolean inPlan = false;
        for (Item item : view.acknowledged()) {
            if (item.source() == ack.source()
                    && item.id().equals(ack.id())) {
                inPlan = true;
            }
        }
        if (!inPlan) {
            throw new IllegalArgumentException(
                    "acknowledgement is for an item not in the current"
                            + " plan; stale acks are never stored");
        }
        List<Ack> next = new ArrayList<>(liveOnly(acks, nowMillis));
        for (Ack existing : next) {
            if (existing.source() == ack.source()
                    && existing.id().equals(ack.id())) {
                throw new IllegalArgumentException(
                        "duplicate acknowledgement for one entry;"
                                + " follow-up ownership must be unambiguous");
            }
        }
        if (next.size() >= OperatorReviewAcknowledgement.MAX_ITEMS) {
            throw new IllegalArgumentException(
                    "too many acknowledgements");
        }
        next.add(ack);
        replace(next, nowMillis);
    }

    /**
     * Release a live ack early. Only the acking operator may do so;
     * releasing an absent ack is an idempotent no-op. Returns true
     * when an ack was removed (and persisted before reporting).
     */
    public synchronized boolean release(Source source, UUID id,
                                        UUID operatorId, long nowMillis)
            throws IOException {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(operatorId, "operatorId");
        if (nowMillis < 0L) {
            throw new IllegalArgumentException("now must be >= 0");
        }
        List<Ack> next = new ArrayList<>();
        boolean removed = false;
        for (Ack existing : liveOnly(acks, nowMillis)) {
            if (existing.source() == source && existing.id().equals(id)) {
                if (!existing.operatorId().equals(operatorId)) {
                    throw new IllegalArgumentException(
                            "only the acking operator may release an"
                                    + " acknowledgement early");
                }
                removed = true;
            } else {
                next.add(existing);
            }
        }
        if (!removed) {
            return false;
        }
        replace(next, nowMillis);
        return true;
    }

    /**
     * Drop expired acks durably; returns how many were pruned.
     * A no-op (nothing expired) writes nothing.
     */
    public synchronized int pruneExpired(long nowMillis) throws IOException {
        if (nowMillis < 0L) {
            throw new IllegalArgumentException("now must be >= 0");
        }
        List<Ack> next = liveOnly(acks, nowMillis);
        int pruned = acks.size() - next.size();
        if (pruned == 0) {
            return 0;
        }
        replace(next, nowMillis);
        return pruned;
    }

    private void replace(List<Ack> next, long nowMillis) throws IOException {
        List<Ack> sorted = new ArrayList<>(next);
        sorted.sort(ORDER);
        List<Ack> before = acks;
        acks = List.copyOf(sorted);
        try {
            persist(nowMillis);
        } catch (IOException failure) {
            acks = before;
            throw failure;
        }
    }

    private static List<Ack> liveOnly(List<Ack> all, long nowMillis) {
        List<Ack> live = new ArrayList<>();
        for (Ack ack : all) {
            if (ack.expiresAtMillis() > nowMillis) {
                live.add(ack);
            }
        }
        live.sort(ORDER);
        return List.copyOf(live);
    }

    static String encode(Ack ack) {
        return HEADER + '|' + ack.source() + '|' + ack.id()
                + '|' + ack.operatorId() + '|' + ack.ackedAtMillis()
                + '|' + ack.expiresAtMillis();
    }

    static Ack decode(String line, long nowMillis) {
        if (line == null || line.length() > MAX_LINE_CHARS) {
            throw new IllegalArgumentException(
                    "null or oversized acknowledgement line");
        }
        String[] parts = line.split("\\|", -1);
        if (parts.length != 6 || !HEADER.equals(parts[0])) {
            throw new IllegalArgumentException(
                    "not a PB-ORACK/1 record");
        }
        try {
            Ack ack = new Ack(Source.valueOf(parts[1]),
                    canonicalUuid(parts[2]), canonicalUuid(parts[3]),
                    Long.parseLong(parts[4]), Long.parseLong(parts[5]));
            if (!encode(ack).equals(line)) {
                throw new IllegalArgumentException(
                        "non-canonical acknowledgement record");
            }
            if (ack.expiresAtMillis() - ack.ackedAtMillis()
                    > OperatorReviewAcknowledgement.MAX_REMIND_ACK_MILLIS) {
                throw new IllegalArgumentException(
                        "acknowledgement lifetime exceeds the absolute cap");
            }
            if (ack.ackedAtMillis() > nowMillis
                    + OperatorReviewAcknowledgement.MAX_CLOCK_SKEW_MILLIS) {
                throw new IllegalArgumentException(
                        "acknowledgement is future-dated beyond clock skew");
            }
            return ack;
        } catch (IllegalArgumentException corrupt) {
            throw new IllegalArgumentException(
                    "corrupt acknowledgement record", corrupt);
        }
    }

    private static UUID canonicalUuid(String text) {
        UUID uuid = UUID.fromString(text);
        if (!uuid.toString().equals(text)) {
            throw new IllegalArgumentException("non-canonical uuid");
        }
        return uuid;
    }

    private List<Ack> loadFrom(Path source, long nowMillis)
            throws IOException {
        if (Files.isSymbolicLink(source)
                || !Files.isRegularFile(source, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException(
                    "acknowledgement store is not a safe regular file: "
                            + source.getFileName());
        }
        if (Files.size(source) > MAX_FILE_BYTES) {
            throw new IOException(
                    "acknowledgement store exceeds 1 MiB: "
                            + source.getFileName());
        }
        List<String> lines = Files.readAllLines(source,
                StandardCharsets.UTF_8);
        if (lines.size() > OperatorReviewAcknowledgement.MAX_ITEMS) {
            throw new IOException(
                    "acknowledgement store holds too many acks: "
                            + lines.size());
        }
        List<Ack> decoded = new ArrayList<>(lines.size());
        Set<String> seen = new HashSet<>();
        for (String line : lines) {
            Ack ack;
            try {
                ack = decode(line, nowMillis);
            } catch (IllegalArgumentException corrupt) {
                throw new IOException(
                        "corrupt acknowledgement record in "
                                + source.getFileName(), corrupt);
            }
            if (!seen.add(ack.source().name() + ":" + ack.id())) {
                throw new IOException(
                        "duplicate acknowledgement in "
                                + source.getFileName());
            }
            decoded.add(ack);
        }
        decoded.sort(ORDER);
        return List.copyOf(decoded);
    }

    private void persist(long nowMillis) throws IOException {
        Path parent = file.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
        Path backup = backupPath();
        if (Files.isSymbolicLink(file) || Files.isSymbolicLink(temporary)
                || Files.isSymbolicLink(backup)) {
            throw new IOException(
                    "acknowledgement store paths must not be symbolic links");
        }
        StringBuilder content = new StringBuilder();
        for (Ack ack : acks) {
            content.append(encode(ack)).append('\n');
        }
        byte[] bytes = content.toString().getBytes(StandardCharsets.UTF_8);
        if (bytes.length > MAX_FILE_BYTES) {
            throw new IOException(
                    "acknowledgement store would exceed 1 MiB");
        }
        try {
            Files.write(temporary, bytes, StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING,
                    StandardOpenOption.WRITE);
            try (FileChannel channel = FileChannel.open(temporary,
                    StandardOpenOption.WRITE)) {
                channel.force(true);
            }
            if (!loadFrom(temporary, nowMillis).equals(acks)) {
                throw new IOException(
                        "persisted acknowledgements do not match"
                                + " in-memory state");
            }
            if (Files.exists(file, LinkOption.NOFOLLOW_LINKS)) {
                boolean primaryValid = true;
                try {
                    loadFrom(file, nowMillis);
                } catch (IOException corruptPrimary) {
                    primaryValid = false;
                }
                if (primaryValid) {
                    Files.copy(file, backup,
                            StandardCopyOption.REPLACE_EXISTING);
                }
            }
            try {
                Files.move(temporary, file,
                        StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException unsupported) {
                Files.move(temporary, file,
                        StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private Path backupPath() {
        return file.resolveSibling(file.getFileName() + ".bak");
    }
}
