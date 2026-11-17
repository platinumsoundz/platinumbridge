package com.platinum.core.community;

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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.logging.Logger;

/** Durable, one-active-request-per-member/guild intent and receipt store. */
public final class GuildBankRequestJournal {
    public enum Status { PREPARED, PROCESSING, COMMITTED, FAILED, CANCELLED, MANUAL_REVIEW }
    public record Request(TransactionId requestId, UUID memberId, UUID guildId, String action,
                          BigDecimal amount, Status status, long createdAtMillis,
                          long updatedAtMillis, String note) { }

    private static final int SCHEMA_VERSION = 1;
    private static final int MAXIMUM_REQUESTS = 2_000;
    private static final long MAXIMUM_FILE_BYTES = 2L * 1024L * 1024L;
    private static final BigDecimal MAXIMUM_AMOUNT = new BigDecimal("1000000000000.00");

    private final Path file;
    private final Logger logger;
    private final Map<String, Request> requests = new LinkedHashMap<>();
    private boolean available = true;

    public GuildBankRequestJournal(Path file, Logger logger) {
        this.file = Objects.requireNonNull(file, "file").toAbsolutePath().normalize();
        this.logger = Objects.requireNonNull(logger, "logger");
        load();
    }

    public synchronized boolean available() { return available; }
    public synchronized Request find(UUID memberId, UUID guildId) {
        if (memberId == null || guildId == null) return null;
        return requests.get(key(memberId, guildId));
    }
    public synchronized Request findByRequestId(TransactionId requestId) {
        if (requestId == null) return null;
        return requests.values().stream()
                .filter(request -> request.requestId().equals(requestId))
                .findFirst().orElse(null);
    }
    public synchronized List<Request> snapshot() { return List.copyOf(requests.values()); }

    public synchronized boolean begin(UUID memberId, UUID guildId, String action,
                                      BigDecimal amount, long nowMillis) {
        if (!available || memberId == null || guildId == null || nowMillis < 0L
                || !("deposit".equals(action) || "withdraw".equals(action))) return false;
        BigDecimal normalized;
        try { normalized = normalizeAmount(amount); }
        catch (IllegalArgumentException invalid) { return false; }
        String key = key(memberId, guildId);
        if (requests.containsKey(key)) return false;
        Map<String, Request> before = new LinkedHashMap<>(requests);
        pruneTerminalForCapacity();
        if (requests.size() >= MAXIMUM_REQUESTS) return false;
        TransactionId requestId = TransactionId.random("guild-bank");
        if (requests.values().stream().anyMatch(existing -> existing.requestId().equals(requestId))) return false;
        Request request = new Request(requestId, memberId, guildId,
                action, normalized, Status.PREPARED, nowMillis, nowMillis, "");
        requests.put(key, request);
        if (persist()) return true;
        requests.clear();
        requests.putAll(before);
        return false;
    }

    public synchronized boolean markProcessing(UUID memberId, UUID guildId, long now) {
        return transition(memberId, guildId, Status.PROCESSING, now, "");
    }
    public synchronized boolean markCommitted(UUID memberId, UUID guildId, long now) {
        return transition(memberId, guildId, Status.COMMITTED, now, "");
    }
    public synchronized boolean markFailed(UUID memberId, UUID guildId, long now, String note) {
        return transition(memberId, guildId, Status.FAILED, now, note);
    }
    public synchronized boolean markCancelled(UUID memberId, UUID guildId, long now) {
        return transition(memberId, guildId, Status.CANCELLED, now, "");
    }
    public synchronized boolean markManualReview(UUID memberId, UUID guildId, long now, String note) {
        return transition(memberId, guildId, Status.MANUAL_REVIEW, now, note);
    }

    /** Package-owned transition available only after the service verifies the exact transfer receipt. */
    synchronized boolean markCommittedAfterReceiptEvidence(UUID memberId, UUID guildId, long now, String note) {
        return transition(memberId, guildId, Status.COMMITTED, now, note, true);
    }

