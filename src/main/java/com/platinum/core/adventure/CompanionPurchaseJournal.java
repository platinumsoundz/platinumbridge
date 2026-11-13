package com.platinum.core.adventure;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Bounded backup-protected purchase journal. Every state change is persisted
 * before it is published to callers; ambiguous purchases remain unresolved.
 */
public final class CompanionPurchaseJournal {
    private static final int SCHEMA = 1;
    private static final int MAX_FILE_BYTES = 8 * 1024 * 1024;
    private static final int MAX_RECORDS = 20_000;

    private final Path file;
    private final Path backup;
    private final Map<UUID, CompanionPurchaseRecord> records = new LinkedHashMap<>();

    public CompanionPurchaseJournal(JavaPlugin plugin) throws IOException {
        this(Objects.requireNonNull(plugin, "plugin").getDataFolder().toPath()
                .resolve("adventure").resolve("companion-purchases.yml"));
    }

    CompanionPurchaseJournal(Path path) throws IOException {
        file = Objects.requireNonNull(path, "path").toAbsolutePath().normalize();
        backup = file.resolveSibling(file.getFileName() + ".bak");
        if (!safePath(file)) throw new IOException("Companion purchase journal path is unsafe.");
        Files.createDirectories(file.getParent());
        if (Files.exists(file, LinkOption.NOFOLLOW_LINKS)) {
            try {
                load(file);
            } catch (IOException primaryFailure) {
                if (!Files.exists(backup, LinkOption.NOFOLLOW_LINKS) || !safeRegularFile(backup)) {
                    throw new IOException("Companion purchase journal is invalid and no safe backup exists.", primaryFailure);
                }
                records.clear();
                try {
                    Path corrupt = file.resolveSibling(file.getFileName() + ".corrupt");
                    if (Files.exists(corrupt, LinkOption.NOFOLLOW_LINKS)) {
                        if (!safeRegularFile(corrupt)) throw new IOException("Corrupt journal preservation path is unsafe.");
                        corrupt = file.resolveSibling(file.getFileName() + ".corrupt." + System.currentTimeMillis());
                    }
                    Files.move(file, corrupt, StandardCopyOption.ATOMIC_MOVE);
                    load(backup);
                    persist(records);
                } catch (IOException backupFailure) {
                    backupFailure.addSuppressed(primaryFailure);
                    throw new IOException("Companion purchase primary and backup are both invalid.", backupFailure);
                }
            }
        } else if (Files.exists(backup, LinkOption.NOFOLLOW_LINKS)) {
            load(backup);
            persist(records);
        }
    }

    public synchronized CompanionPurchaseRecord create(CompanionPurchaseRecord record) throws IOException {
        Objects.requireNonNull(record, "record");
        if (record.status() != CompanionPurchaseRecord.Status.PREPARED) {
            throw new IllegalArgumentException("A new purchase must start in PREPARED state.");
        }
        if (records.containsKey(record.purchaseId())) throw new IllegalArgumentException("Duplicate purchase ID.");
        if (records.size() >= MAX_RECORDS) throw new IOException("Companion purchase journal reached its record limit.");
        Map<UUID, CompanionPurchaseRecord> next = new LinkedHashMap<>(records);
        next.put(record.purchaseId(), record);
        persist(next);
        records.clear();
        records.putAll(next);
        return record;
    }

    public synchronized CompanionPurchaseRecord transition(UUID purchaseId,
            CompanionPurchaseRecord.Status nextStatus, long timestamp) throws IOException {
        CompanionPurchaseRecord current = records.get(Objects.requireNonNull(purchaseId, "purchaseId"));
        if (current == null) throw new IllegalArgumentException("Unknown companion purchase.");
        CompanionPurchaseRecord updated = current.transition(nextStatus, timestamp);
        if (updated.equals(current)) return current;
        Map<UUID, CompanionPurchaseRecord> next = new LinkedHashMap<>(records);
        next.put(purchaseId, updated);
        persist(next);
        records.clear();
        records.putAll(next);
        return updated;
    }

    public synchronized Optional<CompanionPurchaseRecord> find(UUID purchaseId) {
        return Optional.ofNullable(records.get(purchaseId));
    }

    public synchronized List<CompanionPurchaseRecord> snapshot() {
        return List.copyOf(records.values());
    }

    public synchronized List<CompanionPurchaseRecord> unresolved() {
        return records.values().stream().filter(record -> !record.terminal()).toList();
    }

