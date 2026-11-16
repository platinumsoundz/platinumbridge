package com.platinum.core.tombstone;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import com.platinum.core.setup.TestModeStoragePaths;
import com.platinum.core.setup.TestModeStorageScope;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * Durable operation journal for tombstone creation and retrieval.
 *
 * <p>Ambiguous retrievals are surfaced for owner/admin review and are never
 * replayed automatically. This journal is a safety boundary, not permission
 * to mutate player inventories or world drops.</p>
 */
public final class TombstoneTransactionJournal {
    private static final int SCHEMA_VERSION = 1;
    private static final long MAX_FILE_BYTES = 8L * 1024L * 1024L;
    private static final int MAX_TRANSACTIONS = 20_000;

    private final Path directory;
    private final Logger logger;
    private final Map<UUID, TombstoneTransaction> transactions = new LinkedHashMap<>();
    private boolean loaded;

    public TombstoneTransactionJournal(JavaPlugin plugin) {
        this(plugin, TestModeStorageScope.live());
    }

    public TombstoneTransactionJournal(JavaPlugin plugin, TestModeStorageScope storageScope) {
        this(Objects.requireNonNull(plugin, "plugin").getDataFolder().toPath(),
                plugin.getLogger(), storageScope);
    }

    TombstoneTransactionJournal(Path dataFolder, Logger logger) {
        this(dataFolder, logger, TestModeStorageScope.live());
    }

    TombstoneTransactionJournal(Path dataFolder, Logger logger, TestModeStorageScope storageScope) {
        this.directory = TestModeStoragePaths.resolve(
                Objects.requireNonNull(dataFolder, "dataFolder"), storageScope, "tombstones");
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    public synchronized void load() throws IOException {
        ensureDirectory();
        Path primary = primary();
        Path backup = backup();
        requireSafe(primary);
        requireSafe(backup);
        boolean hasPrimary = exists(primary);
        boolean hasBackup = exists(backup);
        Map<UUID, TombstoneTransaction> restored = Map.of();
        if (hasPrimary) {
            try {
                restored = read(primary);
            } catch (IOException invalidPrimary) {
                if (!hasBackup) throw invalidPrimary;
                try {
                    restored = read(backup);
                    logger.warning("Recovered tombstone transaction journal from backup.");
                } catch (IOException invalidBackup) {
                    invalidBackup.addSuppressed(invalidPrimary);
                    throw new IOException("Both tombstone transaction journal copies are invalid.", invalidBackup);
                }
            }
        } else if (hasBackup) {
            restored = read(backup);
        }
        transactions.clear();
        transactions.putAll(restored);
        loaded = true;
    }

    public synchronized TombstoneTransaction begin(UUID tombstoneId, UUID ownerId,
                                                     TombstoneTransaction.Kind kind,
                                                     long now) throws IOException {
        requireLoaded();
        Objects.requireNonNull(tombstoneId, "tombstoneId");
        Objects.requireNonNull(ownerId, "ownerId");
        Objects.requireNonNull(kind, "kind");
        for (TombstoneTransaction existing : transactions.values()) {
            if (!existing.tombstoneId().equals(tombstoneId)) continue;
            if (existing.kind() == kind) {
                throw new IllegalStateException("A transaction of this kind already exists for this tombstone.");
            }
            if (existing.phase() != TombstoneTransaction.Phase.COMPLETE) {
                throw new IllegalStateException("An unfinished transaction already exists for this tombstone.");
            }
        }
        if (transactions.size() >= MAX_TRANSACTIONS) throw new IOException("Tombstone transaction journal is full.");
        TombstoneTransaction transaction = TombstoneTransaction.begin(tombstoneId, ownerId, kind, now);
        Map<UUID, TombstoneTransaction> next = new LinkedHashMap<>(transactions);
        next.put(transaction.transactionId(), transaction);
        persist(next);
        transactions.clear();
        transactions.putAll(next);
        return transaction;
    }

    public synchronized TombstoneTransaction advance(UUID transactionId,
                                                       TombstoneTransaction.Phase nextPhase,
                                                       long now) throws IOException {
        requireLoaded();
        TombstoneTransaction current = transactions.get(Objects.requireNonNull(transactionId, "transactionId"));
        if (current == null) throw new IllegalArgumentException("Unknown tombstone transaction.");
        TombstoneTransaction updated = current.advance(nextPhase, now);
        Map<UUID, TombstoneTransaction> next = new LinkedHashMap<>(transactions);
        next.put(transactionId, updated);
        persist(next);
        transactions.clear();
        transactions.putAll(next);
        return updated;
    }

    public synchronized Map<UUID, TombstoneTransaction> snapshot() {
        requireLoaded();
        return Map.copyOf(transactions);
    }

    /** Returns unresolved work; callers must inspect it and must not replay it blindly. */
    public synchronized Map<UUID, TombstoneTransaction> unresolved() {
        requireLoaded();
        Map<UUID, TombstoneTransaction> result = new LinkedHashMap<>();
        for (TombstoneTransaction transaction : transactions.values()) {
            if (transaction.phase() != TombstoneTransaction.Phase.COMPLETE) {
                result.put(transaction.transactionId(), transaction);
            }
        }
        return Map.copyOf(result);
    }

    private void requireLoaded() {
        if (!loaded) throw new IllegalStateException("Tombstone transaction journal has not been loaded.");
    }

    private void persist(Map<UUID, TombstoneTransaction> values) throws IOException {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("schema-version", SCHEMA_VERSION);
        yaml.set("transaction-count", values.size());
        for (TombstoneTransaction tx : values.values()) {
            String path = "transactions." + tx.transactionId();
            yaml.set(path + ".tombstone-uuid", tx.tombstoneId().toString());
            yaml.set(path + ".owner-uuid", tx.ownerId().toString());
            yaml.set(path + ".kind", tx.kind().name());
            yaml.set(path + ".phase", tx.phase().name());
            yaml.set(path + ".created-at", tx.createdAtEpochMillis());
            yaml.set(path + ".updated-at", tx.updatedAtEpochMillis());
            yaml.set(path + ".revision", tx.revision());
        }
        byte[] bytes = yaml.saveToString().getBytes(StandardCharsets.UTF_8);
        if (bytes.length > MAX_FILE_BYTES) throw new IOException("Tombstone transaction journal exceeds 8 MiB.");

        Path target = primary();
        Path temp = temporary();
        Path backup = backup();
        requireSafe(target);
        requireSafe(temp);
        requireSafe(backup);
        try {
            Files.write(temp, bytes);
            try (FileChannel channel = FileChannel.open(temp, StandardOpenOption.WRITE)) {
                channel.force(true);
            }
            if (safeFile(target)) {
                if (isValid(target)) {
                    Files.copy(target, backup, StandardCopyOption.REPLACE_EXISTING);
                } else if (!isValid(backup)) {
                    throw new IOException("Refusing to replace an invalid journal without a valid backup.");
                }
            } else if (exists(target) && !safeFile(target)) {
                throw new IOException("Tombstone transaction journal path is unsafe.");
            }
            if (exists(backup) && !safeFile(backup)) {
                throw new IOException("Tombstone transaction backup path is unsafe.");
            }
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException failure) {
            Files.deleteIfExists(temp);
            throw failure;
        }
    }

    private Map<UUID, TombstoneTransaction> read(Path source) throws IOException {
        if (!safeFile(source)) throw new IOException("Journal is not a safe regular file.");
        if (Files.size(source) > MAX_FILE_BYTES) throw new IOException("Journal exceeds its size limit.");
        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.load(source.toFile());
        } catch (IOException | InvalidConfigurationException failure) {
            throw new IOException("Could not parse tombstone transaction journal.", failure);
        }
        if (yaml.getInt("schema-version", -1) != SCHEMA_VERSION) {
            throw new IOException("Unsupported tombstone transaction journal schema.");
        }
        ConfigurationSection section = yaml.getConfigurationSection("transactions");
        Map<UUID, TombstoneTransaction> result = new LinkedHashMap<>();
        if (section != null) {
            if (section.getKeys(false).size() > MAX_TRANSACTIONS) throw new IOException("Journal transaction limit exceeded.");
            for (String rawId : section.getKeys(false)) {
                try {
                    UUID id = UUID.fromString(rawId);
                    ConfigurationSection entry = section.getConfigurationSection(rawId);
                    if (entry == null) throw new IllegalArgumentException("Entry is not a section.");
                    TombstoneTransaction tx = new TombstoneTransaction(id,
                            UUID.fromString(required(entry.getString("tombstone-uuid"), "tombstone-uuid")),
                            UUID.fromString(required(entry.getString("owner-uuid"), "owner-uuid")),
                            TombstoneTransaction.Kind.valueOf(required(entry.getString("kind"), "kind")),
                            TombstoneTransaction.Phase.valueOf(required(entry.getString("phase"), "phase")),
                            entry.getLong("created-at"), entry.getLong("updated-at"),
                            entry.getLong("revision", -1L));
                    if (result.putIfAbsent(id, tx) != null) throw new IllegalArgumentException("Duplicate transaction.");
                } catch (RuntimeException invalid) {
                    throw new IOException("Invalid transaction journal entry '" + rawId + "'.", invalid);
                }
            }
        }
        if (yaml.getInt("transaction-count", result.size()) != result.size()) {
            throw new IOException("Journal transaction count does not match its records.");
        }
        return Map.copyOf(result);
    }

