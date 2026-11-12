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

    synchronized YamlConfiguration load() throws IOException {
        Path backup = backupPath();
        if (!Files.exists(file)) {
            if (!Files.isRegularFile(backup)) return new YamlConfiguration();
            recoveredFromBackup = true;
            logger.warning("[Atlas] " + label + " primary file is missing; loaded its last known-good backup.");
            return read(backup);
        }
        try {
            return read(file);
        } catch (IOException primaryFailure) {
            if (!Files.isRegularFile(backup)) {
                throw new IOException("[Atlas] " + label
                        + " primary file is invalid and no backup exists; original file was preserved.",
                        primaryFailure);
            }
            try {
                YamlConfiguration recovered = read(backup);
                recoveredFromBackup = true;
                damagedPrimary = true;
                logger.severe("[Atlas] " + label
                        + " primary file is invalid; recovered from backup and preserved the damaged primary.");
                return recovered;
            } catch (IOException backupFailure) {
                backupFailure.addSuppressed(primaryFailure);
                throw new IOException("[Atlas] " + label
                        + " primary and backup files are both invalid; both were preserved.", backupFailure);
            }
        }
    }

    synchronized void save(YamlConfiguration yaml) throws IOException {
        Objects.requireNonNull(yaml, "yaml");
        Files.createDirectories(file.getParent());
        Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
        Path backupTemporary = file.resolveSibling(file.getFileName() + ".bak.tmp");
        Path backup = backupPath();
        try {
            yaml.save(temporary.toFile());
            read(temporary); // Validate the complete snapshot before replacing durable data.

            if (Files.isRegularFile(file) && recoveredFromBackup) {
                if (damagedPrimary) {
                    Path archive = file.resolveSibling(file.getFileName()
                            + ".corrupt-" + System.currentTimeMillis());
                    Files.copy(file, archive);
                }
                // Do not rotate the damaged primary over the known-good backup.
            } else if (Files.isRegularFile(file)) {
                read(file); // Never rotate an externally damaged primary over a good backup.
                Files.copy(file, backupTemporary, StandardCopyOption.REPLACE_EXISTING);
                move(backupTemporary, backup);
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
        if (!Files.isRegularFile(source)) {
            throw new IOException(label + " file is not a regular file: " + source);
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

    private Path backupPath() {
        return file.resolveSibling(file.getFileName() + ".bak");
    }

    private static void move(Path source, Path destination) throws IOException {
        try {
            Files.move(source, destination, StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING);
        } catch (java.nio.file.AtomicMoveNotSupportedException unsupported) {
            Files.move(source, destination, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
