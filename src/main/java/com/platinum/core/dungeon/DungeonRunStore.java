package com.platinum.core.dungeon;

import com.platinum.core.persistence.SafeFileIO;
import com.platinum.core.setup.TestModeStoragePaths;
import com.platinum.core.setup.TestModeStorageScope;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.channels.FileChannel;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Atomic, bounded persistence; backup-only or corrupt history must be loaded before replacement. */
public final class DungeonRunStore {
    private static final int SCHEMA = 1;
    private static final int MAXIMUM_RECORDS = DungeonRunCoordinator.MAXIMUM_ACTIVE_RUNS * 4;
    private static final long MAXIMUM_FILE_BYTES = 2L * 1024L * 1024L;

    private final Path file;
    private final Path backup;
    private final Path temporary;
    private final Path backupTemporary;
    private boolean loadedFromBackup;

    public DungeonRunStore(Path dataFolder) {
        this(dataFolder, TestModeStorageScope.live());
    }

    public DungeonRunStore(Path dataFolder, TestModeStorageScope storageScope) {
        this.file = TestModeStoragePaths.resolve(dataFolder, storageScope, "dungeons/runs.yml");
        this.backup = file.resolveSibling("runs.yml.bak");
        this.temporary = file.resolveSibling("runs.yml.tmp");
        this.backupTemporary = file.resolveSibling("runs.yml.bak.tmp");
    }

    public synchronized List<DungeonRunCoordinator.Snapshot> load() throws IOException {
        if (!safePath(file) || !safePath(backup)) {
            throw new IOException("Dungeon run storage path is unsafe.");
        }
        boolean primaryExists = Files.exists(file, LinkOption.NOFOLLOW_LINKS);
        boolean backupExists = Files.exists(backup, LinkOption.NOFOLLOW_LINKS);
        if (!primaryExists && !backupExists) {
            loadedFromBackup = false;
            return List.of();
        }
        IOException primaryFailure = null;
        if (primaryExists) {
            try {
                List<DungeonRunCoordinator.Snapshot> loaded = decode(file);
                loadedFromBackup = false;
                return loaded;
            } catch (IOException failure) { primaryFailure = failure; }
        }
        if (backupExists) {
            try {
                List<DungeonRunCoordinator.Snapshot> restored = decode(backup);
                loadedFromBackup = true;
                return restored;
            } catch (IOException backupFailure) {
                if (primaryFailure != null) primaryFailure.addSuppressed(backupFailure);
                else primaryFailure = backupFailure;
            }
        }
        throw primaryFailure == null ? new IOException("No valid dungeon run store exists.") : primaryFailure;
    }

