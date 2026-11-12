package com.platinum.core.property;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Objects;
import java.util.logging.Logger;

/**
 * Strict, backup-aware persistence for player property claims.
 *
 * <p>Unlike Bukkit's loadConfiguration helper, this store never silently
 * converts a malformed existing file into an empty configuration.</p>
 */
final class PropertyDataStore {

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
        if (!Files.exists(file)) {
            if (Files.isRegularFile(backup)) {
                cache = read(backup);
                recoveredFromBackup = true;
                logger.warning("Primary property data is missing; loaded the last known-good backup.");
            } else {
                cache = new YamlConfiguration();
            }
            return cache;
        }

        try {
            cache = read(file);
            return cache;
        } catch (IllegalStateException primaryFailure) {
            if (!Files.isRegularFile(backup)) {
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
        Files.createDirectories(file.getParent());
        Path backup = backupPath();

        if (Files.isRegularFile(file) && recoveredFromBackup) {
            if (damagedPrimary) {
                Path preserved = file.resolveSibling(file.getFileName()
                        + ".corrupt-" + System.currentTimeMillis());
                Files.copy(file, preserved);
            }
            // Keep the known-good backup: the current primary was not trusted.
        } else if (Files.isRegularFile(file)) {
            Files.copy(file, backup, StandardCopyOption.REPLACE_EXISTING);
        }

        Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
        try {
            updated.save(temporary.toFile());
            try {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException unsupported) {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            }
            cache = updated;
            recoveredFromBackup = false;
            damagedPrimary = false;
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private YamlConfiguration read(Path source) {
        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.load(source.toFile());
            return yaml;
        } catch (IOException | InvalidConfigurationException failure) {
            throw new IllegalStateException("Could not safely load property data from " + source, failure);
        }
    }

    private Path backupPath() {
        return file.resolveSibling(file.getFileName() + ".bak");
    }
}
