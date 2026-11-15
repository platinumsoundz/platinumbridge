package com.platinum.core.explorer;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Objects;
import java.util.logging.Logger;

/**
 * Bounded, atomic YAML persistence with last-known-good recovery for Atlas data.
 */
final class AtlasYamlPersistence {

    private final Path file;
    private final long maximumBytes;
    private final String label;
    private final Logger logger;
    private boolean recoveredFromBackup;
    private boolean damagedPrimary;

    AtlasYamlPersistence(Path file, long maximumBytes, String label, Logger logger) {
        this.file = Objects.requireNonNull(file, "file");
        if (maximumBytes < 1) throw new IllegalArgumentException("maximumBytes must be positive.");
        this.maximumBytes = maximumBytes;
        this.label = Objects.requireNonNull(label, "label");
        this.logger = Objects.requireNonNull(logger, "logger");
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
                || !isSafePath(file.resolveSibling(file.getFileName() + ".tmp"))
                || !isSafePath(file.resolveSibling(file.getFileName() + ".bak.tmp"))
                || !isSafePath(file.resolveSibling(file.getFileName() + ".restore.tmp"))) {
            throw new IOException("[Atlas] " + label + " storage paths are unsafe.");
        }
        boolean primaryPresent = Files.exists(file, java.nio.file.LinkOption.NOFOLLOW_LINKS);
        boolean backupPresent = Files.exists(backup, java.nio.file.LinkOption.NOFOLLOW_LINKS);
        if (!primaryPresent) {
            if (isSafeRegularFile(backup)) {
                YamlConfiguration recovered = read(backup);
                validator.validate(recovered);
                recoveredFromBackup = true;
                logger.warning("[Atlas] " + label + " primary file is missing; loaded its last known-good backup.");
                return recovered;
            }
            if (backupPresent) throw new IOException("[Atlas] " + label + " backup is not a safe regular file.");
            return new YamlConfiguration();
        }
        try {
            YamlConfiguration primary = read(file);
            validator.validate(primary);
            return primary;
        } catch (IOException | RuntimeException primaryFailure) {
            if (!isSafeRegularFile(backup)) {
                throw new IOException("[Atlas] " + label
                        + " primary file is invalid and no validated backup exists; original file was preserved.",
                        primaryFailure);
            }
            try {
                YamlConfiguration recovered = read(backup);
                validator.validate(recovered);
                recoveredFromBackup = true;
                damagedPrimary = true;
                logger.severe("[Atlas] " + label
                        + " primary file is invalid; recovered from a semantically validated backup.");
                return recovered;
            } catch (IOException | RuntimeException backupFailure) {
                backupFailure.addSuppressed(primaryFailure);
                throw new IOException("[Atlas] " + label
                        + " primary and backup files are both invalid; both were preserved.", backupFailure);
            }
        }
    }

    synchronized void save(YamlConfiguration yaml) throws IOException {
        save(yaml, candidate -> { });
    }

    synchronized void save(YamlConfiguration yaml, Validator validator) throws IOException {
        Objects.requireNonNull(yaml, "yaml");
        Objects.requireNonNull(validator, "validator");
        Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
        Path backupTemporary = file.resolveSibling(file.getFileName() + ".bak.tmp");
        Path backup = backupPath();
        Path restoreTemporary = file.resolveSibling(file.getFileName() + ".restore.tmp");
        if (!isSafeParentPath(file)) {
            throw new IOException("[Atlas] " + label + " storage parent path is unsafe.");
        }
        assertSafeWritePath(temporary);
        assertSafeWritePath(backupTemporary);
        assertSafeWritePath(backup);
        assertSafeWritePath(restoreTemporary);
        Files.createDirectories(file.getParent());
        if (!isSafeParentPath(file) || !isSafePath(file) || !isSafePath(backup)
                || !isSafePath(temporary) || !isSafePath(backupTemporary)
                || !isSafePath(restoreTemporary)) {
            throw new IOException("[Atlas] " + label + " storage paths became unsafe during directory creation.");
        }
        if (Files.exists(file, java.nio.file.LinkOption.NOFOLLOW_LINKS)
                && !isSafeRegularFile(file) && !isSafeRegularFile(backup)) {
            throw new IOException("[Atlas] " + label + " primary is unsafe and no safe backup is available.");
        }
        if (!Files.exists(file, java.nio.file.LinkOption.NOFOLLOW_LINKS)
                && Files.exists(backup, java.nio.file.LinkOption.NOFOLLOW_LINKS)
                && !recoveredFromBackup) {
            throw new IOException("[Atlas] " + label
                    + " primary is missing while a backup exists; load and validate recovery before saving.");
        }
        try {
            validator.validate(yaml);
            if (yaml.saveToString().getBytes(java.nio.charset.StandardCharsets.UTF_8).length > maximumBytes) {
                throw new IOException("[Atlas] " + label + " snapshot exceeds its " + maximumBytes + " byte safety limit.");
            }
            yaml.save(temporary.toFile());
            forceFile(temporary);
            YamlConfiguration candidate = read(temporary);
            validator.validate(candidate);

            if (recoveredFromBackup) {
                if (!isSafeRegularFile(backup)) {
                    throw new IOException("[Atlas] " + label + " recovery backup became unsafe before save.");
                }
                YamlConfiguration verifiedBackup = read(backup);
                validator.validate(verifiedBackup);
                if (damagedPrimary && isSafeRegularFile(file)) {
                    Path archive = file.resolveSibling(file.getFileName()
                            + ".corrupt-" + java.util.UUID.randomUUID());
                    assertSafeWritePath(archive);
                    move(file, archive);
                }
                // Keep the verified recovery copy; never rotate a damaged primary over it.
            } else if (isSafeRegularFile(file)) {
                boolean currentValid = false;
                try {
                    YamlConfiguration current = read(file);
                    validator.validate(current);
                    currentValid = true;
                } catch (IOException | RuntimeException invalidCurrent) {
                    if (!isSafeRegularFile(backup)) {
                        throw new IOException("[Atlas] " + label
                                + " primary became invalid and no validated backup is available.", invalidCurrent);
                    }
                    YamlConfiguration verifiedBackup = read(backup);
                    validator.validate(verifiedBackup);
                    Path archive = file.resolveSibling(file.getFileName()
                            + ".corrupt-" + java.util.UUID.randomUUID());
                    assertSafeWritePath(archive);
                    move(file, archive);
                }
                if (currentValid) {
                    Files.copy(file, backupTemporary, StandardCopyOption.REPLACE_EXISTING);
                    forceFile(backupTemporary);
                    YamlConfiguration backupCandidate = read(backupTemporary);
                    validator.validate(backupCandidate);
                    move(backupTemporary, backup);
                }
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
        if (!isSafeRegularFile(source)) {
            throw new IOException(label + " file is not a safe regular file: " + source);
        }
        if (Files.size(source) > maximumBytes) {
            throw new IOException(label + " file exceeds its " + maximumBytes + " byte safety limit: " + source);
        }
        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.load(source.toFile());
            return yaml;
        } catch (InvalidConfigurationException invalid) {
            throw new IOException(label + " file contains invalid YAML: " + source, invalid);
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

    private static boolean isSafeRegularFile(Path path) {
        return isSafePath(path) && Files.isRegularFile(path, java.nio.file.LinkOption.NOFOLLOW_LINKS);
    }

    private void assertSafeWritePath(Path path) throws IOException {
        if (!isSafePath(path)) {
            throw new IOException("[Atlas] Refusing to write through an unsafe " + label + " path: "
                    + path.getFileName());
        }
        if (Files.exists(path, java.nio.file.LinkOption.NOFOLLOW_LINKS)
                && !isSafeRegularFile(path)) {
            throw new IOException("[Atlas] Refusing to write through an unsafe " + label + " path: "
                    + path.getFileName());
        }
    }

    private Path backupPath() {
        return file.resolveSibling(file.getFileName() + ".bak");
    }

    private void move(Path source, Path destination) throws IOException {
        assertSafeWritePath(source);
        assertSafeMoveDestination(destination);
        try {
            Files.move(source, destination, StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING);
        } catch (java.nio.file.AtomicMoveNotSupportedException unsupported) {
            throw new IOException("[Atlas] Atomic " + label
                    + " replacement is unavailable; refusing a non-atomic persistence operation.", unsupported);
        }
    }

    private void assertSafeMoveDestination(Path path) throws IOException {
        if (!isSafeParentPath(path)
                || (Files.exists(path, java.nio.file.LinkOption.NOFOLLOW_LINKS)
                && !Files.isSymbolicLink(path)
                && !Files.isRegularFile(path, java.nio.file.LinkOption.NOFOLLOW_LINKS))) {
            throw new IOException("[Atlas] Refusing to replace an unsafe " + label + " destination: "
                    + path.getFileName());
        }
    }

    private static void forceFile(Path path) throws IOException {
        try (var channel = java.nio.channels.FileChannel.open(path, java.nio.file.StandardOpenOption.WRITE)) {
            channel.force(true);
        }
    }
}
