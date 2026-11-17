package com.platinum.core.forge;

import com.platinum.core.persistence.SafeFileIO;

import com.platinum.config.AtomicConfigStore;
import com.platinum.core.transaction.TransactionId;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.logging.Logger;

/** Durable, store-specific journal for paid Forge upgrades and compensation. */
public final class ForgeCompensationJournal {
    public enum Status {
        PREPARED, DEBITED, COMMITTING, COMPENSATION_PENDING,
        COMMITTED, REFUNDED, ABORTED, MANUAL_REVIEW
    }
    public record Entry(TransactionId transactionId, TransactionId refundTransactionId,
                        UUID playerId, String upgradeId, BigDecimal amount,
                        Status status, long createdAtMillis, long updatedAtMillis, String note) { }

    private static final int SCHEMA_VERSION = 1;
    private static final int MAXIMUM_RECORDS = 2_000;
    private static final long MAXIMUM_FILE_BYTES = 2L * 1024L * 1024L;
    private static final BigDecimal MAXIMUM_AMOUNT = new BigDecimal("1000000000000.00");

    private final Path file;
    private final Logger logger;
    private final Map<String, Entry> entries = new LinkedHashMap<>();
    private boolean available = true;

    public ForgeCompensationJournal(Path file, Logger logger) {
        this.file = Objects.requireNonNull(file, "file").toAbsolutePath().normalize();
        this.logger = Objects.requireNonNull(logger, "logger");
        load();
    }

    public synchronized boolean available() { return available; }
    public synchronized boolean hasUnresolved() {
        return entries.values().stream().anyMatch(entry -> !terminal(entry.status()));
    }
    public synchronized List<Entry> unresolved() {
        return entries.values().stream().filter(entry -> !terminal(entry.status()))
                .sorted(Comparator.comparingLong(Entry::createdAtMillis)).toList();
    }
    public synchronized List<Entry> snapshot() { return List.copyOf(entries.values()); }

    public synchronized boolean begin(TransactionId transactionId, TransactionId refundId,
                                       UUID playerId, String upgradeId, BigDecimal amount, long nowMillis) {
        if (!available || transactionId == null || refundId == null || playerId == null
                || upgradeId == null || !upgradeId.matches("[a-z0-9][a-z0-9._-]{0,63}")
                || !transactionId.namespace().equals("forge")
                || !refundId.equals(ForgeTransactionService.refundTransactionId(transactionId))
                || nowMillis < 0L) return false;
        BigDecimal normalized;
        try { normalized = normalizeAmount(amount); }
        catch (IllegalArgumentException invalid) { return false; }
        String key = transactionId.toString();
        if (entries.containsKey(key)) return false;
        Map<String, Entry> before = new LinkedHashMap<>(entries);
        pruneTerminalForCapacity();
        if (entries.size() >= MAXIMUM_RECORDS) return false;
        entries.put(key, new Entry(transactionId, refundId, playerId, upgradeId, normalized,
                Status.PREPARED, nowMillis, nowMillis, ""));
        if (persist()) return true;
        entries.clear();
        entries.putAll(before);
        return false;
    }

    public synchronized boolean markDebited(TransactionId id, long now) {
        return transition(id, Status.DEBITED, now, "");
    }
    public synchronized boolean markCommitting(TransactionId id, long now) {
        return transition(id, Status.COMMITTING, now, "");
    }
    public synchronized boolean markCommitted(TransactionId id, long now) {
        return transition(id, Status.COMMITTED, now, "");
    }
    public synchronized boolean markAborted(TransactionId id, long now, String note) {
        return transition(id, Status.ABORTED, now, note);
    }
    public synchronized boolean markCompensationPending(TransactionId id, long now, String note) {
        return transition(id, Status.COMPENSATION_PENDING, now, note);
    }
    public synchronized boolean markRefunded(TransactionId id, long now) {
        return transition(id, Status.REFUNDED, now, "");
    }
    public synchronized boolean markManualReview(TransactionId id, long now, String note) {
        return transition(id, Status.MANUAL_REVIEW, now, note);
    }

