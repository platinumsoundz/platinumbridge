package com.platinum.core.dungeon;

import com.platinum.core.persistence.SafeFileIO;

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
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Durable, bounded registry for managed dungeon instance leases.
 * On load, any lease that was not fully released is marked ORPHANED:
 * a restart never assumes that a Bukkit world is still safely owned.
 */
public final class DungeonInstanceLeaseStore {
    private static final int SCHEMA = 1;
    private static final int MAXIMUM_RECORDS = DungeonInstanceLeaseRules.MAX_ACTIVE_LEASES * 4;
    private static final long MAXIMUM_FILE_BYTES = 512L * 1024L;

    private final Path file;
    private final Path backup;
    private final Path temporary;
    private final Path backupTemporary;
    private boolean loadedFromBackup;

    public DungeonInstanceLeaseStore(Path dataFolder) {
        Path root = dataFolder.toAbsolutePath().normalize();
        Path directory = root.resolve("dungeons");
        this.file = directory.resolve("instances.yml");
        this.backup = directory.resolve("instances.yml.bak");
        this.temporary = directory.resolve("instances.yml.tmp");
        this.backupTemporary = directory.resolve("instances.yml.bak.tmp");
    }

    public synchronized List<DungeonInstanceLeaseRules.Lease> load(Set<String> approvedTemplates)
            throws IOException {
        if (!safePath(file) || !safePath(backup)) throw new IOException("Dungeon instance registry path is unsafe.");
        boolean primary = Files.exists(file, LinkOption.NOFOLLOW_LINKS);
        boolean fallback = Files.exists(backup, LinkOption.NOFOLLOW_LINKS);
        if (!primary && !fallback) {
            loadedFromBackup = false;
            return List.of();
        }
        IOException failure = null;
        if (primary) {
            try {
                List<DungeonInstanceLeaseRules.Lease> loaded = orphanUnreleased(decode(file, null));
                loadedFromBackup = false;
                return loaded;
            } catch (IOException invalid) { failure = invalid; }
        }
        if (fallback) {
            try {
                List<DungeonInstanceLeaseRules.Lease> restored = orphanUnreleased(decode(backup, null));
                loadedFromBackup = true;
                return restored;
            } catch (IOException invalidBackup) {
                if (failure != null) failure.addSuppressed(invalidBackup);
                else failure = invalidBackup;
            }
        }
        throw failure == null ? new IOException("No valid dungeon instance registry exists.") : failure;
    }

    public synchronized void save(List<DungeonInstanceLeaseRules.Lease> leases,
                                  Set<String> approvedTemplates) throws IOException {
        if (leases == null || leases.size() > MAXIMUM_RECORDS) {
            throw new IOException("Dungeon instance registry exceeds its record limit.");
        }
        Set<String> ids = new LinkedHashSet<>();
        Set<String> worlds = new LinkedHashSet<>();
        List<Map<String, Object>> rows = new ArrayList<>();
        for (DungeonInstanceLeaseRules.Lease lease : leases) {
            List<String> blockers = DungeonInstanceLeaseRules.validate(lease, null, lease.createdAt());
            boolean templateApproved = lease.templateId() != null && approvedTemplates != null
                    && approvedTemplates.contains(lease.templateId());
            if (!blockers.isEmpty() || (lease.state() != DungeonInstanceLeaseRules.State.ORPHANED && !templateApproved)
                    || !ids.add(lease.leaseId()) || !worlds.add(lease.worldName())) {
                throw new IOException("Dungeon instance lease failed validation or duplicates another lease.");
            }
            Map<String, Object> row = new HashMap<>();
            row.put("lease-id", lease.leaseId());
            row.put("run-id", lease.runId());
            row.put("template-id", lease.templateId());
            row.put("world-name", lease.worldName());
            row.put("capacity", lease.capacity());
            row.put("created-at", lease.createdAt());
            row.put("expires-at", lease.expiresAt());
            row.put("state", lease.state().name());
            rows.add(row);
        }
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("schema", SCHEMA);
        yaml.set("leases", rows);
        if (!safePath(file) || !safePath(backup) || !safePath(temporary) || !safePath(backupTemporary)) {
            throw new IOException("Dungeon instance registry path is unsafe.");
        }
        Files.createDirectories(file.getParent());
        if (!safePath(file) || !safePath(backup) || !safePath(temporary) || !safePath(backupTemporary)) {
            throw new IOException("Dungeon instance registry paths became unsafe after directory creation.");
        }
        if (!Files.exists(file, LinkOption.NOFOLLOW_LINKS)
                && Files.exists(backup, LinkOption.NOFOLLOW_LINKS) && !loadedFromBackup) {
            throw new IOException("Dungeon instance primary is missing while a backup exists; load recovery before saving.");
        }
        try {
            byte[] snapshot = yaml.saveToString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
            if (snapshot.length > MAXIMUM_FILE_BYTES) throw new IOException("Dungeon instance snapshot exceeds its size limit.");
            try (FileChannel channel = FileChannel.open(temporary, StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS)) {
                java.nio.ByteBuffer buffer = java.nio.ByteBuffer.wrap(snapshot);
                while (buffer.hasRemaining()) channel.write(buffer);
                channel.force(true);
            }
            decode(temporary, null);
            if (Files.exists(file, LinkOption.NOFOLLOW_LINKS)) {
                if (!safeRegularFile(file)) throw new IOException("Existing dungeon instance registry is unsafe.");
                boolean primaryValid = true;
                try { decode(file, null); }
                catch (IOException invalidPrimary) { primaryValid = false; }
                if (primaryValid) {
                    SafeFileIO.copyRegularFileNoFollow(file, backupTemporary, MAXIMUM_FILE_BYTES);
                    decode(backupTemporary, null);
                    atomicMove(backupTemporary, backup);
                } else {
                    if (!safeRegularFile(backup)) {
                        throw new IOException("Existing dungeon instance registry is invalid and no valid backup is available.");
                    }
                    decode(backup, null);
                    if (!loadedFromBackup) {
                        throw new IOException("Invalid dungeon instance primary has a valid backup; load recovery before saving.");
                    }
                    preserveInvalidPrimary();
                }
            } else if (Files.exists(backup, LinkOption.NOFOLLOW_LINKS)) {
                if (!safeRegularFile(backup)) throw new IOException("Existing dungeon instance backup is unsafe.");
                decode(backup, null);
            }
            atomicMove(temporary, file);
            force(file);
            loadedFromBackup = false;
        } finally {
            Files.deleteIfExists(temporary);
            Files.deleteIfExists(backupTemporary);
        }
    }