    private boolean isValid(Path path) {
        try { read(path); return true; }
        catch (IOException | RuntimeException invalid) { return false; }
    }

    private void ensureDirectory() throws IOException {
        if (!safeDirectory(directory)) throw new IOException("Tombstone journal directory is unsafe.");
        Files.createDirectories(directory);
        if (!safeDirectory(directory)) throw new IOException("Tombstone journal directory became unsafe.");
    }

    private void requireSafe(Path path) throws IOException {
        if (!safePath(path)) throw new IOException("Unsafe tombstone journal path: " + path);
    }

    private Path primary() { return directory.resolve("transactions.yml"); }
    private Path backup() { return directory.resolve("transactions.yml.bak"); }
    private Path temporary() { return directory.resolve("transactions.yml.tmp"); }

    private static String required(String value, String field) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException("Missing " + field + ".");
        return value;
    }
    private static boolean exists(Path path) { return Files.exists(path, LinkOption.NOFOLLOW_LINKS); }
    private static boolean safeFile(Path path) {
        return safePath(path) && Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS);
    }
    private static boolean safeDirectory(Path path) {
        if (path == null) return false;
        Path current = path.toAbsolutePath().normalize();
        while (current != null) {
            if (Files.isSymbolicLink(current)) return false;
            if (exists(current) && !Files.isDirectory(current, LinkOption.NOFOLLOW_LINKS)) return false;
            current = current.getParent();
        }
        return true;
    }
    private static boolean safePath(Path path) {
        if (path == null) return false;
        Path current = path.toAbsolutePath().normalize();
        boolean first = true;
        while (current != null) {
            if (Files.isSymbolicLink(current)) return false;
            if (exists(current)) {
                if (first && !Files.isRegularFile(current, LinkOption.NOFOLLOW_LINKS)) return false;
                if (!first && !Files.isDirectory(current, LinkOption.NOFOLLOW_LINKS)) return false;
            }
            first = false;
            current = current.getParent();
        }
        return true;
    }
}
