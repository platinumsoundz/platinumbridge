package com.platinum.core.spawn;

import com.platinum.core.persistence.SafeFileIO;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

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
import java.util.Map;
import java.util.UUID;

/** Crash-safe, bounded and no-follow persistence for the spawn-village blueprint document. */
final class SpawnVillageBlueprintStorage {
    private static final long MAX_FILE_BYTES = 16L * 1024L * 1024L;

    private SpawnVillageBlueprintStorage() { }

    static YamlConfiguration load(Path primary, Path backup) throws IOException {
        requireSafeFile(primary);
        requireSafeFile(backup);
        Path restoreTemp = sibling(primary, ".restore.tmp");
        requireSafeFile(restoreTemp);
        boolean primaryExists = Files.exists(primary, LinkOption.NOFOLLOW_LINKS);
        boolean backupExists = Files.exists(backup, LinkOption.NOFOLLOW_LINKS);
        if (!primaryExists) {
            if (!backupExists) return new YamlConfiguration();
            YamlConfiguration recovered = loadValidated(backup);
            restore(backup, primary);
            return recovered;
        }
        try {
            return loadValidated(primary);
        } catch (IOException primaryFailure) {
            if (!backupExists) {
                throw new IOException("Spawn-village blueprint is corrupt and no backup exists.", primaryFailure);
            }
            YamlConfiguration recovered;
            try {
                recovered = loadValidated(backup);
            } catch (IOException backupFailure) {
                backupFailure.addSuppressed(primaryFailure);
                throw new IOException("Spawn-village primary and backup blueprints are invalid.", backupFailure);
            }
            preserve(primary, ".corrupt-" + UUID.randomUUID());
            restore(backup, primary);
            return recovered;
        }
    }

