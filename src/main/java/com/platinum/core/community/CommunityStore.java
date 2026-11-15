package com.platinum.core.community;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Validated primary/backup persistence for community.yml. */
public final class CommunityStore {
    private static final long MAX_FILE_BYTES = 16L * 1024L * 1024L;

    private CommunityStore() { }

    public static YamlConfiguration load(File primary) throws IOException {
        Path primaryPath = primary.toPath().toAbsolutePath().normalize();
        Path backupPath = backupPath(primaryPath);
        if (!isSafeParentPath(primaryPath) || !isSafePath(backupPath)
                || !isSafePath(primaryPath.resolveSibling(primaryPath.getFileName() + ".tmp"))
                || !isSafePath(primaryPath.resolveSibling(primaryPath.getFileName() + ".bak.tmp"))
                || !isSafePath(primaryPath.resolveSibling(primaryPath.getFileName() + ".restore.tmp"))) {
            throw new IOException("Community storage paths are unsafe.");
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
            if (!Files.exists(backupPath, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
                throw new IOException("Community primary is invalid and no backup exists.", primaryFailure);
            }
            try {
                YamlConfiguration recovered = loadFile(backupPath);
                restoreBackup(backupPath, primaryPath);
                return recovered;
            } catch (IOException backupFailure) {
                backupFailure.addSuppressed(primaryFailure);
                throw new IOException("Community primary and backup are both invalid.", backupFailure);
            }
        }
    }

    public static void rotateBackup(File primary) throws IOException {
        Path primaryPath = primary.toPath().toAbsolutePath().normalize();
        Path backupPath = backupPath(primaryPath);
        Path backupTemporary = primaryPath.resolveSibling(primaryPath.getFileName() + ".bak.tmp");
        if (!isSafePath(primaryPath) || !isSafePath(backupPath) || !isSafePath(backupTemporary)) {
            throw new IOException("Community primary or backup path is unsafe.");
        }
        if (!Files.exists(primaryPath, java.nio.file.LinkOption.NOFOLLOW_LINKS)) return;
        loadFile(primaryPath);
        Files.createDirectories(backupPath.getParent());
        if (!isSafeParentPath(primaryPath)) {
            throw new IOException("Community storage parent became unsafe.");
        }
        assertSafeWritePath(backupTemporary);
        assertSafeWritePath(backupPath);
        try {
            Files.copy(primaryPath, backupTemporary, StandardCopyOption.REPLACE_EXISTING);
            try (var channel = java.nio.channels.FileChannel.open(backupTemporary,
                    java.nio.file.StandardOpenOption.WRITE, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
                channel.force(true);
            }
            loadFile(backupTemporary);
            moveAtomically(backupTemporary, backupPath);
        } finally {
            Files.deleteIfExists(backupTemporary);
        }
    }

    public static void save(File primary, YamlConfiguration yaml) throws IOException {
        Path primaryPath = primary.toPath().toAbsolutePath().normalize();
        Path backupPath = backupPath(primaryPath);
        Path temporary = primaryPath.resolveSibling(primaryPath.getFileName() + ".tmp");
        Path backupTemporary = primaryPath.resolveSibling(primaryPath.getFileName() + ".bak.tmp");
        Path restoreTemporary = primaryPath.resolveSibling(primaryPath.getFileName() + ".restore.tmp");
        if (!isSafePath(primaryPath) || !isSafePath(backupPath) || !isSafePath(temporary)
                || !isSafePath(backupTemporary) || !isSafePath(restoreTemporary)) {
            throw new IOException("Community storage paths are unsafe.");
        }
        Files.createDirectories(primaryPath.getParent());
        byte[] bytes = yaml.saveToString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
        if (bytes.length > MAX_FILE_BYTES) {
            throw new IOException("Community data exceeds its 16 MiB safety limit.");
        }
        assertSafeWritePath(temporary);
        assertSafeWritePath(backupTemporary);
        assertSafeWritePath(backupPath);
        try {
            writeAndSync(temporary, bytes);
            // Validate the candidate before it becomes either the recovery copy
            // or the active community store.
            loadFile(temporary);
            writeAndSync(backupTemporary, bytes);
            moveAtomically(backupTemporary, backupPath);
            moveAtomically(temporary, primaryPath);
        } finally {
            Files.deleteIfExists(temporary);
            Files.deleteIfExists(backupTemporary);
        }
    }

    private static void preserveCorruptPrimary(Path primary) throws IOException {
        if (!Files.exists(primary, java.nio.file.LinkOption.NOFOLLOW_LINKS)) return;
        if (!isSafeParentPath(primary)
                || (!Files.isSymbolicLink(primary)
                && !Files.isRegularFile(primary, java.nio.file.LinkOption.NOFOLLOW_LINKS))) {
            throw new IOException("Damaged community primary path is unsafe.");
        }
        Path archive = primary.resolveSibling(primary.getFileName() + ".corrupt-" + java.util.UUID.randomUUID());
        if (!isSafePath(archive)) throw new IOException("Community corrupt archive path is unsafe.");
        try {
            Files.move(primary, archive, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException unsupported) {
            throw new IOException("Atomic preservation of damaged community data is unavailable.", unsupported);
        }
    }

    private static void writeAndSync(Path target, byte[] bytes) throws IOException {
        assertSafeWritePath(target);
        try (var channel = java.nio.channels.FileChannel.open(target,
                java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.TRUNCATE_EXISTING,
                java.nio.file.StandardOpenOption.WRITE, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
            java.nio.ByteBuffer buffer = java.nio.ByteBuffer.wrap(bytes);
            while (buffer.hasRemaining()) channel.write(buffer);
            channel.force(true);
        }
    }

    private static void moveAtomically(Path source, Path destination) throws IOException {
        try {
            Files.move(source, destination, StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException unsupported) {
                throw new IOException("Atomic replacement is unavailable; refusing a non-atomic persistence operation.", unsupported);
            }
    }

    private static YamlConfiguration loadFile(Path path) throws IOException {
        if (!isSafePath(path) || !Files.isRegularFile(path, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Community data is not a regular file: " + path.getFileName());
        }
        if (Files.size(path) > MAX_FILE_BYTES) {
            throw new IOException("Community data exceeds its 16 MiB safety limit: " + path.getFileName());
        }
        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.load(path.toFile());
            return yaml;
        } catch (InvalidConfigurationException invalid) {
            throw new IOException("Invalid community YAML: " + path.getFileName(), invalid);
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

    private static void assertSafeWritePath(Path path) throws IOException {
        if (!isSafePath(path)) {
            throw new IOException("Refusing to write through an unsafe community data path: "
                    + path.getFileName());
        }
        if (Files.exists(path, java.nio.file.LinkOption.NOFOLLOW_LINKS)
                && (!Files.isRegularFile(path, java.nio.file.LinkOption.NOFOLLOW_LINKS)
                || Files.isSymbolicLink(path))) {
            throw new IOException("Refusing to write through an unsafe community data path: "
                    + path.getFileName());
        }
    }

    private static Path backupPath(Path primary) {
        return primary.resolveSibling(primary.getFileName() + ".bak");
    }

    private static void restoreBackup(Path backup, Path primary) throws IOException {
        Path temporary = primary.resolveSibling(primary.getFileName() + ".restore.tmp");
        if (!isSafeParentPath(primary) || !isSafePath(backup) || !isSafePath(temporary)
                || !Files.isRegularFile(backup, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Community restore paths are unsafe.");
        }
        Files.createDirectories(primary.getParent());
        assertSafeWritePath(temporary);
        try {
            Files.copy(backup, temporary, StandardCopyOption.REPLACE_EXISTING);
            try (var channel = java.nio.channels.FileChannel.open(temporary,
                    java.nio.file.StandardOpenOption.WRITE, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
                channel.force(true);
            }
            loadFile(temporary);

            // Do not move the primary aside until the copied recovery candidate
            // has been forced and independently parsed.
            preserveCorruptPrimary(primary);
            try {
                Files.move(temporary, primary, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException unsupported) {
                throw new IOException("Atomic replacement is unavailable; refusing a non-atomic persistence operation.", unsupported);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