    public synchronized void save(List<DungeonRunCoordinator.Snapshot> snapshots) throws IOException {
        if (snapshots == null || snapshots.size() > MAXIMUM_RECORDS) {
            throw new IOException("Dungeon run history exceeds its record limit.");
        }
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("schema", SCHEMA);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (DungeonRunCoordinator.Snapshot snapshot : snapshots) {
            if (snapshot == null || snapshot.leader() == null || snapshot.access() == null
                    || snapshot.state() == null || snapshot.participants().isEmpty()
                    || snapshot.participants().size() > DungeonRunCoordinator.MAXIMUM_PARTICIPANTS
                    || !snapshot.participants().contains(snapshot.leader())
                    || snapshot.wave() < 0 || snapshot.wave() > snapshot.totalWaves()
                    || snapshot.totalWaves() < 1
                    || snapshot.totalWaves() > DungeonRunCoordinator.MAXIMUM_WAVES
                    || snapshot.createdAt() < 0L || snapshot.updatedAt() < snapshot.createdAt()
                    || snapshot.expiresAt() <= snapshot.createdAt()) {
                throw new IOException("Dungeon run snapshot failed validation.");
            }
            Map<String, Object> row = new HashMap<>();
            row.put("id", snapshot.id());
            row.put("dungeon", snapshot.dungeonId());
            row.put("leader", snapshot.leader().toString());
            row.put("participants", snapshot.participants().stream().map(UUID::toString).toList());
            row.put("wave", snapshot.wave());
            row.put("total-waves", snapshot.totalWaves());
            row.put("state", snapshot.state().name());
            row.put("access", snapshot.access().name());
            row.put("created-at", snapshot.createdAt());
            row.put("updated-at", snapshot.updatedAt());
            row.put("expires-at", snapshot.expiresAt());
            rows.add(row);
        }
        yaml.set("runs", rows);
        if (!safePath(file) || !safePath(backup) || !safePath(temporary) || !safePath(backupTemporary)) {
            throw new IOException("Dungeon run storage path is unsafe.");
        }
        Files.createDirectories(file.getParent());
        if (!safePath(file) || !safePath(backup) || !safePath(temporary) || !safePath(backupTemporary)) {
            throw new IOException("Dungeon run storage paths became unsafe after directory creation.");
        }
        if (!Files.exists(file, LinkOption.NOFOLLOW_LINKS)
                && Files.exists(backup, LinkOption.NOFOLLOW_LINKS) && !loadedFromBackup) {
            throw new IOException("Dungeon run primary is missing while a backup exists; load recovery before saving.");
        }
        try {
            byte[] snapshot = yaml.saveToString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
            if (snapshot.length > MAXIMUM_FILE_BYTES) throw new IOException("Dungeon run snapshot exceeds its size limit.");
            try (FileChannel channel = FileChannel.open(temporary, StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS)) {
                java.nio.ByteBuffer buffer = java.nio.ByteBuffer.wrap(snapshot);
                while (buffer.hasRemaining()) channel.write(buffer);
                channel.force(true);
            }
            decode(temporary);
            if (Files.exists(file, LinkOption.NOFOLLOW_LINKS)) {
                if (safeRegularFile(file)) {
                    boolean primaryValid = true;
                    try { decode(file); }
                    catch (IOException invalidPrimary) { primaryValid = false; }
                    if (primaryValid) {
                        SafeFileIO.copyRegularFileNoFollow(file, backupTemporary, MAXIMUM_FILE_BYTES);
                        decode(backupTemporary);
                        atomicMove(backupTemporary, backup);
                    } else {
                        if (!safeRegularFile(backup)) throw new IOException(
                                "Existing dungeon state is invalid and no valid backup is available.");
                        decode(backup);
                        if (!loadedFromBackup) {
                            throw new IOException("Invalid dungeon primary has a valid backup; load recovery before saving.");
                        }
                        preserveInvalidPrimary();
                    }
                } else {
                    if (!safeRegularFile(backup)) throw new IOException(
                            "Refusing to replace an unsafe dungeon primary without a valid backup.");
                    decode(backup);
                }
            } else if (Files.exists(backup, LinkOption.NOFOLLOW_LINKS)) {
                if (!safeRegularFile(backup)) throw new IOException("Existing dungeon backup is unsafe.");
                decode(backup);
            }
            atomicMove(temporary, file);
            force(file);
            loadedFromBackup = false;
        } finally {
            Files.deleteIfExists(temporary);
            Files.deleteIfExists(backupTemporary);
        }
    }