    /** Package-owned transition available only after the service verifies the exact refund receipt. */
    synchronized boolean markRefundedAfterReceiptEvidence(TransactionId id, long now, String note) {
        return transition(id, Status.REFUNDED, now, note, true);
    }

    private boolean transition(TransactionId id, Status next, long now, String note) {
        return transition(id, next, now, note, false);
    }

    private boolean transition(TransactionId id, Status next, long now, String note, boolean receiptEvidenceVerified) {
        if (!available || id == null || now < 0L) return false;
        String key = id.toString();
        Entry previous = entries.get(key);
        if (previous == null || now < previous.updatedAtMillis()
                || !allowed(previous.status(), next, receiptEvidenceVerified)) return false;
        entries.put(key, new Entry(previous.transactionId(), previous.refundTransactionId(),
                previous.playerId(), previous.upgradeId(), previous.amount(), next,
                previous.createdAtMillis(), now, safeNote(note)));
        if (persist()) return true;
        entries.put(key, previous);
        return false;
    }

    private static boolean allowed(Status current, Status next, boolean receiptEvidenceVerified) {
        if (receiptEvidenceVerified && current == Status.MANUAL_REVIEW && next == Status.REFUNDED) return true;
        if (next == Status.MANUAL_REVIEW) return !terminal(current) && current != Status.MANUAL_REVIEW;
        return switch (current) {
            case PREPARED -> next == Status.DEBITED || next == Status.ABORTED;
            case DEBITED -> next == Status.COMMITTING || next == Status.COMPENSATION_PENDING;
            case COMMITTING -> next == Status.COMMITTED || next == Status.COMPENSATION_PENDING;
            case COMPENSATION_PENDING -> next == Status.REFUNDED;
            case COMMITTED, REFUNDED, ABORTED, MANUAL_REVIEW -> false;
        };
    }

