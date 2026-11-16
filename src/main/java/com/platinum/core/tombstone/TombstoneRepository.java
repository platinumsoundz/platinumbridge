package com.platinum.core.tombstone;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import com.platinum.core.setup.TestModeStoragePaths;
import com.platinum.core.setup.TestModeStorageScope;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.channels.FileChannel;
import java.nio.file.StandardOpenOption;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Base64;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * Bounded, backup-protected persistence for permanent tombstone records.
 *
 * <p>This repository intentionally does not place blocks, intercept death
 * events or deliver items. Those actions must be coordinated by the future
 * tombstone service only after durable creation succeeds.</p>
 */
public final class TombstoneRepository {
    static final long MAX_FILE_BYTES = 32L * 1024L * 1024L;
    static final int MAX_TOMBSTONES = 10_000;

    private final Path directory;
    private final Logger logger;

    public TombstoneRepository(JavaPlugin plugin) {
        this(plugin, TestModeStorageScope.live());
    }

    public TombstoneRepository(JavaPlugin plugin, TestModeStorageScope storageScope) {
        this(Objects.requireNonNull(plugin, "plugin").getDataFolder().toPath(),
                plugin.getLogger(), storageScope);
    }

    TombstoneRepository(Path dataFolder, Logger logger) {
        this(dataFolder, logger, TestModeStorageScope.live());
    }

