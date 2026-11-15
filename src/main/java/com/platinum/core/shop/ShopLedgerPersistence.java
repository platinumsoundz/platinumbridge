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

    @FunctionalInterface
    interface Validator {
        void validate(YamlConfiguration yaml) throws IOException;
    }

    synchronized YamlConfiguration load() throws IOException {
        return load(yaml -> { });
    }

    synchronized YamlConfiguration load(Validator validator) throws IOException {
        Objects.requireNonNull(validator, "validator");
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
                YamlConfiguration recovered = read(backup);
                validator.validate(recovered);
                recoveredFromBackup = true;
                logger.warning("[Shop] " + label + " primary file missing; recovered the last known-good backup.");
                return recovered;
            }
            if (backupPresent) throw new IOException(label + " backup is not a safe regular file.");
            return new YamlConfiguration();
        }
        try {
            YamlConfiguration primary = read(file);
            validator.validate(primary);
            return primary;
        } catch (IOException | RuntimeException primaryFailure) {
            if (!isSafeRegularFile(backup)) {
                throw new IOException(label + " is invalid and no validated backup exists; original file was preserved.",
                        primaryFailure);
            }
            try {
                YamlConfiguration recovered = read(backup);
                validator.validate(recovered);
                recoveredFromBackup = true;
                damagedPrimary = true;
                logger.severe("[Shop] " + label
                        + " primary file invalid; recovered from a semantically validated backup.");
                return recovered;
            } catch (IOException | RuntimeException backupFailure) {
                backupFailure.addSuppressed(primaryFailure);
                throw new IOException(label + " primary and backup are both invalid; both were preserved.",
                        backupFailure);
            }
        }
    }

    synchronized void save(YamlConfiguration yaml) throws IOException {
        save(yaml, candidate -> { });
    }

    synchronized void save(YamlConfiguration yaml, Validator validator) throws IOException {
        Objects.requireNonNull(yaml, "yaml");
        Objects.requireNonNull(validator, "validator");
        Path temporary = temporaryPath();
        Path backupTemporary = backupTemporaryPath();
        Path backup = backupPath();
        if (!isSafeParentPath(file) || !isSafePath(backup) || !isSafePath(temporary)
                || !isSafePath(backupTemporary) || !isSafePath(restoreTemporaryPath())) {
            throw new IOException(label + " storage paths are unsafe.");
        }
        Files.createDirectories(file.getParent());
        if (!isSafeParentPath(file) || !isSafePath(backup) || !isSafePath(temporary)
                || !isSafePath(backupTemporary) || !isSafePath(restoreTemporaryPath())) {
            throw new IOException(label + " storage paths became unsafe after directory creation.");
        }
        assertSafeReplacePath(file, backup);
        assertSafeWritePath(backup);
        assertSafeWritePath(temporary);
        assertSafeWritePath(backupTemporary);
        if (Files.exists(file, java.nio.file.LinkOption.NOFOLLOW_LINKS)
                && !isSafeRegularFile(file) && !isSafeRegularFile(backup)) {
            throw new IOException(label + " primary is unsafe and no safe backup is available.");
        }
        try {
            validator.validate(yaml);
            String snapshot = yaml.saveToString();
            if (snapshot.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > MAXIMUM_FILE_BYTES) {
                throw new IOException(label + " exceeds the 32 MiB safety limit.");
            }
            yaml.save(temporary.toFile());
            forceFile(temporary);
            YamlConfiguration candidate = read(temporary);
            validator.validate(candidate);

            if (recoveredFromBackup) {
                if (!isSafeRegularFile(backup)) {
                    throw new IOException(label + " recovery backup became unsafe before save.");
                }
                YamlConfiguration verifiedRecovery = read(backup);
                validator.validate(verifiedRecovery);
                if (damagedPrimary) {
                    preserveDamagedPrimary();
                    // Never rotate the damaged primary over the verified recovery copy.
                }
            } else if (isSafeRegularFile(file)) {
                boolean currentValid = false;
                try {
                    YamlConfiguration current = read(file);
                    validator.validate(current);
                    currentValid = true;
                } catch (IOException | RuntimeException invalidCurrent) {
                    if (!isSafeRegularFile(backup)) {
                        throw new IOException(label + " primary became invalid and no validated backup is available.",
                                invalidCurrent);
                    }
                    YamlConfiguration verifiedBackup = read(backup);
                    validator.validate(verifiedBackup);
                    preserveDamagedPrimary();
                }
                if (currentValid) {
                    Files.copy(file, backupTemporary, StandardCopyOption.REPLACE_EXISTING);
                    forceFile(backupTemporary);
                    YamlConfiguration backupCandidate = read(backupTemporary);
                    validator.validate(backupCandidate);
                    move(backupTemporary, backup);
                }
            } else if (Files.isSymbolicLink(file)) {
                preserveDamagedPrimary();
            }

            move(temporary, file);
            recoveredFromBackup = false;
            damagedPrimary = false;
        } finally {
            Files.deleteIfExists(temporary);
            Files.deleteIfExists(backupTemporary);
        }
    }

    private void preserveDamagedPrimary() throws IOException {
        if (!Files.exists(file, java.nio.file.LinkOption.NOFOLLOW_LINKS)) return;
        if (!isSafeParentPath(file)
                || (!Files.isSymbolicLink(file)
                && !Files.isRegularFile(file, java.nio.file.LinkOption.NOFOLLOW_LINKS))) {
            throw new IOException(label + " damaged primary path cannot be safely archived.");
        }
        Path archive = file.resolveSibling(file.getFileName() + ".corrupt-" + java.util.UUID.randomUUID());
        if (!isSafePath(archive)) throw new IOException(label + " corrupt archive path is unsafe.");
        try {
            Files.move(file, archive, StandardCopyOption.ATOMIC_MOVE);
        } catch (java.nio.file.AtomicMoveNotSupportedException unsupported) {
            throw new IOException("Atomic preservation of damaged " + label + " is unavailable.", unsupported);
        }
    }

    private static void forceFile(Path path) throws IOException {
        try (var channel = java.nio.channels.FileChannel.open(path,
                java.nio.file.StandardOpenOption.WRITE, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
            channel.force(true);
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
                throw new IOException("Atomic replacement is unavailable; refusing a non-atomic persistence operation.", unsupported);
            }
    }
}