    private void load() {
        if (!isSafePath(file)) { failClosed("Forge compensation journal path is unsafe."); return; }
        if (!Files.exists(file, LinkOption.NOFOLLOW_LINKS)) return;
        try {
            if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)
                    || Files.size(file) > MAXIMUM_FILE_BYTES) {
                throw new IOException("Forge compensation journal is not a bounded regular file.");
            }
            YamlConfiguration yaml = new YamlConfiguration();
            try { yaml.loadFromString(new String(SafeFileIO.readRegularFileNoFollow(file, MAXIMUM_FILE_BYTES),
                    java.nio.charset.StandardCharsets.UTF_8)); }
            catch (InvalidConfigurationException invalid) {
                throw new IOException("Forge compensation journal YAML is invalid.", invalid);
            }
            if (yaml.getInt("schema-version", -1) != SCHEMA_VERSION) {
                throw new IOException("Unsupported Forge compensation journal schema.");
            }
            ConfigurationSection root = yaml.getConfigurationSection("operations");
            if (root == null && yaml.contains("operations")) {
                throw new IOException("Forge compensation journal operations root is invalid.");
            }
            if (root != null) {
                if (root.getKeys(false).size() > MAXIMUM_RECORDS) {
                    throw new IOException("Forge compensation journal exceeds its record limit.");
                }
                for (String key : root.getKeys(false)) {
                    ConfigurationSection section = root.getConfigurationSection(key);
                    if (section == null) throw new IOException("Invalid Forge operation record: " + key);
                    TransactionId tx = TransactionId.parse(section.getString("transaction-id", ""));
                    TransactionId refund = TransactionId.parse(section.getString("refund-transaction-id", ""));
                    UUID player = UUID.fromString(section.getString("player-id", ""));
                    String upgrade = section.getString("upgrade-id", "");
                    BigDecimal amount = normalizeAmount(new BigDecimal(section.getString("amount", "")));
                    Status status = Status.valueOf(section.getString("status", ""));
                    long created = section.getLong("created-at", -1L);
                    long updated = section.getLong("updated-at", -1L);
                    String note = section.getString("note", "");
                    if (!tx.namespace().equals("forge") || !tx.value().equals(key)
                            || !refund.equals(ForgeTransactionService.refundTransactionId(tx))
                            || !upgrade.matches("[a-z0-9][a-z0-9._-]{0,63}")
                            || created < 0L || updated < created || note == null || note.length() > 256) {
                        throw new IOException("Forge operation record failed validation: " + key);
                    }
                    entries.put(tx.toString(), new Entry(tx, refund, player, upgrade, amount,
                            status, created, updated, note));
                }
            }
        } catch (Exception failure) {
            entries.clear();
            failClosed("Forge compensation journal is unavailable; paid upgrades are disabled. "
                    + failure.getMessage());
        }
    }

    private boolean persist() {
        if (!available || !isSafePath(file)) {
            failClosed("Forge compensation journal path became unsafe.");
            return false;
        }
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("schema-version", SCHEMA_VERSION);
        for (Entry entry : entries.values()) {
            String root = "operations." + entry.transactionId().value();
            yaml.set(root + ".transaction-id", entry.transactionId().toString());
            yaml.set(root + ".refund-transaction-id", entry.refundTransactionId().toString());
            yaml.set(root + ".player-id", entry.playerId().toString());
            yaml.set(root + ".upgrade-id", entry.upgradeId());
            yaml.set(root + ".amount", entry.amount().toPlainString());
            yaml.set(root + ".status", entry.status().name());
            yaml.set(root + ".created-at", entry.createdAtMillis());
            yaml.set(root + ".updated-at", entry.updatedAtMillis());
            yaml.set(root + ".note", entry.note());
        }
        try {
            if (yaml.saveToString().getBytes(java.nio.charset.StandardCharsets.UTF_8).length
                    > MAXIMUM_FILE_BYTES) throw new IOException("Forge compensation journal exceeds its size limit.");
            AtomicConfigStore.save(file.toFile(), yaml);
            return true;
        } catch (IOException | RuntimeException failure) {
            failClosed("Could not persist Forge compensation journal: " + failure.getMessage());
            return false;
        }
    }

    private void pruneTerminalForCapacity() {
        if (entries.size() < MAXIMUM_RECORDS) return;
        List<String> keys = entries.entrySet().stream()
                .filter(entry -> terminal(entry.getValue().status()))
                .sorted(Comparator.comparingLong(entry -> entry.getValue().updatedAtMillis()))
                .map(Map.Entry::getKey).toList();
        for (String key : keys) {
            if (entries.size() < MAXIMUM_RECORDS) break;
            entries.remove(key);
        }
    }

    private void failClosed(String message) {
        available = false;
        logger.severe("[Forge] " + message);
    }
    private static BigDecimal normalizeAmount(BigDecimal amount) {
        if (amount == null) throw new IllegalArgumentException("Forge compensation amount is required.");
        BigDecimal normalized;
        try {
            normalized = amount.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException invalidScale) {
            throw new IllegalArgumentException("Forge compensation amount has more than two decimal places.", invalidScale);
        }
        if (normalized.signum() <= 0 || normalized.compareTo(MAXIMUM_AMOUNT) > 0) {
            throw new IllegalArgumentException("Forge compensation amount is outside safe bounds.");
        }
        return normalized;
    }
    private static String safeNote(String note) {
        if (note == null || note.isBlank()) return "";
        String clean = note.trim();
        return clean.length() > 256 ? clean.substring(0, 256) : clean;
    }
    private static boolean terminal(Status status) {
        return status == Status.COMMITTED || status == Status.REFUNDED || status == Status.ABORTED;
    }
    private static boolean isSafePath(Path path) {
        if (path == null) return false;
        Path current = path.toAbsolutePath().normalize();
        boolean first = true;
        while (current != null) {
            if (Files.isSymbolicLink(current)) return false;
            if (Files.exists(current, LinkOption.NOFOLLOW_LINKS)) {
                if (first && !Files.isRegularFile(current, LinkOption.NOFOLLOW_LINKS)) return false;
                if (!first && !Files.isDirectory(current, LinkOption.NOFOLLOW_LINKS)) return false;
            }
            first = false;
            current = current.getParent();
        }
        return true;
    }
}
