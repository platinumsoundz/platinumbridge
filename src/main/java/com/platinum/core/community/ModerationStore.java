package com.platinum.core.community;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Validated primary/backup persistence for moderation.yml.
 * A damaged primary is never copied over the last known-good backup.
 */
public final class ModerationStore {
    private ModerationStore() { }

    public static YamlConfiguration load(File primary) throws IOException {
        Path primaryPath = primary.toPath();
        Path backupPath = backupPath(primaryPath);
        if (!Files.exists(primaryPath, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
            if (!Files.exists(backupPath, java.nio.file.LinkOption.NOFOLLOW_LINKS)) return new YamlConfiguration();
            YamlConfiguration recovered = loadFile(backupPath);
            restoreBackup(backupPath, primaryPath);
            return recovered;
        }

        try {
            return loadFile(primaryPath);
        } catch (IOException primaryFailure) {
            if (!Files.exists(backupPath)) {
                throw new IOException("Moderation primary is invalid and no backup exists.", primaryFailure);
            }
            try {
                YamlConfiguration recovered = loadFile(backupPath);
                restoreBackup(backupPath, primaryPath);
                return recovered;
            } catch (IOException backupFailure) {
                backupFailure.addSuppressed(primaryFailure);
                throw new IOException("Moderation primary and backup are both invalid.", backupFailure);
            }
        }
    }

    /**
     * Rotates the current primary to .bak only after validating it.
     * A corrupt primary therefore cannot destroy a valid recovery copy.
     */
    public static void rotateBackup(File primary) throws IOException {
        Path primaryPath = primary.toPath();
        if (!Files.exists(primaryPath)) return;
        loadFile(primaryPath);
        Path backupPath = backupPath(primaryPath);
        Files.createDirectories(backupPath.getParent());
        Files.copy(primaryPath, backupPath, StandardCopyOption.REPLACE_EXISTING);
    }

    /** Writes a validated replacement through a forced temporary file. */
    public static void save(File primary, YamlConfiguration yaml) throws IOException {
        Path primaryPath = primary.toPath();
        Files.createDirectories(primaryPath.getParent());
        rotateBackup(primary);
        Path temporary = primaryPath.resolveSibling(primaryPath.getFileName() + ".tmp");
        try {
            yaml.save(temporary.toFile());
            forceFile(temporary);
            try {
                Files.move(temporary, primaryPath, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException unsupported) {
                Files.move(temporary, primaryPath, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private static void forceFile(Path path) throws IOException {
        try (var channel = java.nio.channels.FileChannel.open(path, java.nio.file.StandardOpenOption.WRITE)) {
            channel.force(true);
        }
    }

    private static YamlConfiguration loadFile(Path path) throws IOException {
        if (!Files.isRegularFile(path) || Files.isSymbolicLink(path)) {
            throw new IOException("Moderation data is not a regular file: " + path.getFileName());
        }
        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.load(path.toFile());
            return yaml;
        } catch (InvalidConfigurationException invalid) {
            throw new IOException("Invalid moderation YAML: " + path.getFileName(), invalid);
        }
    }

    private static Path backupPath(Path primary) {
        return primary.resolveSibling(primary.getFileName() + ".bak");
    }

    private static void restoreBackup(Path backup, Path primary) throws IOException {
        Files.createDirectories(primary.getParent());
        Path temporary = primary.resolveSibling(primary.getFileName() + ".restore.tmp");
        try {
            Files.copy(backup, temporary, StandardCopyOption.REPLACE_EXISTING);
            try {
                Files.move(temporary, primary, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException unsupported) {
                Files.move(temporary, primary, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
