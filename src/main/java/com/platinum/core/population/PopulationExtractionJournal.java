package com.platinum.core.population;

import com.platinum.core.persistence.SafeFileIO;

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
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Bounded backup-protected journal for world-block to NPC-inventory transfers. */
public final class PopulationExtractionJournal {
    private static final int SCHEMA = 1;
    private static final int MAX_FILE_BYTES = 8 * 1024 * 1024;
    private static final int MAX_RECORDS = 20_000;

    private final Path file;
    private final Path backup;
    private final Map<UUID, PopulationExtractionRecord> records = new LinkedHashMap<>();

    public PopulationExtractionJournal(JavaPlugin plugin) throws IOException {
        this(plugin, com.platinum.core.setup.TestModeStorageScope.live());
    }

    public PopulationExtractionJournal(JavaPlugin plugin,
                                       com.platinum.core.setup.TestModeStorageScope scope) throws IOException {
        this(com.platinum.core.setup.TestModeStoragePaths.resolve(
                Objects.requireNonNull(plugin, "plugin").getDataFolder().toPath(),
                scope, "population/extractions.yml"));
    }

    PopulationExtractionJournal(Path path) throws IOException {
        this(path, com.platinum.core.setup.TestModeStorageScope.live());
    }

    PopulationExtractionJournal(Path path,
                                com.platinum.core.setup.TestModeStorageScope scope) throws IOException {
        file = Objects.requireNonNull(path, "path").toAbsolutePath().normalize();
        backup = file.resolveSibling(file.getFileName() + ".bak");
        if (!safePath(file)) throw new IOException("Population extraction journal path is unsafe.");
        Files.createDirectories(file.getParent());
        if (Files.exists(file, LinkOption.NOFOLLOW_LINKS)) {
            try {
                load(file);
            } catch (IOException primaryFailure) {
                if (!safeRegularFile(backup)) {
                    throw new IOException("Extraction journal is invalid and no safe backup exists.", primaryFailure);
                }
                records.clear();
                try {
                    Path corrupt = file.resolveSibling(file.getFileName() + ".corrupt");
                    if (Files.exists(corrupt, LinkOption.NOFOLLOW_LINKS)) {
                        if (!safeRegularFile(corrupt)) throw new IOException("Corrupt extraction journal path is unsafe.");
                        corrupt = file.resolveSibling(file.getFileName() + ".corrupt." + System.currentTimeMillis());
                    }
                    Files.move(file, corrupt, StandardCopyOption.ATOMIC_MOVE);
                    load(backup);
                    persist(records);
                } catch (IOException backupFailure) {
                    backupFailure.addSuppressed(primaryFailure);
                    throw new IOException("Extraction journal primary and backup are both invalid.", backupFailure);
                }
            }
        } else if (Files.exists(backup, LinkOption.NOFOLLOW_LINKS)) {
            load(backup);
            persist(records);
        }
    }

    public synchronized PopulationExtractionRecord create(PopulationExtractionRecord record) throws IOException {
        Objects.requireNonNull(record, "record");
        if (record.status() != PopulationExtractionRecord.Status.PREPARED) {
            throw new IllegalArgumentException("A new extraction must begin in PREPARED state.");
        }
        if (records.containsKey(record.transactionId())) throw new IllegalArgumentException("Duplicate extraction transaction.");
        if (records.size() >= MAX_RECORDS) throw new IOException("Extraction journal record limit reached.");
        boolean unresolvedForNpc = records.values().stream().anyMatch(existing ->
                existing.npcId().equals(record.npcId()) && !existing.terminal());
        if (unresolvedForNpc) throw new IllegalStateException("This NPC already has an unresolved extraction.");
        Map<UUID, PopulationExtractionRecord> next = new LinkedHashMap<>(records);
        next.put(record.transactionId(), record);
        persist(next);
        records.clear();
        records.putAll(next);
        return record;
    }

    public synchronized PopulationExtractionRecord transition(UUID transactionId,
            PopulationExtractionRecord.Status nextStatus, long timestamp) throws IOException {
        PopulationExtractionRecord current = records.get(Objects.requireNonNull(transactionId, "transactionId"));
        if (current == null) throw new IllegalArgumentException("Unknown extraction transaction.");
        PopulationExtractionRecord updated = current.transition(nextStatus, timestamp);
        if (updated.equals(current)) return current;
        Map<UUID, PopulationExtractionRecord> next = new LinkedHashMap<>(records);
        next.put(transactionId, updated);
        persist(next);
        records.clear();
        records.putAll(next);
        return updated;
    }

    public synchronized Optional<PopulationExtractionRecord> find(UUID transactionId) {
        return Optional.ofNullable(records.get(transactionId));
    }

    public synchronized List<PopulationExtractionRecord> unresolved() {
        return records.values().stream().filter(record -> !record.terminal()).toList();
    }