    TombstoneRepository(Path dataFolder, Logger logger, TestModeStorageScope storageScope) {
        directory = TestModeStoragePaths.resolve(
                Objects.requireNonNull(dataFolder, "dataFolder"), storageScope, "tombstones");
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    public Map<UUID, TombstoneRecord> loadAll() throws IOException {
        ensureSafeDirectory();
        Path primary = primary();
        Path backup = backup();
        requireSafePath(primary);
        requireSafePath(backup);
        boolean hasPrimary = exists(primary);
        boolean hasBackup = exists(backup);
        if (!hasPrimary && !hasBackup) return Map.of();

        IOException primaryFailure = null;
        if (hasPrimary) {
            try {
                return read(primary);
            } catch (IOException failure) {
                primaryFailure = failure;
                logger.warning("Tombstone index is invalid; checking its backup: " + failure.getMessage());
            }
        }
        if (hasBackup) {
            try {
                Map<UUID, TombstoneRecord> recovered = read(backup);
                logger.warning("Loaded the last known-good tombstone index backup.");
                return recovered;
            } catch (IOException backupFailure) {
                if (primaryFailure != null) backupFailure.addSuppressed(primaryFailure);
                throw new IOException("Both tombstone indexes are invalid; no grave data was discarded.", backupFailure);
            }
        }
        throw new IOException("Tombstone primary index is invalid and no backup exists.", primaryFailure);
    }

    public void saveAll(Collection<TombstoneRecord> records) throws IOException {
        Objects.requireNonNull(records, "records");
        if (records.size() > MAX_TOMBSTONES) throw new IOException("Tombstone capacity reached.");
        ensureSafeDirectory();

        Map<UUID, TombstoneRecord> unique = new LinkedHashMap<>();
        for (TombstoneRecord record : records) {
            if (record == null) throw new IOException("Tombstone collection contains a null record.");
            if (unique.putIfAbsent(record.tombstoneId(), record) != null) {
                throw new IOException("Duplicate tombstone identity: " + record.tombstoneId());
            }
        }

        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("schema-version", TombstoneRecord.CURRENT_SCHEMA_VERSION);
        yaml.set("tombstone-count", unique.size());
        for (TombstoneRecord record : unique.values()) {
            String path = "tombstones." + record.tombstoneId();
            yaml.set(path + ".owner-uuid", record.ownerId().toString());
            yaml.set(path + ".owner-name", record.ownerName());
            yaml.set(path + ".world-uuid", record.worldId().toString());
            yaml.set(path + ".world-key", record.worldKey());
            yaml.set(path + ".x", record.x());
            yaml.set(path + ".y", record.y());
            yaml.set(path + ".z", record.z());
            yaml.set(path + ".created-at", record.createdAtEpochMillis());
            yaml.set(path + ".death-cause", record.deathCause());
            yaml.set(path + ".items", Base64.getEncoder().encodeToString(record.itemPayload()));
            yaml.set(path + ".retrieved", record.retrieved());
        }

        byte[] bytes = yaml.saveToString().getBytes(StandardCharsets.UTF_8);
        if (bytes.length > MAX_FILE_BYTES) throw new IOException("Tombstone index exceeds the 32 MiB safety limit.");

        Path target = primary();
        Path temp = temporary();
        Path backup = backup();
        requireSafePath(target);
        requireSafePath(temp);
        requireSafePath(backup);
        if (exists(target) && !safeRegularFile(target) && !safeRegularFile(backup)) {
            throw new IOException("Refusing to replace an unsafe tombstone index without a safe backup.");
        }

        try {
            Files.write(temp, bytes);
            try (FileChannel channel = FileChannel.open(temp, StandardOpenOption.WRITE)) {
                channel.force(true);
            }
            if (exists(backup) && !safeRegularFile(backup)) {
                throw new IOException("Refusing to replace an unsafe tombstone backup.");
            }
            if (safeRegularFile(target)) {
                if (isValid(target)) {
                    Files.copy(target, backup, StandardCopyOption.REPLACE_EXISTING);
                } else if (!isValid(backup)) {
                    throw new IOException("Refusing to overwrite an invalid tombstone index without a valid backup.");
                }
            }
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException failure) {
            Files.deleteIfExists(temp);
            throw failure;
        }
    }

    private Map<UUID, TombstoneRecord> read(Path source) throws IOException {
        if (!safeRegularFile(source)) throw new IOException("Tombstone index is not a safe regular file.");
        if (Files.size(source) > MAX_FILE_BYTES) throw new IOException("Tombstone index exceeds its size limit.");
        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.load(source.toFile());
        } catch (IOException | InvalidConfigurationException failure) {
            throw new IOException("Could not parse tombstone index.", failure);
        }
        int schema = yaml.getInt("schema-version", -1);
        if (schema != TombstoneRecord.CURRENT_SCHEMA_VERSION) {
            throw new IOException("Unsupported tombstone schema version: " + schema);
        }
        ConfigurationSection section = yaml.getConfigurationSection("tombstones");
        Map<UUID, TombstoneRecord> result = new LinkedHashMap<>();
        if (section != null) {
            if (section.getKeys(false).size() > MAX_TOMBSTONES) throw new IOException("Tombstone capacity exceeded.");
            for (String rawId : section.getKeys(false)) {
                try {
                    UUID id = UUID.fromString(rawId);
                    ConfigurationSection entry = section.getConfigurationSection(rawId);
                    if (entry == null) throw new IllegalArgumentException("Record is not a section.");
                    UUID owner = UUID.fromString(required(entry.getString("owner-uuid"), "owner-uuid"));
                    UUID world = UUID.fromString(required(entry.getString("world-uuid"), "world-uuid"));
                    byte[] items = Base64.getDecoder().decode(required(entry.getString("items"), "items"));
                    TombstoneRecord record = new TombstoneRecord(id, owner,
                            required(entry.getString("owner-name"), "owner-name"), world,
                            required(entry.getString("world-key"), "world-key"),
                            entry.getInt("x"), entry.getInt("y"), entry.getInt("z"),
                            entry.getLong("created-at"),
                            required(entry.getString("death-cause"), "death-cause"),
                            items, entry.getBoolean("retrieved", false));
                    record.items(); // Validate the serialized Bukkit item payload before accepting the index.
                    if (result.putIfAbsent(id, record) != null) throw new IllegalArgumentException("Duplicate UUID.");
                } catch (RuntimeException invalid) {
                    throw new IOException("Invalid tombstone entry '" + rawId + "'; refusing partial load.", invalid);
                }
            }
        }
        if (yaml.getInt("tombstone-count", result.size()) != result.size()) {
            throw new IOException("Tombstone count does not match stored records.");
        }
        return Map.copyOf(result);
    }

    private boolean isValid(Path path) {
        try { read(path); return true; }
        catch (IOException | RuntimeException invalid) { return false; }
    }

    private void ensureSafeDirectory() throws IOException {
        if (!safeDirectory(directory)) throw new IOException("Tombstone storage directory is unsafe.");
        Files.createDirectories(directory);
        if (!safeDirectory(directory)) throw new IOException("Tombstone storage directory became unsafe.");
    }

    private void requireSafePath(Path path) throws IOException {
        if (!safePath(path)) throw new IOException("Refusing unsafe tombstone storage path: " + path);
    }

    private Path primary() { return directory.resolve("tombstones.yml"); }
    private Path backup() { return directory.resolve("tombstones.yml.bak"); }
    private Path temporary() { return directory.resolve("tombstones.yml.tmp"); }

    private static String required(String value, String field) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException("Missing " + field + ".");
        return value;
    }
    private static boolean exists(Path path) { return Files.exists(path, LinkOption.NOFOLLOW_LINKS); }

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

    private static boolean safeRegularFile(Path path) {
        return safePath(path) && Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS);
    }
}