    private void preserveInvalidPrimary() throws IOException {
        Path archive = file.resolveSibling(file.getFileName() + ".corrupt-" + UUID.randomUUID());
        if (!safePath(archive)) throw new IOException("Dungeon instance corrupt archive path is unsafe.");
        atomicMove(file, archive);
    }

    private static List<DungeonInstanceLeaseRules.Lease> orphanUnreleased(
            List<DungeonInstanceLeaseRules.Lease> leases) {
        // Even RELEASING is not proof that the world folder was removed before
        // the process stopped. Every persisted lease must be reconciled after restart.
        return leases.stream().map(lease -> new DungeonInstanceLeaseRules.Lease(
                lease.leaseId(), lease.runId(), lease.templateId(), lease.worldName(),
                lease.capacity(), lease.createdAt(), lease.expiresAt(),
                DungeonInstanceLeaseRules.State.ORPHANED)).toList();
    }

    private static List<DungeonInstanceLeaseRules.Lease> decode(Path source, Set<String> approvedTemplates)
            throws IOException {
        if (!safePath(source) || !Files.isRegularFile(source, LinkOption.NOFOLLOW_LINKS)
                || Files.size(source) < 1L || Files.size(source) > MAXIMUM_FILE_BYTES) {
            throw new IOException("Dungeon instance registry file is unsafe or oversized.");
        }
        YamlConfiguration yaml = new YamlConfiguration();
        try { yaml.loadFromString(new String(SafeFileIO.readRegularFileNoFollow(source, MAXIMUM_FILE_BYTES),
                java.nio.charset.StandardCharsets.UTF_8)); }
        catch (InvalidConfigurationException invalid) {
            throw new IOException("Dungeon instance registry YAML is invalid.", invalid);
        }
        if (yaml.getInt("schema", -1) != SCHEMA) throw new IOException("Unsupported dungeon instance registry schema.");
        List<?> rows = yaml.getList("leases");
        if (rows == null || rows.size() > MAXIMUM_RECORDS) throw new IOException("Dungeon instance registry is missing or oversized.");
        List<DungeonInstanceLeaseRules.Lease> leases = new ArrayList<>();
        Set<String> ids = new LinkedHashSet<>();
        Set<String> worlds = new LinkedHashSet<>();
        for (Object value : rows) {
            if (!(value instanceof Map<?, ?> row)) throw new IOException("Invalid dungeon instance lease row.");
            String id = string(row, "lease-id");
            String run = string(row, "run-id");
            String template = string(row, "template-id");
            String world = string(row, "world-name");
            int capacity = integer(row, "capacity");
            long created = number(row, "created-at");
            long expires = number(row, "expires-at");
            DungeonInstanceLeaseRules.State state;
            try { state = DungeonInstanceLeaseRules.State.valueOf(string(row, "state")); }
            catch (IllegalArgumentException invalid) { throw new IOException("Invalid dungeon instance lease state.", invalid); }
            var lease = new DungeonInstanceLeaseRules.Lease(id, run, template, world,
                    capacity, created, expires, state);
            if (!ids.add(id) || !worlds.add(world)
                    || !DungeonInstanceLeaseRules.validate(lease, null, created).isEmpty()) {
                throw new IOException("Dungeon instance lease failed validation or duplicates another lease.");
            }
            leases.add(lease);
        }
        return List.copyOf(leases);
    }

    private static String string(Map<?, ?> row, String key) throws IOException {
        Object value = row.get(key);
        if (!(value instanceof String text) || text.isBlank()) throw new IOException("Missing instance lease field: " + key);
        return text;
    }

    private static int integer(Map<?, ?> row, String key) throws IOException {
        long value = number(row, key);
        if (value < Integer.MIN_VALUE || value > Integer.MAX_VALUE) throw new IOException("Instance lease integer is out of range.");
        return (int) value;
    }

    private static long number(Map<?, ?> row, String key) throws IOException {
        Object value = row.get(key);
        if (!(value instanceof Number number)) throw new IOException("Invalid instance lease number: " + key);
        try { return new BigDecimal(number.toString()).longValueExact(); }
        catch (NumberFormatException | ArithmeticException invalid) {
            throw new IOException("Instance lease number is not an exact integer: " + key, invalid);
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
            throw new IOException("Atomic dungeon instance registry replacement is unavailable.", unsupported);
        }
    }
}