    public synchronized List<PopulationExtractionRecord> unresolvedForChunk(String worldKey,
                                                                              int chunkX, int chunkZ) {
        Objects.requireNonNull(worldKey, "worldKey");
        return records.values().stream().filter(record -> !record.terminal()
                && record.worldKey().equals(worldKey)
                && (record.x() >> 4) == chunkX && (record.z() >> 4) == chunkZ).toList();
    }

    public synchronized List<PopulationExtractionRecord> snapshot() {
        return List.copyOf(records.values());
    }

    private void load(Path source) throws IOException {
        if (!safeRegularFile(source) || Files.size(source) > MAX_FILE_BYTES) {
            throw new IOException("Extraction journal is unsafe or too large.");
        }
        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.loadFromString(SafeFileIO.decodeUtf8Strict(SafeFileIO.readRegularFileNoFollow(source, MAX_FILE_BYTES)));
        } catch (InvalidConfigurationException invalid) {
            throw new IOException("Extraction journal YAML is invalid.", invalid);
        }
        if (yaml.getInt("schema", -1) != SCHEMA) throw new IOException("Unsupported extraction journal schema.");
        var section = yaml.getConfigurationSection("transactions");
        if (section == null) {
            if (yaml.contains("transactions")) throw new IOException("Extraction journal records are malformed.");
            return;
        }
        if (section.getKeys(false).size() > MAX_RECORDS) throw new IOException("Too many extraction transactions.");
        for (String key : section.getKeys(false)) {
            try {
                UUID id = UUID.fromString(key);
                String root = "transactions." + key + ".";
                byte[] payload = Base64.getDecoder().decode(required(yaml.getString(root + "drops"), "drops"));
                PopulationExtractionRecord record = new PopulationExtractionRecord(
                        id,
                        UUID.fromString(required(yaml.getString(root + "npc"), "npc")),
                        required(yaml.getString(root + "world"), "world"),
                        yaml.getInt(root + "x", Integer.MIN_VALUE),
                        yaml.getInt(root + "y", Integer.MIN_VALUE),
                        yaml.getInt(root + "z", Integer.MIN_VALUE),
                        required(yaml.getString(root + "block-data"), "block-data"),
                        payload,
                        PopulationExtractionRecord.Status.valueOf(required(
                                yaml.getString(root + "status"), "status")),
                        yaml.getLong(root + "updated-at", 0L));
                if (records.putIfAbsent(id, record) != null) throw new IllegalArgumentException("Duplicate transaction ID.");
            } catch (RuntimeException invalid) {
                throw new IOException("Invalid extraction transaction: " + key, invalid);
            }
        }
    }

    private void persist(Map<UUID, PopulationExtractionRecord> next) throws IOException {
        if (!safePath(file) || next.size() > MAX_RECORDS) throw new IOException("Extraction journal path or count is unsafe.");
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("schema", SCHEMA);
        for (PopulationExtractionRecord record : next.values()) {
            String root = "transactions." + record.transactionId() + ".";
            yaml.set(root + "npc", record.npcId().toString());
            yaml.set(root + "world", record.worldKey());
            yaml.set(root + "x", record.x());
            yaml.set(root + "y", record.y());
            yaml.set(root + "z", record.z());
            yaml.set(root + "block-data", record.originalBlockData());
            yaml.set(root + "drops", Base64.getEncoder().encodeToString(record.dropsPayload()));
            yaml.set(root + "status", record.status().name());
            yaml.set(root + "updated-at", record.updatedAtMillis());
        }
        byte[] bytes = yaml.saveToString().getBytes(StandardCharsets.UTF_8);
        if (bytes.length > MAX_FILE_BYTES) throw new IOException("Extraction journal exceeded its size limit.");
        Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
        if (Files.exists(temporary, LinkOption.NOFOLLOW_LINKS)) {
            if (Files.isSymbolicLink(temporary)) throw new IOException("Extraction temporary path is unsafe.");
            Files.delete(temporary);
        }
        try (FileChannel channel = FileChannel.open(temporary,
                StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)) {
            ByteBuffer buffer = ByteBuffer.wrap(bytes);
            while (buffer.hasRemaining()) channel.write(buffer);
            channel.force(true);
        }
        if (!safeRegularFile(temporary)) throw new IOException("Extraction temporary file is unsafe.");
        if (Files.exists(file, LinkOption.NOFOLLOW_LINKS)) {
            if (!safeRegularFile(file) || !safeRegularFileOrAbsent(backup)) {
                throw new IOException("Extraction primary or backup path is unsafe.");
            }
            SafeFileIO.copyRegularFileNoFollow(file, backup, MAX_FILE_BYTES);
        }
        try {
            Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException unsupported) {
            Files.deleteIfExists(temporary);
            throw new IOException("Atomic extraction journal replacement is unavailable.", unsupported);
        }
        if (!safeRegularFile(file)) throw new IOException("Committed extraction journal is unsafe.");
    }

    private static String required(String value, String field) {
        if (value == null || value.isBlank() || value.length() > 512) {
            throw new IllegalArgumentException("Missing or invalid " + field);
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
