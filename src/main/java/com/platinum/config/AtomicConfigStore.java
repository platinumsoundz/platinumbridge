package com.platinum.config;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Atomic, validated config replacement that preserves the previous valid file. */
public final class AtomicConfigStore {
    private AtomicConfigStore() { }

    public static void save(File target, FileConfiguration configuration) throws IOException {
        Path targetPath = target.toPath();
        Path parent = targetPath.getParent();
        if (parent != null) Files.createDirectories(parent);
        if (Files.exists(targetPath, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
            loadStrict(targetPath);
            Path backup = backupPath(targetPath);
            Files.copy(targetPath, backup, StandardCopyOption.REPLACE_EXISTING);
        }

        Path temporary = targetPath.resolveSibling(targetPath.getFileName() + ".tmp");
        try {
            configuration.save(temporary.toFile());
            forceFile(temporary);
            loadStrict(temporary);
            try {
                Files.move(temporary, targetPath, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException unsupported) {
                Files.move(temporary, targetPath, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private static YamlConfiguration loadStrict(Path path) throws IOException {
        if (!Files.isRegularFile(path) || Files.isSymbolicLink(path)) {
            throw new IOException("Config is not a regular file: " + path.getFileName());
        }
        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.load(path.toFile());
            return yaml;
        } catch (InvalidConfigurationException invalid) {
            throw new IOException("Invalid YAML config: " + path.getFileName(), invalid);
        }
    }

    private static void forceFile(Path path) throws IOException {
        try (var channel = java.nio.channels.FileChannel.open(path,
                java.nio.file.StandardOpenOption.WRITE)) {
            channel.force(true);
        }
    }

    private static Path backupPath(Path target) {
        return target.resolveSibling(target.getFileName() + ".bak");
    }
}
