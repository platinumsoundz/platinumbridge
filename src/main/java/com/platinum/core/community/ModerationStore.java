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
    private static final long MAXIMUM_FILE_BYTES = 8L * 1024L * 1024L;

    private ModerationStore() { }

    public static YamlConfiguration load(File primary) throws IOException {
        Path primaryPath = primary.toPath().toAbsolutePath().normalize();
        Path backupPath = backupPath(primaryPath);
        if (!isSafeParentPath(primaryPath) || !isSafePath(backupPath)
                || !isSafePath(temporaryPath(primaryPath))
                || !isSafePath(backupTemporaryPath(primaryPath))
                || !isSafePath(restoreTemporaryPath(primaryPath))) {
            throw new IOException("Moderation storage paths are unsafe.");
        }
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
        Path primaryPath = primary.toPath().toAbsolutePath().normalize();
        Path backupPath = backupPath(primaryPath);
        if (!isSafePath(primaryPath) || !isSafePath(backupPath)
                || !isSafePath(backupTemporaryPath(primaryPath))) {
            throw new IOException("Moderation primary or backup path is unsafe.");
        }
        if (!Files.exists(primaryPath, java.nio.file.LinkOption.NOFOLLOW_LINKS)) return;
        loadFile(primaryPath);
        Files.createDirectories(backupPath.getParent());
        if (!isSafeParentPath(primaryPath)) throw new IOException("Moderation storage parent became unsafe.");
        Path backupTemporary = backupTemporaryPath(primaryPath);
        if (!isSafePath(backupTemporary)) throw new IOException("Moderation backup temporary path is unsafe.");
        try {
            Files.copy(primaryPath, backupTemporary, StandardCopyOption.REPLACE_EXISTING);
            forceFile(backupTemporary);
            loadFile(backupTemporary);
            try {
                Files.move(backupTemporary, backupPath, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException unsupported) {
                throw new IOException("Atomic moderation backup rotation is unavailable.", unsupported);
            }
        } finally {
            Files.deleteIfExists(backupTemporary);
        }
    }

    /** Writes a validated replacement through a forced temporary file. */
    public static void save(File primary, YamlConfiguration yaml) throws IOException {
        Path primaryPath = primary.toPath().toAbsolutePath().normalize();
        Path temporary = temporaryPath(primaryPath);
        if (!isSafePath(primaryPath) || !isSafePath(backupPath(primaryPath))
                || !isSafePath(temporary) || !isSafePath(backupTemporaryPath(primaryPath))
                || !isSafePath(restoreTemporaryPath(primaryPath))) {
            throw new IOException("Moderation storage paths are unsafe.");
        }
        Files.createDirectories(primaryPath.getParent());
        if (!isSafeParentPath(primaryPath)) throw new IOException("Moderation storage parent became unsafe.");
        rotateBackup(primary);

        try {
            yaml.save(temporary.toFile());
            if (Files.size(temporary) > MAXIMUM_FILE_BYTES) {
                throw new IOException("Moderation data exceeds the 8 MiB size limit.");
            }
            forceFile(temporary);
            loadFile(temporary);
            try {
                Files.move(temporary, primaryPath, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException unsupported) {
                throw new IOException("Atomic moderation replacement is unavailable; refusing a non-atomic save.",
                        unsupported);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private static void preserveCorruptPrimary(Path primary) throws IOException {
        if (!Files.exists(primary, java.nio.file.LinkOption.NOFOLLOW_LINKS)) return;
        if (!isSafeParentPath(primary)
                || (!Files.isSymbolicLink(primary)
                && !Files.isRegularFile(primary, java.nio.file.LinkOption.NOFOLLOW_LINKS))) {
            throw new IOException("Damaged moderation primary path is unsafe.");
        }
        Path archive = primary.resolveSibling(primary.getFileName() + ".corrupt-" + java.util.UUID.randomUUID());
        if (!isSafePath(archive)) throw new IOException("Moderation corrupt archive path is unsafe.");
        try {
            Files.move(primary, archive, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException unsupported) {
            throw new IOException("Atomic preservation of damaged moderation data is unavailable.", unsupported);
        }
    }

    private static void forceFile(Path path) throws IOException {
        try (var channel = java.nio.channels.FileChannel.open(path, java.nio.file.StandardOpenOption.WRITE, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
            channel.force(true);
        }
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

    private static Path temporaryPath(Path primary) {
        return primary.resolveSibling(primary.getFileName() + ".tmp");
    }

    private static Path backupTemporaryPath(Path primary) {
        return primary.resolveSibling(primary.getFileName() + ".bak.tmp");
    }

    private static Path restoreTemporaryPath(Path primary) {
        return primary.resolveSibling(primary.getFileName() + ".restore.tmp");
    }

    private static YamlConfiguration loadFile(Path path) throws IOException {
        if (!isSafePath(path) || !Files.isRegularFile(path, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Moderation data is not a safe regular file: " + path.getFileName());
        }
        if (Files.size(path) > MAXIMUM_FILE_BYTES) {
            throw new IOException("Moderation data exceeds the 8 MiB size limit.");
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
        Path temporary = restoreTemporaryPath(primary);
        if (!isSafeParentPath(primary) || !isSafePath(backup) || !isSafePath(temporary)) {
            throw new IOException("Moderation restore paths are unsafe.");
        }
        Files.createDirectories(primary.getParent());
        if (!isSafeParentPath(primary)) throw new IOException("Moderation restore parent became unsafe.");
        try {
            Files.copy(backup, temporary, StandardCopyOption.REPLACE_EXISTING);
            forceFile(temporary);
            loadFile(temporary);
            // Archive only after the staged recovery candidate is independently valid.
            preserveCorruptPrimary(primary);
            try {
                Files.move(temporary, primary, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException unsupported) {
                throw new IOException("Atomic moderation restore is unavailable; refusing a non-atomic restore.",
                        unsupported);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
