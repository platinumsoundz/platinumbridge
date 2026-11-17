package com.platinum.core.property;

import com.platinum.core.persistence.SafeFileIO;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.Objects;
import java.util.logging.Logger;

/**
 * Strict, backup-aware persistence for player property claims.
 *
 * <p>Unlike Bukkit's loadConfiguration helper, this store never silently
 * converts a malformed existing file into an empty configuration. Backup-only
 * history must be loaded and validated before a save can replace the primary.</p>
 */
final class PropertyDataStore {

    private static final long MAXIMUM_FILE_BYTES = 16L * 1024L * 1024L;

    private final Path file;
    private final Logger logger;
    private YamlConfiguration cache;
    private boolean recoveredFromBackup;
    private boolean damagedPrimary;

    PropertyDataStore(Path file, Logger logger) {
        this.file = Objects.requireNonNull(file, "file");
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    synchronized YamlConfiguration load() {
        if (cache != null) return cache;
        Path backup = backupPath();
        // Loading reads only the primary/backup pair. Write-temporary paths
        // are checked at save time so an unrelated stale temp symlink cannot
        // prevent safe read-only recovery from a validated backup.
        if (!isSafeParentPath(file) || !isSafePath(backup)) {
            throw new IllegalStateException("Property storage paths are unsafe: " + file);
        }
        boolean primaryPresent = Files.exists(file, java.nio.file.LinkOption.NOFOLLOW_LINKS);
        boolean backupPresent = Files.exists(backup, java.nio.file.LinkOption.NOFOLLOW_LINKS);
        if (!primaryPresent) {
            if (isSafeRegularFile(backup)) {
                cache = read(backup);
                recoveredFromBackup = true;
                logger.warning("Primary property data is missing; loaded the last known-good backup.");
            } else if (backupPresent) {
                throw new IllegalStateException("Property backup is not a safe regular file: " + backup);
            } else {
                cache = new YamlConfiguration();
            }
            return cache;
        }

        try {
            cache = read(file);
            return cache;
        } catch (IllegalStateException primaryFailure) {
            if (!isSafeRegularFile(backup)) {
                logger.severe("Property data is malformed and no valid backup exists; refusing to replace the existing file.");
                throw primaryFailure;
            }
            cache = read(backup);
            recoveredFromBackup = true;
            damagedPrimary = true;
            logger.severe("Property data is malformed. The damaged primary file was preserved; "
                    + "loaded the last known-good backup. Repair the primary file before normal operation.");
            return cache;
        }
    }

    synchronized void save(YamlConfiguration updated) throws IOException {
        Objects.requireNonNull(updated, "updated");
        Path backup = backupPath();
        Path temporary = temporaryPath();
        Path backupTemporary = backupTemporaryPath();
        if (!isSafeParentPath(file) || !isSafePath(backup) || !isSafePath(temporary)
                || !isSafePath(backupTemporary)) {
            throw new IOException("Property storage paths are unsafe.");
        }
        Files.createDirectories(file.getParent());
        if (!isSafeParentPath(file)
                || (!isSafePath(file) && !(recoveredFromBackup && Files.isSymbolicLink(file)))
                || !isSafePath(backup) || !isSafePath(temporary) || !isSafePath(backupTemporary)) {
            throw new IOException("Property storage paths became unsafe after directory creation.");
        }
        byte[] snapshot = updated.saveToString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
        if (snapshot.length > MAXIMUM_FILE_BYTES) {
            throw new IOException("Property data exceeds the 16 MiB safety limit.");
        }
        if (Files.exists(backup, java.nio.file.LinkOption.NOFOLLOW_LINKS)
                && !isSafeRegularFile(backup)) {
            throw new IOException("Refusing to replace an unsafe property backup path.");
        }
        if (Files.exists(file, java.nio.file.LinkOption.NOFOLLOW_LINKS)
                && !isSafeRegularFile(file) && !isSafeRegularFile(backup)) {
            throw new IOException("Refusing to replace an unsafe property primary without a safe backup.");
        }
        if (Files.exists(temporary, java.nio.file.LinkOption.NOFOLLOW_LINKS)
                && !isSafeRegularFile(temporary)) {
            throw new IOException("Refusing to write through an unsafe property temporary path.");
        }

        if (Files.exists(backupTemporary, java.nio.file.LinkOption.NOFOLLOW_LINKS)
                && !isSafeRegularFile(backupTemporary)) {
            throw new IOException("Refusing to write through an unsafe property backup temporary path.");
        }
        if (!Files.exists(file, java.nio.file.LinkOption.NOFOLLOW_LINKS)
                && Files.exists(backup, java.nio.file.LinkOption.NOFOLLOW_LINKS)
                && !recoveredFromBackup) {
            throw new IOException("Property primary is missing while a backup exists; load and validate recovery before saving.");
        }
        try {
            try (FileChannel channel = FileChannel.open(temporary, StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE,
                    java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
                ByteBuffer buffer = ByteBuffer.wrap(snapshot);
                while (buffer.hasRemaining()) channel.write(buffer);
                channel.force(true);
            }
            YamlConfiguration verifiedSnapshot = read(temporary);
            if (recoveredFromBackup) {
                if (!isSafeRegularFile(backup)) {
                    throw new IOException("Property recovery backup became unsafe before save.");
                }
                read(backup);
                if (damagedPrimary && isSafeRegularFile(file)) {
                    Path preserved = file.resolveSibling(file.getFileName()
                            + ".corrupt-" + java.util.UUID.randomUUID());
                    if (!isSafePath(preserved)) throw new IOException("Property corrupt archive path is unsafe.");
                    try {
                        Files.move(file, preserved, StandardCopyOption.ATOMIC_MOVE);
                    } catch (java.nio.file.AtomicMoveNotSupportedException unsupported) {
                        throw new IOException("Atomic preservation of damaged property data is unavailable.", unsupported);
                    }
                }
                // Keep the validated backup: the primary was not trusted.
            } else if (isSafeRegularFile(file)) {
                read(file); // Do not rotate externally damaged data over the last known-good backup.
                rotateBackupAtomically(backup, backupTemporary);
            }
            try {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException unsupported) {
                throw new IOException("Atomic replacement is unavailable; refusing a non-atomic persistence operation.", unsupported);
            }
            // Use the already validated temporary snapshot. A post-move read could fail
            // after the disk commit and incorrectly report the successful save as failed.
            cache = verifiedSnapshot;
            recoveredFromBackup = false;
            damagedPrimary = false;
        } finally {
            Files.deleteIfExists(temporary);
            Files.deleteIfExists(backupTemporary);
        }
    }

    private YamlConfiguration read(Path source) {
        if (!isSafeRegularFile(source)) {
            throw new IllegalStateException("Property data is not a safe regular file: " + source);
        }
        try {
            YamlConfiguration yaml = new YamlConfiguration();
            yaml.loadFromString(SafeFileIO.decodeUtf8Strict(SafeFileIO.readRegularFileNoFollow(source, MAXIMUM_FILE_BYTES)));
            return yaml;
        } catch (IOException | InvalidConfigurationException failure) {
            throw new IllegalStateException("Could not safely load property data from " + source, failure);
        }
    }


    private void rotateBackupAtomically(Path backup, Path backupTemporary) throws IOException {
        try {
            SafeFileIO.copyRegularFileNoFollow(file, backupTemporary, MAXIMUM_FILE_BYTES);
            read(backupTemporary);
            try {
                Files.move(backupTemporary, backup, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException unsupported) {
                throw new IOException("Atomic property backup rotation is unavailable; refusing to replace the known-good backup.", unsupported);
            }
        } finally {
            Files.deleteIfExists(backupTemporary);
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

    private Path backupPath() {
        return file.resolveSibling(file.getFileName() + ".bak");
    }

    private Path temporaryPath() {
        return file.resolveSibling(file.getFileName() + ".tmp");
    }

    private Path backupTemporaryPath() {
        return file.resolveSibling(file.getFileName() + ".bak.tmp");
    }
}