    private void load(Path source) throws IOException {
        if (!safeRegularFile(source) || Files.size(source) > MAX_FILE_BYTES) {
            throw new IOException("Companion purchase journal is not a safe bounded file.");
        }
        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.load(source.toFile());
        } catch (InvalidConfigurationException invalid) {
            throw new IOException("Companion purchase journal YAML is invalid.", invalid);
        }
        if (yaml.getInt("schema", -1) != SCHEMA) {
            throw new IOException("Unsupported companion purchase journal schema.");
        }
        var section = yaml.getConfigurationSection("purchases");
        if (section == null) {
            if (yaml.contains("purchases")) throw new IOException("Companion purchase journal records are malformed.");
            return;
        }
        if (section.getKeys(false).size() > MAX_RECORDS) throw new IOException("Too many companion purchase records.");
        for (String key : section.getKeys(false)) {
            try {
                UUID id = UUID.fromString(key);
                String root = "purchases." + key + ".";
                CompanionPurchaseRecord record = new CompanionPurchaseRecord(
                        id,
                        UUID.fromString(required(yaml, root + "owner")),
                        required(yaml, root + "catalogue"),
                        yaml.getLong(root + "price", Long.MIN_VALUE),
                        required(yaml, root + "provider"),
                        required(yaml, root + "debit"),
                        required(yaml, root + "refund"),
                        CompanionPurchaseRecord.Status.valueOf(required(yaml, root + "status")),
                        yaml.getLong(root + "updated-at", 0L));
                if (records.putIfAbsent(id, record) != null) throw new IllegalArgumentException("Duplicate purchase ID.");
            } catch (RuntimeException invalid) {
                throw new IOException("Invalid companion purchase journal record: " + key, invalid);
            }
        }
    }

    private void persist(Map<UUID, CompanionPurchaseRecord> next) throws IOException {
        if (!safePath(file) || next.size() > MAX_RECORDS) {
            throw new IOException("Companion purchase journal path or record count is unsafe.");
        }
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("schema", SCHEMA);
        for (CompanionPurchaseRecord record : next.values()) {
            String root = "purchases." + record.purchaseId() + ".";
            yaml.set(root + "owner", record.ownerId().toString());
            yaml.set(root + "catalogue", record.catalogueId());
            yaml.set(root + "price", record.price());
            yaml.set(root + "provider", record.providerId());
            yaml.set(root + "debit", record.debitTransactionId());
            yaml.set(root + "refund", record.refundTransactionId());
            yaml.set(root + "status", record.status().name());
            yaml.set(root + "updated-at", record.updatedAtMillis());
        }
        byte[] bytes = yaml.saveToString().getBytes(StandardCharsets.UTF_8);
        if (bytes.length > MAX_FILE_BYTES) throw new IOException("Companion purchase journal exceeded its size limit.");
        Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
        if (Files.exists(temporary, LinkOption.NOFOLLOW_LINKS)) {
            if (Files.isSymbolicLink(temporary)) throw new IOException("Temporary purchase journal is a symbolic link.");
            Files.delete(temporary);
        }
        try (FileChannel channel = FileChannel.open(temporary, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)) {
            ByteBuffer buffer = ByteBuffer.wrap(bytes);
            while (buffer.hasRemaining()) channel.write(buffer);
            channel.force(true);
        }
        if (!safeRegularFileOrAbsent(temporary)) throw new IOException("Temporary purchase journal path is unsafe.");
        if (Files.exists(file, LinkOption.NOFOLLOW_LINKS)) {
            if (!safeRegularFile(file) || !safeRegularFileOrAbsent(backup)) {
                throw new IOException("Primary or backup purchase journal path is unsafe.");
            }
            Files.copy(file, backup, StandardCopyOption.REPLACE_EXISTING);
            try (FileChannel channel = FileChannel.open(backup, StandardOpenOption.WRITE)) {
                channel.force(true);
            }
        }
        try {
            Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException unsupported) {
            Files.deleteIfExists(temporary);
            throw new IOException("Atomic companion purchase journal replacement is unavailable.", unsupported);
        }
        if (!safeRegularFile(file)) throw new IOException("Committed companion purchase journal is unsafe.");
    }

    private static String required(YamlConfiguration yaml, String path) {
        String value = yaml.getString(path);
        if (value == null || value.isBlank() || value.length() > 256) {
            throw new IllegalArgumentException("Missing or invalid " + path);
        }
        return value;
    }

    private static boolean safePath(Path path) {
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

    private static boolean safeRegularFile(Path path) {
        return safePath(path) && Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS);
    }

    private static boolean safeRegularFileOrAbsent(Path path) {
        return !Files.exists(path, LinkOption.NOFOLLOW_LINKS) || safeRegularFile(path);
    }
}
