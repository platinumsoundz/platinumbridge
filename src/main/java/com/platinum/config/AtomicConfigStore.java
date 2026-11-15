package com.platinum.config;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Atomic, validated config replacement that preserves the previous valid file. */
public final class AtomicConfigStore {
    private static final long MAXIMUM_FILE_BYTES = 8L * 1024L * 1024L;

    private AtomicConfigStore() { }

    public static void save(File target, FileConfiguration configuration) throws IOException {
        Path targetPath = target.toPath().toAbsolutePath().normalize();
        Path parent = targetPath.getParent();
        Path backup = backupPath(targetPath);
        Path temporary = temporaryPath(targetPath);
        Path backupTemporary = backupTemporaryPath(targetPath);
        if (!isSafePath(targetPath) || !isSafePath(backup) || !isSafePath(temporary)
                || !isSafePath(backupTemporary)) {
            throw new IOException("Config storage paths are unsafe.");
        }
        if (parent != null) Files.createDirectories(parent);
        if (!isSafePath(targetPath) || !isSafePath(backup) || !isSafePath(temporary)
                || !isSafePath(backupTemporary)) {
            throw new IOException("Config storage paths became unsafe after directory creation.");
        }
        try {
            if (Files.exists(targetPath, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
                loadStrict(targetPath);
                Files.copy(targetPath, backupTemporary, StandardCopyOption.REPLACE_EXISTING);
                forceFile(backupTemporary);
                loadStrict(backupTemporary);
                try {
                    Files.move(backupTemporary, backup, StandardCopyOption.REPLACE_EXISTING,
                            StandardCopyOption.ATOMIC_MOVE);
                } catch (AtomicMoveNotSupportedException unsupported) {
                    throw new IOException("Atomic config backup rotation is unavailable; previous backup was preserved.",
                            unsupported);
                }
            }
            byte[] bytes = configuration.saveToString()
                    .getBytes(java.nio.charset.StandardCharsets.UTF_8);
            if (bytes.length > MAXIMUM_FILE_BYTES) {
                throw new IOException("Config exceeds the 8 MiB safety limit.");
            }
            try (var channel = java.nio.channels.FileChannel.open(temporary,
                    java.nio.file.StandardOpenOption.CREATE,
                    java.nio.file.StandardOpenOption.TRUNCATE_EXISTING,
                    java.nio.file.StandardOpenOption.WRITE,
                    java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
                var buffer = java.nio.ByteBuffer.wrap(bytes);
                while (buffer.hasRemaining()) channel.write(buffer);
                channel.force(true);
            }
            loadStrict(temporary);
            try {
                Files.move(temporary, targetPath, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException unsupported) {
                throw new IOException("Atomic config replacement is unavailable; refusing a non-atomic save.", unsupported);
            }
        } finally {
            Files.deleteIfExists(temporary);
            Files.deleteIfExists(backupTemporary);
        }
    }

    static boolean isSafePath(Path path) {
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

    private static Path temporaryPath(Path target) {
        return target.resolveSibling(target.getFileName() + ".tmp");
    }

    private static YamlConfiguration loadStrict(Path path) throws IOException {
        if (!isSafePath(path) || !Files.isRegularFile(path, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Config is not a safe regular file: " + path.getFileName());
        }
        if (Files.size(path) > MAXIMUM_FILE_BYTES) {
            throw new IOException("Config exceeds the 8 MiB safety limit: " + path.getFileName());
        }
        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.load(path.toFile());
            return yaml;
        } catch (InvalidConfigurationException invalid) {
            throw new IOException("Invalid YAML config: " + path.getFileName(), invalid);
        }
    }

    private static void forceFile(Path path) throws IOException {
        try (var channel = java.nio.channels.FileChannel.open(path,
                java.nio.file.StandardOpenOption.WRITE, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
            channel.force(true);
        }
    }

    private static Path backupPath(Path target) {
        return target.resolveSibling(target.getFileName() + ".bak");
    }

    private static Path backupTemporaryPath(Path target) {
        return target.resolveSibling(target.getFileName() + ".bak.tmp");
    }
}