    public synchronized boolean clearTerminal(UUID memberId, UUID guildId) {
        if (!available || memberId == null || guildId == null) return false;
        String key = key(memberId, guildId);
        Request current = requests.get(key);
        if (current == null || !terminal(current.status())) return false;
        requests.remove(key);
        if (persist()) return true;
        requests.put(key, current);
        return false;
    }

    private boolean transition(UUID memberId, UUID guildId, Status next, long now, String note) {
        return transition(memberId, guildId, next, now, note, false);
    }

    private boolean transition(UUID memberId, UUID guildId, Status next, long now, String note,
                               boolean receiptEvidenceVerified) {
        if (!available || memberId == null || guildId == null || now < 0L) return false;
        String key = key(memberId, guildId);
        Request previous = requests.get(key);
        if (previous == null || now < previous.updatedAtMillis()
                || !allowed(previous.status(), next, receiptEvidenceVerified)) return false;
        requests.put(key, new Request(previous.requestId(), previous.memberId(), previous.guildId(),
                previous.action(), previous.amount(), next, previous.createdAtMillis(), now, safeNote(note)));
        if (persist()) return true;
        requests.put(key, previous);
        return false;
    }

    private static boolean allowed(Status current, Status next, boolean receiptEvidenceVerified) {
        if (receiptEvidenceVerified && current == Status.MANUAL_REVIEW && next == Status.COMMITTED) return true;
        if (next == Status.MANUAL_REVIEW) return current == Status.PREPARED || current == Status.PROCESSING;
        return switch (current) {
            case PREPARED -> next == Status.PROCESSING || next == Status.FAILED || next == Status.CANCELLED;
            case PROCESSING -> next == Status.COMMITTED || next == Status.FAILED;
            case COMMITTED, FAILED, CANCELLED, MANUAL_REVIEW -> false;
        };
    }

