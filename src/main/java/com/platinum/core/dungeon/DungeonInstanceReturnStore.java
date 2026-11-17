package com.platinum.core.dungeon;

import com.platinum.core.persistence.SafeFileIO;
import com.platinum.core.setup.TestModeStoragePaths;
import com.platinum.core.setup.TestModeStorageScope;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.channels.FileChannel;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Bounded, atomic persistence for participant return anchors.
 * Records are written before a player is moved into a managed instance and
 * removed only after a successful return teleport.
 */
public final class DungeonInstanceReturnStore {
    public static final int MAXIMUM_RECORDS = 8 * DungeonRunCoordinator.MAXIMUM_PARTICIPANTS;
    private static final int SCHEMA = 1;
    private static final long MAXIMUM_FILE_BYTES = 256L * 1024L;
    private static final double MAXIMUM_COORDINATE = 30_000_000.0D;

    public record ReturnPoint(UUID playerId, String runId, String leaseId,
                              UUID worldId, String worldName,
                              double x, double y, double z, float yaw, float pitch) { }

    private final Path file;
    private final Path backup;
    private final Path temporary;
    private final Path backupTemporary;
    private final Map<UUID, ReturnPoint> records = new LinkedHashMap<>();

    public DungeonInstanceReturnStore(Path dataFolder) {
        this(dataFolder, TestModeStorageScope.live());
    }

    public DungeonInstanceReturnStore(Path dataFolder, TestModeStorageScope storageScope) {
        file = TestModeStoragePaths.resolve(dataFolder, storageScope, "dungeons/return-points.yml");
        backup = file.resolveSibling("return-points.yml.bak");
        temporary = file.resolveSibling("return-points.yml.tmp");
        backupTemporary = file.resolveSibling("return-points.yml.bak.tmp");
    }

    public synchronized List<ReturnPoint> load() throws IOException {
        if (!safePath(file) || !safePath(backup)) throw new IOException("Dungeon return-point path is unsafe.");
        boolean primary = Files.exists(file, LinkOption.NOFOLLOW_LINKS);
        boolean fallback = Files.exists(backup, LinkOption.NOFOLLOW_LINKS);
        if (!primary && !fallback) return List.of();
        IOException failure = null;
        if (primary) {
            try { replace(decode(file)); return snapshots(); }
            catch (IOException invalid) { failure = invalid; }
        }
        if (fallback) {
            try {
                List<ReturnPoint> recovered = decode(backup);
                repairPrimaryFromBackup();
                replace(recovered);
                return snapshots();
            } catch (IOException invalidBackup) {
                if (failure != null) failure.addSuppressed(invalidBackup);
                else failure = invalidBackup;
            }
        }
        throw failure == null ? new IOException("No valid dungeon return-point store exists.") : failure;
    }