    private static List<DungeonRunCoordinator.Snapshot> decode(Path source) throws IOException {
        if (!safePath(source) || !Files.isRegularFile(source, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Dungeon run store is not a safe regular file.");
        }
        if (Files.size(source) < 1L || Files.size(source) > MAXIMUM_FILE_BYTES) {
            throw new IOException("Dungeon run store size is invalid.");
        }
        YamlConfiguration yaml = new YamlConfiguration();
        try { yaml.loadFromString(SafeFileIO.decodeUtf8Strict(SafeFileIO.readRegularFileNoFollow(source, MAXIMUM_FILE_BYTES))); }
        catch (InvalidConfigurationException invalid) {
            throw new IOException("Dungeon run YAML is invalid.", invalid);
        }
        if (yaml.getInt("schema", -1) != SCHEMA) throw new IOException("Unsupported dungeon run schema.");
        List<?> rows = yaml.getList("runs");
        if (rows == null || rows.size() > MAXIMUM_RECORDS) throw new IOException("Dungeon run history is missing or oversized.");
        List<DungeonRunCoordinator.Snapshot> snapshots = new ArrayList<>();
        LinkedHashSet<String> ids = new LinkedHashSet<>();
        for (Object value : rows) {
            if (!(value instanceof Map<?, ?> row)) throw new IOException("Invalid dungeon run record.");
            String id = string(row, "id");
            String dungeon = string(row, "dungeon");
            UUID leader = uuid(row, "leader");
            Object participantsValue = row.get("participants");
            if (!(participantsValue instanceof List<?> participantsList)
                    || participantsList.isEmpty()
                    || participantsList.size() > DungeonRunCoordinator.MAXIMUM_PARTICIPANTS) {
                throw new IOException("Invalid dungeon run participants.");
            }
            LinkedHashSet<UUID> participants = new LinkedHashSet<>();
            for (Object participant : participantsList) {
                if (!(participant instanceof String text)) throw new IOException("Invalid dungeon participant ID.");
                UUID player;
                try { player = UUID.fromString(text); }
                catch (IllegalArgumentException invalid) { throw new IOException("Invalid dungeon participant UUID.", invalid); }
                if (!participants.add(player)) throw new IOException("Duplicate dungeon participant.");
            }
            int wave = integer(row, "wave");
            int totalWaves = integer(row, "total-waves");
            DungeonRunCoordinator.State state;
            DungeonRunCoordinator.Access access;
            try {
                state = DungeonRunCoordinator.State.valueOf(string(row, "state"));
                access = DungeonRunCoordinator.Access.valueOf(string(row, "access"));
            } catch (IllegalArgumentException invalid) {
                throw new IOException("Invalid dungeon run state or access mode.", invalid);
            }
            long createdAt = number(row, "created-at");
            long updatedAt = number(row, "updated-at");
            long expiresAt = number(row, "expires-at");
            if (!ids.add(id) || !participants.contains(leader)
                    || wave < 0 || totalWaves < 1 || totalWaves > DungeonRunCoordinator.MAXIMUM_WAVES
                    || wave > totalWaves || createdAt < 0L || updatedAt < createdAt
                    || expiresAt <= createdAt) throw new IOException("Dungeon run record failed validation.");
            snapshots.add(new DungeonRunCoordinator.Snapshot(id, dungeon, leader, participants,
                    wave, totalWaves, state, access, createdAt, updatedAt, expiresAt));
        }
        return List.copyOf(snapshots);
    }

    private static String string(Map<?, ?> row, String key) throws IOException {
        Object value = row.get(key);
        if (!(value instanceof String text) || text.isBlank()) throw new IOException("Missing dungeon field: " + key);
        return text;
    }

    private static UUID uuid(Map<?, ?> row, String key) throws IOException {
        try { return UUID.fromString(string(row, key)); }
        catch (IllegalArgumentException invalid) { throw new IOException("Invalid dungeon UUID: " + key, invalid); }
    }

    private static int integer(Map<?, ?> row, String key) throws IOException {
        long result = number(row, key);
        if (result < Integer.MIN_VALUE || result > Integer.MAX_VALUE) throw new IOException("Dungeon integer out of range: " + key);
        return (int) result;
    }

    private static long number(Map<?, ?> row, String key) throws IOException {
        Object value = row.get(key);
        if (!(value instanceof Number number)) throw new IOException("Invalid dungeon number: " + key);
        try { return new BigDecimal(number.toString()).longValueExact(); }
        catch (NumberFormatException | ArithmeticException invalid) {
            throw new IOException("Dungeon number is not an exact integer: " + key, invalid);
        }
    }

    private static boolean safeRegularFile(Path path) {
        return path != null && !Files.isSymbolicLink(path)
                && Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS);
    }

    private static void force(Path path) throws IOException {
        try (FileChannel channel = FileChannel.open(path, StandardOpenOption.WRITE, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
            channel.force(true);
        }
    }

    private void preserveInvalidPrimary() throws IOException {
        Path archive = file.resolveSibling(file.getFileName() + ".corrupt-" + UUID.randomUUID());
        if (!safePath(archive)) throw new IOException("Dungeon run corrupt archive path is unsafe.");
        atomicMove(file, archive);
    }

    private static void atomicMove(Path source, Path target) throws IOException {
        try {
            Files.move(source, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException unsupported) {
            throw new IOException("Atomic dungeon state replacement is unavailable.", unsupported);
        }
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
}