    private void load() {
        if (!isSafePath(file)) { failClosed("Guild Bank request journal path is unsafe."); return; }
        if (!Files.exists(file, LinkOption.NOFOLLOW_LINKS)) return;
        try {
            if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)
                    || Files.size(file) > MAXIMUM_FILE_BYTES) {
                throw new IOException("Guild Bank request journal is not a bounded regular file.");
            }
            YamlConfiguration yaml = new YamlConfiguration();
            try { yaml.loadFromString(new String(SafeFileIO.readRegularFileNoFollow(file, MAXIMUM_FILE_BYTES),
                    java.nio.charset.StandardCharsets.UTF_8)); }
            catch (InvalidConfigurationException invalid) {
                throw new IOException("Guild Bank request journal YAML is invalid.", invalid);
            }
            if (yaml.getInt("schema-version", -1) != SCHEMA_VERSION) {
                throw new IOException("Unsupported Guild Bank request journal schema.");
            }
            ConfigurationSection root = yaml.getConfigurationSection("requests");
            if (root == null && yaml.contains("requests")) {
                throw new IOException("Guild Bank request journal root is invalid.");
            }
            if (root != null) {
                if (root.getKeys(false).size() > MAXIMUM_REQUESTS) {
                    throw new IOException("Guild Bank request journal exceeds its record limit.");
                }
                for (String key : root.getKeys(false)) {
                    ConfigurationSection section = root.getConfigurationSection(key);
                    if (section == null) throw new IOException("Invalid Guild Bank request: " + key);
                    TransactionId requestId = TransactionId.parse(section.getString("request-id", ""));
                    UUID memberId = UUID.fromString(section.getString("member-id", ""));
                    UUID guildId = UUID.fromString(section.getString("guild-id", ""));
                    String action = section.getString("action", "");
                    BigDecimal amount = normalizeAmount(new BigDecimal(section.getString("amount", "")));
                    Status status = Status.valueOf(section.getString("status", ""));
                    long created = section.getLong("created-at", -1L);
                    long updated = section.getLong("updated-at", -1L);
                    String note = section.getString("note", "");
                    if (!requestId.namespace().equals("guild-bank") || !key.equals(key(memberId, guildId))
                            || requests.values().stream().anyMatch(existing -> existing.requestId().equals(requestId))
                            || !("deposit".equals(action) || "withdraw".equals(action))
                            || created < 0L || updated < created || note == null || note.length() > 256) {
                        throw new IOException("Guild Bank request failed validation: " + key);
                    }
                    requests.put(key, new Request(requestId, memberId, guildId, action, amount,
                            status, created, updated, note));
                }
            }
        } catch (Exception failure) {
            requests.clear();
            failClosed("Guild Bank request journal is unavailable; transfers are disabled. "
                    + failure.getMessage());
        }
    }

    private boolean persist() {
        if (!available || !isSafePath(file)) {
            failClosed("Guild Bank request journal path became unsafe.");
            return false;
        }
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("schema-version", SCHEMA_VERSION);
        for (Map.Entry<String, Request> stored : requests.entrySet()) {
            Request request = stored.getValue();
            String root = "requests." + stored.getKey();
            yaml.set(root + ".request-id", request.requestId().toString());
            yaml.set(root + ".member-id", request.memberId().toString());
            yaml.set(root + ".guild-id", request.guildId().toString());
            yaml.set(root + ".action", request.action());
            yaml.set(root + ".amount", request.amount().toPlainString());
            yaml.set(root + ".status", request.status().name());
            yaml.set(root + ".created-at", request.createdAtMillis());
            yaml.set(root + ".updated-at", request.updatedAtMillis());
            yaml.set(root + ".note", request.note());
        }
        try {
            if (yaml.saveToString().getBytes(java.nio.charset.StandardCharsets.UTF_8).length
                    > MAXIMUM_FILE_BYTES) throw new IOException("Guild Bank request journal exceeds its size limit.");
            AtomicConfigStore.save(file.toFile(), yaml);
            return true;
        } catch (IOException | RuntimeException failure) {
            failClosed("Could not persist Guild Bank request journal: " + failure.getMessage());
            return false;
        }
    }

    private void pruneTerminalForCapacity() {
        if (requests.size() < MAXIMUM_REQUESTS) return;
        List<String> keys = requests.entrySet().stream()
                .filter(entry -> terminal(entry.getValue().status()))
                .sorted(java.util.Comparator.comparingLong(entry -> entry.getValue().updatedAtMillis()))
                .map(Map.Entry::getKey).toList();
        for (String key : keys) {
            if (requests.size() < MAXIMUM_REQUESTS) break;
            requests.remove(key);
        }
    }

    private void failClosed(String message) {
        available = false;
        logger.severe("[Guild Bank] " + message);
    }
    private static BigDecimal normalizeAmount(BigDecimal amount) {
        if (amount == null) throw new IllegalArgumentException("Guild Bank amount is required.");
        BigDecimal normalized;
        try { normalized = amount.setScale(2, RoundingMode.UNNECESSARY); }
        catch (ArithmeticException invalidScale) {
            throw new IllegalArgumentException("Guild Bank amount has more than two decimal places.", invalidScale);
        }
        if (normalized.signum() <= 0 || normalized.compareTo(MAXIMUM_AMOUNT) > 0) {
            throw new IllegalArgumentException("Guild Bank amount is outside safe bounds.");
        }
        return normalized;
    }
    private static String safeNote(String note) {
        if (note == null || note.isBlank()) return "";
        String clean = note.trim();
        return clean.length() > 256 ? clean.substring(0, 256) : clean;
    }
    private static boolean terminal(Status status) {
        return status == Status.COMMITTED || status == Status.FAILED || status == Status.CANCELLED;
    }
    private static String key(UUID memberId, UUID guildId) {
        return memberId + "_" + guildId;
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
