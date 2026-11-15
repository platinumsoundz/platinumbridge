package com.platinum.core.population;

import com.platinum.core.persistence.SafeFileIO;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.Base64;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.logging.Logger;

/** Bounded, backup-protected storage for NPC carried inventory snapshots. */
public final class PopulationNpcInventoryRepository {
    private static final int SCHEMA_VERSION = 2;
    private static final long MAX_FILE_BYTES = 32L * 1024L * 1024L;
    static final int MAX_INVENTORIES = 5_000;

    private final Path directory;
    private final Logger logger;
    private boolean recoveredFromBackup;
    private boolean damagedPrimary;

    public PopulationNpcInventoryRepository(JavaPlugin plugin) {
        this(Objects.requireNonNull(plugin, "plugin").getDataFolder().toPath(), plugin.getLogger());
    }

    PopulationNpcInventoryRepository(Path dataFolder, Logger logger) {
        directory = Objects.requireNonNull(dataFolder, "dataFolder").resolve("population");
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    public Map<UUID, PopulationNpcInventoryRecord> loadAll() throws IOException {
        ensureDirectory();
        Path primary = primary();
        Path backup = backup();
        requireSafe(primary);
        requireSafe(backup);
        boolean hasPrimary = exists(primary);
        boolean hasBackup = exists(backup);
        if (!hasPrimary && !hasBackup) {
            recoveredFromBackup = false;
            damagedPrimary = false;
            return Map.of();
        }
        IOException primaryFailure = null;
        if (hasPrimary) {
            try {
                Map<UUID, PopulationNpcInventoryRecord> loaded = read(primary);
                recoveredFromBackup = false;
                damagedPrimary = false;
                return loaded;
            } catch (IOException failure) {
                primaryFailure = failure;
                logger.warning("NPC inventory data is invalid; checking backup: " + failure.getMessage());
            }
        }
        if (hasBackup) {
            try {
                Map<UUID, PopulationNpcInventoryRecord> restored = read(backup);
                recoveredFromBackup = true;
                damagedPrimary = hasPrimary;
                logger.warning("Loaded last known-good NPC inventory backup.");
                return restored;
            } catch (IOException backupFailure) {
                if (primaryFailure != null) backupFailure.addSuppressed(primaryFailure);
                throw new IOException("Both NPC inventory files are invalid; no carried items were discarded.", backupFailure);
            }
        }
        throw new IOException("NPC inventory primary is invalid and no backup exists.", primaryFailure);
    }

    public void saveAll(Collection<PopulationNpcInventoryRecord> inventories) throws IOException {
        Objects.requireNonNull(inventories, "inventories");
        if (inventories.size() > MAX_INVENTORIES) throw new IOException("NPC inventory count limit exceeded.");
        Map<UUID, PopulationNpcInventoryRecord> unique = new LinkedHashMap<>();
        for (PopulationNpcInventoryRecord inventory : inventories) {
            if (inventory == null) throw new IOException("NPC inventory collection contains null.");
            if (unique.putIfAbsent(inventory.npcId(), inventory) != null) {
                throw new IOException("Duplicate NPC inventory identity: " + inventory.npcId());
            }
        }

        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("schema-version", SCHEMA_VERSION);
        yaml.set("inventory-count", unique.size());
        for (PopulationNpcInventoryRecord inventory : unique.values()) {
            String base = "inventories." + inventory.npcId();
            yaml.set(base + ".updated-at", inventory.updatedAtEpochMillis());
            yaml.set(base + ".items", Base64.getEncoder().encodeToString(inventory.payload()));
            yaml.set(base + ".receipts", inventory.depositReceipts().stream()
                    .map(UUID::toString).sorted().toList());
        }
        byte[] bytes = yaml.saveToString().getBytes(StandardCharsets.UTF_8);
        if (bytes.length > MAX_FILE_BYTES) throw new IOException("NPC inventory file exceeds 32 MiB.");

        ensureDirectory();
        Path target = primary();
        Path temp = temporary();
        Path backup = backup();
        Path backupTemp = backupTemporary();
        requireSafe(target);
        requireSafe(temp);
        requireSafe(backup);
        requireSafe(backupTemp);
        if (!exists(target) && exists(backup) && !recoveredFromBackup) {
            throw new IOException("NPC inventory primary is missing while a backup exists; load recovery before saving.");
        }
        try {
            try (FileChannel channel = FileChannel.open(temp, StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS)) {
                java.nio.ByteBuffer buffer = java.nio.ByteBuffer.wrap(bytes);
                while (buffer.hasRemaining()) channel.write(buffer);
                channel.force(true);
            }
            if (!read(temp).keySet().equals(unique.keySet())) {
                throw new IOException("Temporary NPC inventory snapshot failed semantic validation.");
            }
            if (exists(backup) && !safeFile(backup)) {
                throw new IOException("NPC inventory backup path is unsafe.");
            }
            if (recoveredFromBackup) {
                if (!safeFile(backup) || !isValid(backup)) {
                    throw new IOException("NPC inventory recovery backup became invalid before save.");
                }
                if (damagedPrimary && exists(target)) archiveDamagedPrimary(target);
            } else if (safeFile(target)) {
                if (isValid(target)) {
                    SafeFileIO.copyRegularFileNoFollow(target, backupTemp, MAX_FILE_BYTES);
                    if (!read(backupTemp).keySet().equals(read(target).keySet())) {
                        throw new IOException("NPC inventory backup candidate failed validation.");
                    }
                    Files.move(backupTemp, backup, StandardCopyOption.REPLACE_EXISTING,
                            StandardCopyOption.ATOMIC_MOVE);
                } else if (isValid(backup)) {
                    archiveDamagedPrimary(target);
                } else {
                    throw new IOException("Refusing to replace invalid inventory data without a valid backup.");
                }
            } else if (exists(target)) {
                if (!safeFile(backup) || !isValid(backup)) throw new IOException("NPC inventory primary is unsafe without a valid backup.");
                archiveDamagedPrimary(target);
            }
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            recoveredFromBackup = false;
            damagedPrimary = false;
        } catch (java.nio.file.AtomicMoveNotSupportedException unsupported) {
            throw new IOException("Atomic NPC inventory persistence is unavailable.", unsupported);
        } finally {
            Files.deleteIfExists(temp);
            Files.deleteIfExists(backupTemp);
        }
    }

    private void archiveDamagedPrimary(Path target) throws IOException {
        if (!Files.isSymbolicLink(target) && !safeFile(target)) {
            throw new IOException("Damaged NPC inventory primary cannot be safely archived.");
        }
        Path archive = target.resolveSibling(target.getFileName()
                + ".corrupt-" + java.util.UUID.randomUUID());
        requireSafe(archive);
        try {
            Files.move(target, archive, StandardCopyOption.ATOMIC_MOVE);
        } catch (java.nio.file.AtomicMoveNotSupportedException unsupported) {
            throw new IOException("Atomic preservation of damaged NPC inventory data is unavailable.", unsupported);
        }
    }

    private static void forceFile(Path path) throws IOException {
        try (FileChannel channel = FileChannel.open(path, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS)) {
            channel.force(true);
        }
    }

    private Map<UUID, PopulationNpcInventoryRecord> read(Path source) throws IOException {
        if (!safeFile(source) || Files.size(source) > MAX_FILE_BYTES) {
            throw new IOException("NPC inventory file is unsafe or exceeds its size limit.");
        }
        YamlConfiguration yaml = new YamlConfiguration();
        try { yaml.loadFromString(new String(SafeFileIO.readRegularFileNoFollow(source, MAX_FILE_BYTES),
                StandardCharsets.UTF_8)); }
        catch (IOException | InvalidConfigurationException failure) {
            throw new IOException("Could not parse NPC inventory data.", failure);
        }
        int schema = yaml.getInt("schema-version", -1);
        if (schema != 1 && schema != SCHEMA_VERSION) {
            throw new IOException("Unsupported NPC inventory schema.");
        }
        ConfigurationSection section = yaml.getConfigurationSection("inventories");
        Map<UUID, PopulationNpcInventoryRecord> result = new LinkedHashMap<>();
        if (section != null) {
            if (section.getKeys(false).size() > MAX_INVENTORIES) throw new IOException("NPC inventory count limit exceeded.");
            for (String rawId : section.getKeys(false)) {
                try {
                    UUID npcId = UUID.fromString(rawId);
                    ConfigurationSection entry = section.getConfigurationSection(rawId);
                    if (entry == null || !entry.contains("updated-at")) {
                        throw new IllegalArgumentException("Inventory entry is incomplete.");
                    }
                    byte[] payload = Base64.getDecoder().decode(required(entry.getString("items"), "items"));
                    Set<UUID> receipts = new LinkedHashSet<>();
                    if (schema >= 2) {
                        if (!entry.isList("receipts")) throw new IllegalArgumentException("Inventory receipts are missing.");
                        for (String rawReceipt : entry.getStringList("receipts")) {
                            UUID receipt = UUID.fromString(rawReceipt);
                            if (!receipts.add(receipt)) throw new IllegalArgumentException("Duplicate inventory receipt.");
                            if (receipts.size() > 128) throw new IllegalArgumentException("Too many inventory receipts.");
                        }
                    }
                    PopulationNpcInventoryRecord record = new PopulationNpcInventoryRecord(
                            npcId, entry.getLong("updated-at"), payload, receipts);
                    if (result.putIfAbsent(npcId, record) != null) throw new IllegalArgumentException("Duplicate NPC inventory.");
                } catch (RuntimeException invalid) {
                    throw new IOException("Invalid NPC inventory entry '" + rawId + "'; refusing partial load.", invalid);
                }
            }
        }
        if (yaml.getInt("inventory-count", result.size()) != result.size()) {
            throw new IOException("NPC inventory count does not match its entries.");
        }
        return Map.copyOf(result);
    }

    private boolean isValid(Path path) {
        try { read(path); return true; }
        catch (IOException | RuntimeException invalid) { return false; }
    }

    private void ensureDirectory() throws IOException {
        if (!safeDirectory(directory)) throw new IOException("NPC inventory directory is unsafe.");
        Files.createDirectories(directory);
        if (!safeDirectory(directory)) throw new IOException("NPC inventory directory became unsafe.");
    }

    private Path primary() { return directory.resolve("inventories.yml"); }
    private Path backup() { return directory.resolve("inventories.yml.bak"); }
    private Path temporary() { return directory.resolve("inventories.yml.tmp"); }
    private Path backupTemporary() { return directory.resolve("inventories.yml.bak.tmp"); }

    private static String required(String value, String field) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException("Missing " + field + ".");
        return value;
    }
    private static boolean exists(Path path) { return Files.exists(path, LinkOption.NOFOLLOW_LINKS); }
    private static void requireSafe(Path path) throws IOException {
        if (!safePath(path)) throw new IOException("NPC inventory storage path is unsafe.");
    }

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
