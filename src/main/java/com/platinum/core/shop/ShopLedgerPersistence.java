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
        if (!Files.exists(file)) {
            if (!Files.isRegularFile(backup)) return new YamlConfiguration();
            recoveredFromBackup = true;
            logger.warning("[Shop] " + label + " primary file missing; recovered the last known-good backup.");
            return read(backup);
        }
        try {
            return read(file);
        } catch (IOException primaryFailure) {
            if (!Files.isRegularFile(backup)) {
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
        Files.createDirectories(file.getParent());
        Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
        Path backupTemporary = file.resolveSibling(file.getFileName() + ".bak.tmp");
        try {
            yaml.save(temporary.toFile());
            read(temporary);
            if (Files.isRegularFile(file) && recoveredFromBackup) {
                if (damagedPrimary) {
                    Path archive = file.resolveSibling(file.getFileName()
                            + ".corrupt-" + System.currentTimeMillis());
                    Files.copy(file, archive);
                }
            } else if (Files.isRegularFile(file)) {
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
        if (!Files.isRegularFile(source)) throw new IOException(label + " is not a regular file: " + source);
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

    private Path backupPath() {
        return file.resolveSibling(file.getFileName() + ".bak");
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
