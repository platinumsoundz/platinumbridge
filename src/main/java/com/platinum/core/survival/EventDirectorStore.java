package com.platinum.core.survival;

import com.platinum.core.setup.TestModeStoragePaths;
import com.platinum.core.setup.TestModeStorageScope;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Bounded YAML persistence for event schedules, participation and claims. */
public final class EventDirectorStore {
    private static final int SCHEMA = 1;
    private static final long MAX_FILE_BYTES = 4L * 1024L * 1024L;
    private static final int MAX_EVENTS = 32;
    private static final int MAX_PARTICIPANTS = 100;
    private static final int MAX_ACTIONS_PER_PLAYER = 16;
    private final Path file;
    private final Path backup;

    public EventDirectorStore(Path dataFolder) {
        this(dataFolder, TestModeStorageScope.live());
    }

    public EventDirectorStore(Path dataFolder, TestModeStorageScope storageScope) {
        file = TestModeStoragePaths.resolve(dataFolder, storageScope, "events/director.yml");
        backup = file.resolveSibling("director.yml.bak");
    }

    public synchronized void save(EventDirectorService director) throws IOException {
        List<EventDirectorService.PersistedEvent> events = director.exportState();
        if (events.size() > MAX_EVENTS) throw new IOException("Event director state exceeds event limit.");
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("schema", SCHEMA);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (EventDirectorService.PersistedEvent event : events) rows.add(encode(event));
        yaml.set("events", rows);
        Path temporary = temporaryPath();
        Path backupTemporary = backupTemporaryPath();
        if (!isSafeParentPath(file) || !isSafePath(backup) || !isSafePath(temporary)
                || !isSafePath(backupTemporary)) {
            throw new IOException("Event director storage paths are unsafe.");
        }
        String snapshot = yaml.saveToString();
        if (snapshot.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > MAX_FILE_BYTES) {
            throw new IOException("Event director file exceeds 4 MiB.");
        }
        Files.createDirectories(file.getParent());
        if (!isSafeParentPath(file) || !isSafePath(temporary) || !isSafePath(backup)
                || !isSafePath(backupTemporary)) {
            throw new IOException("Event director storage paths became unsafe after directory creation.");
        }
        try {
            writeForcedNewNoFollow(temporary, snapshot.getBytes(StandardCharsets.UTF_8));
            if (!isValidStoreFile(temporary)) throw new IOException("Temporary event director snapshot failed validation.");
            if (Files.exists(backup, java.nio.file.LinkOption.NOFOLLOW_LINKS)
                    && !isSafeRegularFile(backup)) {
                throw new IOException("Refusing to replace an unsafe event director backup path.");
            }
            if (Files.exists(backupTemporary, java.nio.file.LinkOption.NOFOLLOW_LINKS)
                    && !isSafeRegularFile(backupTemporary)) {
                throw new IOException("Refusing to write through an unsafe event director backup temporary path.");
            }
            if (Files.exists(file, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
                if (!isSafeRegularFile(file)) {
                    if (!isValidStoreFile(backup)) {
                        throw new IOException("Refusing to replace an unsafe event director primary without a validated backup.");
                    }
                } else {
                    if (Files.size(file) > MAX_FILE_BYTES) {
                        throw new IOException("Existing event director file exceeds safety limit.");
                    }
                    // Never overwrite a known-good backup with a corrupt primary file.
                    try {
                        decode(file);
                    } catch (Exception invalidPreviousState) {
                        if (!isValidStoreFile(backup)) {
                            throw new IOException("Refusing to replace an invalid event director primary without a validated backup.",
                                    invalidPreviousState);
                        }
                    }
                    if (isValidStoreFile(file)) {
                        // Rotation failure aborts this save; both the current primary and old backup stay intact.
                        rotateBackupAtomically(backup, backupTemporary);
                    } else {
                        preserveCorruptPrimary();
                    }
                }
            }
            try {
                Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException unsupported) {
                throw new IOException("Atomic event director replacement is unavailable; refusing a non-atomic save.", unsupported);
            }
            force(file);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    /** Loads primary state or falls back to the previous validated backup. */
    public synchronized boolean loadInto(EventDirectorService director) throws IOException {
        if (!isSafeParentPath(file) || !isSafePath(backup) || !isSafePath(temporaryPath())
                || !isSafePath(backupTemporaryPath())) {
            throw new IOException("Event director storage paths are unsafe.");
        }
        boolean primaryPresent = Files.exists(file, java.nio.file.LinkOption.NOFOLLOW_LINKS);
        boolean backupPresent = Files.exists(backup, java.nio.file.LinkOption.NOFOLLOW_LINKS);
        if (!primaryPresent && !backupPresent) return false;
        IOException primaryFailure = null;
        if (primaryPresent) {
            try {
                director.restoreState(decode(file));
                return true;
            } catch (Exception failure) {
                primaryFailure = new IOException("Primary event director state is invalid.", failure);
            }
        }
        if (backupPresent) {
            try {
                director.restoreState(decode(backup));
                return true;
            } catch (Exception backupFailure) {
                if (primaryFailure != null) primaryFailure.addSuppressed(backupFailure);
                else primaryFailure = new IOException("Backup event director state is invalid.", backupFailure);
            }
        }
        throw primaryFailure == null ? new IOException("No readable event director state exists.") : primaryFailure;
    }

    private static Map<String, Object> encode(EventDirectorService.PersistedEvent event) {
        EventDirectorService.Plan plan = event.plan();
        Map<String, Object> row = new HashMap<>();
        row.put("id", plan.id().toString());
        row.put("kind", plan.kind().name());
        row.put("world", plan.region().worldId().toString());
        row.put("min-x", plan.region().minX());
        row.put("min-y", plan.region().minY());
        row.put("min-z", plan.region().minZ());
        row.put("max-x", plan.region().maxX());
        row.put("max-y", plan.region().maxY());
        row.put("max-z", plan.region().maxZ());
        row.put("intensity", plan.intensity());
        row.put("scheduled-at", plan.scheduledAtMillis());
        row.put("warning-ms", plan.warningMillis());
        row.put("active-ms", plan.activeMillis());
        row.put("resolution-ms", plan.resolutionMillis());
        row.put("status", event.status().name());
        row.put("phase-started-at", event.phaseStartedAtMillis());
        row.put("paused-at", event.pausedAtMillis());
        row.put("timeline-offset", event.timelineOffset());

        List<Map<String, Object>> contributions = new ArrayList<>();
        event.contributions().forEach((player, amount) -> {
            Map<String, Object> item = new HashMap<>();
            item.put("player", player.toString());
            item.put("amount", amount);
            contributions.add(item);
        });
        row.put("contributions", contributions);

        List<Map<String, Object>> histories = new ArrayList<>();
        event.lastActions().forEach((player, actions) -> {
            Map<String, Object> history = new HashMap<>();
            history.put("player", player.toString());
            List<Map<String, Object>> actionRows = new ArrayList<>();
            actions.forEach((action, at) -> {
                Map<String, Object> actionRow = new HashMap<>();
                actionRow.put("id", action);
                actionRow.put("at", at);
                actionRows.add(actionRow);
            });
            history.put("actions", actionRows);
            histories.add(history);
        });
        row.put("last-actions", histories);
        row.put("reward-claims", event.rewardClaims().stream().map(UUID::toString).toList());
        return row;
    }

    private static List<EventDirectorService.PersistedEvent> decode(Path source)
            throws IOException, InvalidConfigurationException {
        byte[] bytes = com.platinum.core.persistence.SafeFileIO.readRegularFileNoFollow(source, MAX_FILE_BYTES);
        if (bytes.length < 1) throw new IOException("Event director file size is invalid.");
        final String text;
        try {
            text = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes)).toString();
        } catch (CharacterCodingException malformed) {
            throw new IOException("Event director file contains malformed UTF-8.", malformed);
        }
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.loadFromString(text);
        if (yaml.getInt("schema", -1) != SCHEMA) throw new IOException("Unsupported event director schema.");
        List<?> rows = yaml.getList("events");
        if (rows == null || rows.size() > MAX_EVENTS) throw new IOException("Event list is missing or oversized.");
        List<EventDirectorService.PersistedEvent> result = new ArrayList<>();
        for (Object value : rows) {
            Map<?, ?> row = requireMap(value, "event");
            UUID id = uuid(row, "id");
            UUID world = uuid(row, "world");
            EventDirectorService.Region region = new EventDirectorService.Region(world,
                    integer(row, "min-x"), integer(row, "min-y"), integer(row, "min-z"),
                    integer(row, "max-x"), integer(row, "max-y"), integer(row, "max-z"));
            EventDirectorService.Plan plan = new EventDirectorService.Plan(id,
                    EventDirectorService.Kind.valueOf(string(row, "kind")), region,
                    integer(row, "intensity"), number(row, "scheduled-at").longValue(),
                    number(row, "warning-ms").longValue(), number(row, "active-ms").longValue(),
                    number(row, "resolution-ms").longValue());
            EventDirectorService.Status status = EventDirectorService.Status.valueOf(string(row, "status"));
            long phaseStarted = number(row, "phase-started-at").longValue();
            long pausedAt = number(row, "paused-at").longValue();
            long offset = number(row, "timeline-offset").longValue();

            Map<UUID, Double> contributions = new HashMap<>();
            for (Object item : requireList(row.get("contributions"), "contributions")) {
                Map<?, ?> entry = requireMap(item, "contribution");
                UUID player = UUID.fromString(string(entry, "player"));
                if (contributions.putIfAbsent(player, number(entry, "amount").doubleValue()) != null) {
                    throw new IOException("Duplicate player contribution.");
                }
                if (contributions.size() > MAX_PARTICIPANTS) throw new IOException("Too many event participants.");
            }

            Map<UUID, Map<String, Long>> lastActions = new HashMap<>();
            for (Object item : requireList(row.get("last-actions"), "last-actions")) {
                Map<?, ?> history = requireMap(item, "action history");
                UUID player = UUID.fromString(string(history, "player"));
                Map<String, Long> actions = new HashMap<>();
                for (Object actionValue : requireList(history.get("actions"), "actions")) {
                    Map<?, ?> action = requireMap(actionValue, "action");
                    String actionId = string(action, "id");
                    long at = number(action, "at").longValue();
                    if (actions.putIfAbsent(actionId, at) != null) throw new IOException("Duplicate event action.");
                    if (actions.size() > MAX_ACTIONS_PER_PLAYER) throw new IOException("Too many actions per participant.");
                }
                if (lastActions.putIfAbsent(player, actions) != null) throw new IOException("Duplicate action history.");
                if (lastActions.size() > MAX_PARTICIPANTS) throw new IOException("Too many participant histories.");
            }

            Set<UUID> claims = new HashSet<>();
            for (Object claim : requireList(row.get("reward-claims"), "reward-claims")) {
                if (!(claim instanceof String claimText) || !claims.add(UUID.fromString(claimText))) {
                    throw new IOException("Invalid or duplicate reward claim.");
                }
            }
            result.add(new EventDirectorService.PersistedEvent(plan, status, phaseStarted,
                    pausedAt, offset, contributions, lastActions, claims));
        }
        return List.copyOf(result);
    }

    private static Map<?, ?> requireMap(Object value, String field) throws IOException {
        if (!(value instanceof Map<?, ?> map)) throw new IOException("Invalid " + field + " record.");
        return map;
    }

    private static List<?> requireList(Object value, String field) throws IOException {
        if (!(value instanceof List<?> list)) throw new IOException("Invalid " + field + " list.");
        return list;
    }

    private static String string(Map<?, ?> map, String key) throws IOException {
        Object value = map.get(key);
        if (!(value instanceof String text) || text.isBlank()) throw new IOException("Invalid event field: " + key);
        return text;
    }

    private static UUID uuid(Map<?, ?> map, String key) throws IOException {
        try { return UUID.fromString(string(map, key)); }
        catch (IllegalArgumentException invalid) { throw new IOException("Invalid UUID field: " + key, invalid); }
    }

    private static Number number(Map<?, ?> map, String key) throws IOException {
        Object value = map.get(key);
        if (!(value instanceof Number number)) throw new IOException("Invalid numeric event field: " + key);
        return number;
    }

    private static int integer(Map<?, ?> map, String key) throws IOException {
        Number value = number(map, key);
        long number = value.longValue();
        if (number < Integer.MIN_VALUE || number > Integer.MAX_VALUE
                || value.doubleValue() != (double) number) throw new IOException("Invalid integer event field: " + key);
        return (int) number;
    }



    private static boolean isValidStoreFile(Path path) {
        try {
            decode(path);
            return true;
        } catch (IOException | InvalidConfigurationException | RuntimeException invalid) {
            return false;
        }
    }

    private void preserveCorruptPrimary() throws IOException {
        if (!isSafeParentPath(file)
                || (!Files.isSymbolicLink(file)
                && !Files.isRegularFile(file, java.nio.file.LinkOption.NOFOLLOW_LINKS))) {
            throw new IOException("Damaged event director primary path is unsafe.");
        }
        Path archive = file.resolveSibling(file.getFileName() + ".corrupt-" + java.util.UUID.randomUUID());
        if (!isSafePath(archive)) throw new IOException("Event director corrupt archive path is unsafe.");
        try {
            Files.move(file, archive, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException unsupported) {
            throw new IOException("Atomic preservation of damaged event director state is unavailable.", unsupported);
        }
    }

    private void rotateBackupAtomically(Path backup, Path backupTemporary) throws IOException {
        try {
            writeForcedCopyNewNoFollow(file, backupTemporary);
            if (!isValidStoreFile(backupTemporary)) {
                throw new IOException("Temporary event director backup failed validation.");
            }
            try {
                Files.move(backupTemporary, backup, StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException unsupported) {
                throw new IOException("Atomic event director backup rotation is unavailable; preserving the existing backup.", unsupported);
            }
        } finally {
            Files.deleteIfExists(backupTemporary);
        }
    }

    private static void writeForcedNewNoFollow(Path destination, byte[] bytes) throws IOException {
        prepareNewTemporary(destination);
        try (FileChannel channel = FileChannel.open(destination, StandardOpenOption.CREATE_NEW,
                StandardOpenOption.WRITE, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
            ByteBuffer buffer = ByteBuffer.wrap(bytes);
            while (buffer.hasRemaining()) channel.write(buffer);
            channel.force(true);
        }
    }

    private static void writeForcedCopyNewNoFollow(Path source, Path destination) throws IOException {
        prepareNewTemporary(destination);
        try (FileChannel input = FileChannel.open(source, StandardOpenOption.READ,
                    java.nio.file.LinkOption.NOFOLLOW_LINKS);
             FileChannel output = FileChannel.open(destination, StandardOpenOption.CREATE_NEW,
                    StandardOpenOption.WRITE, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
            long initialSize = input.size();
            if (initialSize < 1L || initialSize > MAX_FILE_BYTES) {
                throw new IOException("Event director backup source size is invalid.");
            }
            ByteBuffer buffer = ByteBuffer.allocate(8192);
            long total = 0L;
            while (true) {
                int read = input.read(buffer);
                if (read < 0) break;
                if (read == 0) continue;
                total += read;
                if (total > MAX_FILE_BYTES) throw new IOException("Event director backup exceeds its size limit.");
                buffer.flip();
                while (buffer.hasRemaining()) output.write(buffer);
                buffer.clear();
            }
            if (total != initialSize || input.size() != initialSize) {
                throw new IOException("Event director primary changed while its backup was copied.");
            }
            output.force(true);
        }
    }

    private static void prepareNewTemporary(Path path) throws IOException {
        if (Files.exists(path, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
            if (!isSafeRegularFile(path)) throw new IOException("Event director temporary path is unsafe.");
            // Unlink an old regular file (including a hard-link alias) rather
            // than opening it with TRUNCATE_EXISTING.
            Files.delete(path);
        }
        if (!isSafeParentPath(path)) throw new IOException("Event director temporary parent path is unsafe.");
    }

    private Path temporaryPath() {
        return file.resolveSibling(file.getFileName() + ".tmp");
    }

    private Path backupTemporaryPath() {
        return file.resolveSibling(file.getFileName() + ".bak.tmp");
    }

    private static boolean isSafeParentPath(Path path) {
        if (path == null) return false;
        Path current = path.toAbsolutePath().normalize().getParent();
        while (current != null) {
            if (Files.isSymbolicLink(current)) return false;
            if (Files.exists(current, java.nio.file.LinkOption.NOFOLLOW_LINKS)
                    && !Files.isDirectory(current, java.nio.file.LinkOption.NOFOLLOW_LINKS)) return false;
            current = current.getParent();
        }
        return true;
    }

    private static boolean isSafePath(Path path) {
        if (path == null) return false;
        Path current = path.toAbsolutePath().normalize();
        boolean first = true;
        while (current != null) {
            if (Files.isSymbolicLink(current)) return false;
            if (Files.exists(current, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
                if (first && !Files.isRegularFile(current, java.nio.file.LinkOption.NOFOLLOW_LINKS)) return false;
                if (!first && !Files.isDirectory(current, java.nio.file.LinkOption.NOFOLLOW_LINKS)) return false;
            }
            first = false;
            current = current.getParent();
        }
        return true;
    }

    private static boolean isSafeRegularFile(Path path) {
        return isSafePath(path) && Files.isRegularFile(path, java.nio.file.LinkOption.NOFOLLOW_LINKS);
    }

    private static void force(Path path) throws IOException {
        try (FileChannel channel = FileChannel.open(path, StandardOpenOption.WRITE, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
            channel.force(true);
        }
    }
}