    static void save(Path primary, Path backup, YamlConfiguration yaml) throws IOException {
        requireSafeFile(primary);
        requireSafeFile(backup);
        Path temporary = sibling(primary, ".tmp");
        Path backupTemporary = sibling(backup, ".tmp");
        requireSafeFile(temporary);
        // A stale or attacker-planted backup temporary must not be left
        // beside the storage transaction, even when this save does not rotate it.
        requireSafeFile(backupTemporary);
        byte[] bytes = yaml.saveToString().getBytes(StandardCharsets.UTF_8);
        if (bytes.length > MAX_FILE_BYTES) {
            throw new IOException("Spawn-village blueprint exceeds the 16 MiB safety limit.");
        }
        Files.createDirectories(primary.toAbsolutePath().normalize().getParent());
        requireSafeFile(primary);
        requireSafeFile(backup);
        requireSafeFile(temporary);
        writeAndSync(temporary, bytes);
        try {
            loadValidated(temporary);
            moveAtomically(temporary, primary);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    static void backup(Path primary, Path backup) throws IOException {
        requireSafeFile(primary);
        requireSafeFile(backup);
        if (!Files.exists(primary, LinkOption.NOFOLLOW_LINKS)) return;
        loadValidated(primary);
        Path temporary = sibling(backup, ".tmp");
        requireSafeFile(temporary);
        try {
            SafeFileIO.copyRegularFileNoFollow(primary, temporary, MAX_FILE_BYTES);
            loadValidated(temporary);
            moveAtomically(temporary, backup);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    static void restore(Path backup, Path primary) throws IOException {
        requireSafeFile(backup);
        requireSafeFile(primary);
        loadValidated(backup);
        if (Files.exists(primary, LinkOption.NOFOLLOW_LINKS)) {
            preserve(primary, ".pre-restore-" + UUID.randomUUID());
        }
        Path temporary = sibling(primary, ".restore.tmp");
        requireSafeFile(temporary);
        try {
            SafeFileIO.copyRegularFileNoFollow(backup, temporary, MAX_FILE_BYTES);
            loadValidated(temporary);
            moveAtomically(temporary, primary);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private static YamlConfiguration loadValidated(Path path) throws IOException {
        requireSafeFile(path);
        if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)
                || Files.size(path) > MAX_FILE_BYTES) {
            throw new IOException("Spawn-village blueprint is missing, unsafe or exceeds 16 MiB.");
        }
        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.loadFromString(SafeFileIO.decodeUtf8Strict(SafeFileIO.readRegularFileNoFollow(path, MAX_FILE_BYTES)));
        } catch (InvalidConfigurationException invalid) {
            throw new IOException("Spawn-village blueprint YAML is invalid.", invalid);
        }
        if (yaml.contains("latest-version") && !yaml.isInt("latest-version")) {
            throw new IOException("Spawn-village blueprint latest-version is not an integer.");
        }
        int latest = yaml.getInt("latest-version", 0);
        if (latest < 0) throw new IOException("Spawn-village blueprint has a negative latest version.");
        if (latest == 0 && yaml.getConfigurationSection("versions") != null
                && !yaml.getConfigurationSection("versions").getKeys(false).isEmpty()) {
            throw new IOException("Spawn-village blueprint has versions but no valid latest-version.");
        }
        if (latest > 0) {
            if (yaml.getConfigurationSection("versions." + latest) == null
                    || yaml.getMapList("versions." + latest + ".blocks").isEmpty()) {
                throw new IOException("Spawn-village latest blueprint version is incomplete.");
            }
            for (Map<?, ?> row : yaml.getMapList("versions." + latest + ".blocks")) {
                if (!(row.get("x") instanceof Number)
                        || !(row.get("y") instanceof Number)
                        || !(row.get("z") instanceof Number)
                        || !(row.get("data") instanceof String data)
                        || data.isBlank()) {
                    throw new IOException("Spawn-village blueprint contains a malformed block row.");
                }
            }
        }
        return yaml;
    }

    private static void preserve(Path source, String suffix) throws IOException {
        requireSafeFile(source);
        Path preserved = source.resolveSibling(source.getFileName() + suffix);
        requireSafeFile(preserved);
        try {
            Files.move(source, preserved, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException unsupported) {
            throw new IOException("Atomic preservation of the previous blueprint is unavailable.", unsupported);
        }
    }

    private static Path sibling(Path source, String suffix) {
        return source.resolveSibling(source.getFileName() + suffix);
    }

    private static void requireSafeFile(Path file) throws IOException {
        Path normalized = file.toAbsolutePath().normalize();
        Path parent = normalized.getParent();
        if (parent != null) requireSafeDirectory(parent);
        if (Files.isSymbolicLink(normalized)) {
            throw new IOException("Spawn-village blueprint path is a symbolic link: " + normalized.getFileName());
        }
        if (Files.exists(normalized, LinkOption.NOFOLLOW_LINKS)
                && !Files.isRegularFile(normalized, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Spawn-village blueprint path is not a regular file: " + normalized.getFileName());
        }
    }

    private static void requireSafeDirectory(Path directory) throws IOException {
        Path current = directory.toAbsolutePath().normalize();
        while (current != null) {
            if (Files.isSymbolicLink(current)) {
                throw new IOException("Spawn-village blueprint directory contains a symbolic link: "
                        + current.getFileName());
            }
            if (Files.exists(current, LinkOption.NOFOLLOW_LINKS)
                    && !Files.isDirectory(current, LinkOption.NOFOLLOW_LINKS)) {
                throw new IOException("Spawn-village blueprint path contains a non-directory component: "
                        + current.getFileName());
            }
            current = current.getParent();
        }
    }

    private static void writeAndSync(Path target, byte[] bytes) throws IOException {
        requireSafeFile(target);
        try (FileChannel channel = FileChannel.open(target, StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS)) {
            ByteBuffer buffer = ByteBuffer.wrap(bytes);
            while (buffer.hasRemaining()) channel.write(buffer);
            channel.force(true);
        }
    }

    private static void moveAtomically(Path source, Path destination) throws IOException {
        requireSafeFile(source);
        requireSafeFile(destination);
        try {
            Files.move(source, destination, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException unsupported) {
            throw new IOException("Atomic spawn-village blueprint replacement is unavailable; refusing a non-atomic save.",
                    unsupported);
        }
    }
}