    private void repairPrimaryFromBackup() throws IOException {
        if (!safePath(temporary) || !safeRegularFile(backup)) {
            throw new IOException("Dungeon return-point backup cannot safely repair the primary store.");
        }
        try {
            // Stage and validate the recovery candidate before moving the
            // damaged primary out of the way.
            SafeFileIO.copyRegularFileNoFollow(backup, temporary, MAXIMUM_FILE_BYTES);
            decode(temporary);

            if (Files.exists(file, LinkOption.NOFOLLOW_LINKS)) {
                if (!safeRegularFile(file)) throw new IOException("Damaged dungeon return-point primary is unsafe.");
                Path archive = file.resolveSibling(file.getFileName() + ".corrupt-" + UUID.randomUUID());
                if (!safePath(archive)) throw new IOException("Dungeon return-point corrupt archive path is unsafe.");
                atomicMove(file, archive);
            }
            atomicMove(temporary, file);
            force(file);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    public synchronized List<ReturnPoint> snapshots() {
        return List.copyOf(records.values());
    }

    public synchronized ReturnPoint get(UUID playerId) {
        return playerId == null ? null : records.get(playerId);
    }

    public synchronized void put(ReturnPoint point) throws IOException {
        validate(point);
        ReturnPoint previous = records.put(point.playerId(), point);
        try { persist(); }
        catch (IOException failure) {
            if (previous == null) records.remove(point.playerId());
            else records.put(point.playerId(), previous);
            throw failure;
        }
    }

    public synchronized boolean remove(UUID playerId) throws IOException {
        if (playerId == null) return false;
        ReturnPoint previous = records.remove(playerId);
        if (previous == null) return false;
        try { persist(); return true; }
        catch (IOException failure) {
            records.put(playerId, previous);
            throw failure;
        }
    }

    private void replace(List<ReturnPoint> loaded) {
        records.clear();
        for (ReturnPoint point : loaded) records.put(point.playerId(), point);
    }

    private void persist() throws IOException {
        if (records.size() > MAXIMUM_RECORDS) throw new IOException("Dungeon return-point store is full.");
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("schema", SCHEMA);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (ReturnPoint point : records.values()) {
            validate(point);
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("player-id", point.playerId().toString());
            row.put("run-id", point.runId());
            row.put("lease-id", point.leaseId());
            row.put("world-id", point.worldId().toString());
            row.put("world-name", point.worldName());
            row.put("x", point.x());
            row.put("y", point.y());
            row.put("z", point.z());
            row.put("yaw", point.yaw());
            row.put("pitch", point.pitch());
            rows.add(row);
        }
        yaml.set("return-points", rows);
        if (!safePath(file) || !safePath(backup) || !safePath(temporary) || !safePath(backupTemporary)) {
            throw new IOException("Dungeon return-point path is unsafe.");
        }
        Files.createDirectories(file.getParent());
        if (!safePath(file) || !safePath(backup) || !safePath(temporary) || !safePath(backupTemporary)) {
            throw new IOException("Dungeon return-point paths became unsafe after directory creation.");
        }
        if (!Files.exists(file, LinkOption.NOFOLLOW_LINKS)
                && Files.exists(backup, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Dungeon return-point primary is missing while a backup exists; load recovery before saving.");
        }
        try {
            byte[] snapshot = yaml.saveToString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
            if (snapshot.length > MAXIMUM_FILE_BYTES) throw new IOException("Dungeon return-point snapshot exceeds its size limit.");
            try (FileChannel channel = FileChannel.open(temporary, StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS)) {
                java.nio.ByteBuffer buffer = java.nio.ByteBuffer.wrap(snapshot);
                while (buffer.hasRemaining()) channel.write(buffer);
                channel.force(true);
            }
            decode(temporary);
            if (Files.exists(file, LinkOption.NOFOLLOW_LINKS)) {
                if (!safeRegularFile(file)) throw new IOException("Existing return-point store is unsafe.");
                decode(file);
                SafeFileIO.copyRegularFileNoFollow(file, backupTemporary, MAXIMUM_FILE_BYTES);
                decode(backupTemporary);
                atomicMove(backupTemporary, backup);
            } else if (Files.exists(backup, LinkOption.NOFOLLOW_LINKS)) {
                if (!safeRegularFile(backup)) throw new IOException("Existing return-point backup is unsafe.");
                decode(backup);
            }
            atomicMove(temporary, file);
            force(file);
        } finally {
            Files.deleteIfExists(temporary);
            Files.deleteIfExists(backupTemporary);
        }
    }

    private static List<ReturnPoint> decode(Path source) throws IOException {
        if (!safePath(source) || !Files.isRegularFile(source, LinkOption.NOFOLLOW_LINKS)
                || Files.size(source) < 1L || Files.size(source) > MAXIMUM_FILE_BYTES) {
            throw new IOException("Dungeon return-point file is unsafe or oversized.");
        }
        YamlConfiguration yaml = new YamlConfiguration();
        try { yaml.loadFromString(SafeFileIO.decodeUtf8Strict(SafeFileIO.readRegularFileNoFollow(source, MAXIMUM_FILE_BYTES))); }
        catch (InvalidConfigurationException invalid) {
            throw new IOException("Dungeon return-point YAML is invalid.", invalid);
        }
        if (yaml.getInt("schema", -1) != SCHEMA) throw new IOException("Unsupported dungeon return-point schema.");
        List<?> rows = yaml.getList("return-points");
        if (rows == null || rows.size() > MAXIMUM_RECORDS) throw new IOException("Dungeon return-point list is missing or oversized.");
        List<ReturnPoint> result = new ArrayList<>();
        java.util.Set<UUID> players = new java.util.LinkedHashSet<>();
        for (Object value : rows) {
            if (!(value instanceof Map<?, ?> row)) throw new IOException("Invalid dungeon return-point row.");
            ReturnPoint point;
            try {
                point = new ReturnPoint(UUID.fromString(string(row, "player-id")),
                        string(row, "run-id"), string(row, "lease-id"),
                        UUID.fromString(string(row, "world-id")), string(row, "world-name"),
                        decimal(row, "x"), decimal(row, "y"), decimal(row, "z"),
                        (float) decimal(row, "yaw"), (float) decimal(row, "pitch"));
            } catch (IllegalArgumentException invalid) {
                throw new IOException("Dungeon return-point identity is invalid.", invalid);
            }
            validate(point);
            if (!players.add(point.playerId())) throw new IOException("Duplicate player return-point record.");
            result.add(point);
        }
        return List.copyOf(result);
    }

    private static void validate(ReturnPoint point) throws IOException {
        if (point == null || point.playerId() == null || point.worldId() == null
                || point.runId() == null || !point.runId().matches("dungeon-[a-f0-9]{32}")
                || point.leaseId() == null || !point.leaseId().matches("[a-zA-Z0-9][a-zA-Z0-9_-]{7,63}")
                || point.worldName() == null || !point.worldName().matches("[A-Za-z0-9][A-Za-z0-9._-]{0,63}")
                || point.worldName().toLowerCase(java.util.Locale.ROOT).startsWith("pb-dungeon-")
                || !Double.isFinite(point.x()) || !Double.isFinite(point.y()) || !Double.isFinite(point.z())
                || Math.abs(point.x()) > MAXIMUM_COORDINATE || Math.abs(point.z()) > MAXIMUM_COORDINATE
                || point.y() < -2048.0D || point.y() > 2048.0D
                || !Float.isFinite(point.yaw()) || !Float.isFinite(point.pitch())
                || Math.abs(point.yaw()) > 360_000.0F || Math.abs(point.pitch()) > 360_000.0F) {
            throw new IOException("Dungeon return-point record failed validation.");
        }
    }

    private static String string(Map<?, ?> row, String key) throws IOException {
        Object value = row.get(key);
        if (!(value instanceof String text) || text.isBlank()) throw new IOException("Missing return-point field: " + key);
        return text;
    }

    private static double decimal(Map<?, ?> row, String key) throws IOException {
        Object value = row.get(key);
        if (!(value instanceof Number number)) throw new IOException("Invalid return-point number: " + key);
        try {
            double parsed = new BigDecimal(number.toString()).doubleValue();
            if (!Double.isFinite(parsed)) throw new ArithmeticException("not finite");
            return parsed;
        } catch (NumberFormatException | ArithmeticException invalid) {
            throw new IOException("Return-point number is invalid: " + key, invalid);
        }
    }

    private static boolean safeRegularFile(Path path) {
        return path != null && !Files.isSymbolicLink(path)
                && Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS);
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

    private static void force(Path path) throws IOException {
        try (FileChannel channel = FileChannel.open(path, StandardOpenOption.WRITE, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
            channel.force(true);
        }
    }

    private static void atomicMove(Path source, Path target) throws IOException {
        try {
            Files.move(source, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException unsupported) {
            throw new IOException("Atomic dungeon return-point replacement is unavailable.", unsupported);
        }
    }
}
