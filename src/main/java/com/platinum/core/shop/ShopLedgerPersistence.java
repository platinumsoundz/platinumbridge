package com.platinum.core.shop;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Objects;
import java.util.logging.Logger;

/** Backup-aware bounded YAML persistence for recoverable shop transaction ledgers. */
final class ShopLedgerPersistence {

    static final long MAXIMUM_FILE_BYTES = 32L * 1024L * 1024L;

    private final Path file;
    private final String label;
    private final Logger logger;
    private boolean recoveredFromBackup;
    private boolean damagedPrimary;

    ShopLedgerPersistence(Path file, String label) {
        this.file = Objects.requireNonNull(file, "file");
        this.label = Objects.requireNonNull(label, "label");
        this.logger = Logger.getLogger(ShopLedgerPersistence.class.getName());
    }

    synchronized YamlConfiguration load() throws IOException {
        Path backup = backupPath();
        if (!isSafeParentPath(file) || !isSafePath(backup)
                || !isSafePath(temporaryPath()) || !isSafePath(backupTemporaryPath())
                || !isSafePath(restoreTemporaryPath())) {
            throw new IOException(label + " storage paths are unsafe.");
        }
        boolean primaryPresent = Files.exists(file, java.nio.file.LinkOption.NOFOLLOW_LINKS);
        boolean backupPresent = Files.exists(backup, java.nio.file.LinkOption.NOFOLLOW_LINKS);
        if (!primaryPresent) {
            if (isSafeRegularFile(backup)) {
                recoveredFromBackup = true;
                logger.warning("[Shop] " + label + " primary file missing; recovered the last known-good backup.");
                return read(backup);
            }
            if (backupPresent) throw new IOException(label + " backup is not a safe regular file.");
            return new YamlConfiguration();
        }
        try {
            return read(file);
        } catch (IOException primaryFailure) {
            if (!isSafeRegularFile(backup)) {
                throw new IOException(label + " is invalid and no backup exists; original file was preserved.",
                        primaryFailure);
            }
            try {
                YamlConfiguration recovered = read(backup);
                recoveredFromBackup = true;
                damagedPrimary = true;
                logger.severe("[Shop] " + label
                        + " primary file invalid; recovered from backup and preserved the damaged primary.");
                return recovered;
            } catch (IOException backupFailure) {
                backupFailure.addSuppressed(primaryFailure);
                throw new IOException(label + " primary and backup are both invalid; both were preserved.",
                        backupFailure);
            }
        }
    }

    synchronized void save(YamlConfiguration yaml) throws IOException {
        Objects.requireNonNull(yaml, "yaml");
        Path temporary = temporaryPath();
        Path backupTemporary = backupTemporaryPath();
        Path backup = backupPath();
        if (!isSafeParentPath(file) || !isSafePath(backup) || !isSafePath(temporary)
                || !isSafePath(backupTemporary) || !isSafePath(restoreTemporaryPath())) {
            throw new IOException(label + " storage paths are unsafe.");
        }
        Files.createDirectories(file.getParent());
        assertSafeReplacePath(file, backup);
        assertSafeWritePath(backup);
        assertSafeWritePath(temporary);
        assertSafeWritePath(backupTemporary);
        if (Files.exists(file, java.nio.file.LinkOption.NOFOLLOW_LINKS)
                && !isSafeRegularFile(file) && !isSafeRegularFile(backup)) {
            throw new IOException(label + " primary is unsafe and no safe backup is available.");
        }
        try {
            String snapshot = yaml.saveToString();
            if (snapshot.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > MAXIMUM_FILE_BYTES) {
                throw new IOException(label + " exceeds the 32 MiB safety limit.");
            }
            yaml.save(temporary.toFile());
            read(temporary);
            if (isSafeRegularFile(file) && recoveredFromBackup) {
                if (damagedPrimary) {
                    Path archive = file.resolveSibling(file.getFileName()
                            + ".corrupt-" + System.currentTimeMillis());
                    Files.copy(file, archive);
                }
            } else if (isSafeRegularFile(file)) {
                read(file);
                Files.copy(file, backupTemporary, StandardCopyOption.REPLACE_EXISTING);
                move(backupTemporary, backupPath());
            }
            move(temporary, file);
            recoveredFromBackup = false;
            damagedPrimary = false;
        } finally {
            Files.deleteIfExists(temporary);
            Files.deleteIfExists(backupTemporary);
        }
    }

    private YamlConfiguration read(Path source) throws IOException {
        if (!isSafeRegularFile(source)) throw new IOException(label + " is not a safe regular file: " + source);
        if (Files.size(source) > MAXIMUM_FILE_BYTES) {
            throw new IOException(label + " exceeds the 32 MiB safety limit: " + source);
        }
        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.load(source.toFile());
            return yaml;
        } catch (InvalidConfigurationException invalid) {
            throw new IOException(label + " contains invalid YAML: " + source, invalid);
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

    private void assertSafeReplacePath(Path path, Path backup) throws IOException {
        if (!isSafeParentPath(path)) {
            throw new IOException("Refusing to replace through an unsafe " + label + " parent path: " + path.getFileName());
        }
        if (Files.exists(path, java.nio.file.LinkOption.NOFOLLOW_LINKS)
                && !isSafeRegularFile(path) && !isSafeRegularFile(backup)) {
            throw new IOException("Refusing to replace an unsafe " + label + " path without a safe backup: " + path.getFileName());
        }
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

    private void assertSafeWritePath(Path path) throws IOException {
        if (!isSafePath(path)) {
            throw new IOException("Refusing to write through an unsafe " + label + " path: " + path.getFileName());
        }
        if (Files.exists(path, java.nio.file.LinkOption.NOFOLLOW_LINKS)
                && !isSafeRegularFile(path)) {
            throw new IOException("Refusing to write through an unsafe " + label + " path: " + path.getFileName());
        }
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

    private Path restoreTemporaryPath() {
        return file.resolveSibling(file.getFileName() + ".restore.tmp");
    }

    private static void move(Path source, Path destination) throws IOException {
        try {
            Files.move(source, destination, StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
        } catch (java.nio.file.AtomicMoveNotSupportedException unsupported) {
            Files.move(source, destination, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
