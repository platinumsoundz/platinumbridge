package com.platinum.core.explorer;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

/** Bounded YAML persistence for Atlas first-discovery records. */
public final class DiscoveryStore {
    private static final String ROOT = "discoveries";
    private static final long MAXIMUM_FILE_BYTES = 8L * 1024L * 1024L;
    private final Path file;
    private final Logger logger;

    public DiscoveryStore(Path pluginDataFolder, Logger logger) {
        this.file = pluginDataFolder.resolve("atlas").resolve("discoveries.yml");
        this.logger = logger;
    }

    public List<DiscoveryRecord> load(int maximumRecords) throws IOException {
        if (maximumRecords < 1) throw new IllegalArgumentException("maximumRecords must be positive.");
        if (!Files.exists(file)) return List.of();
        if (Files.size(file) > MAXIMUM_FILE_BYTES) {
            throw new IOException("Atlas discovery file exceeds the 8 MiB safety limit; original file was preserved.");
        }
        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.load(file.toFile());
        } catch (org.bukkit.configuration.InvalidConfigurationException invalid) {
            throw new IOException("Atlas discovery file contains invalid YAML; original file was preserved.", invalid);
        }
        ConfigurationSection section = yaml.getConfigurationSection(ROOT);
        if (section == null) {
            if (yaml.getKeys(false).isEmpty()) return List.of();
            throw new IOException("Discovery history has an unexpected structure; original file was preserved.");
        }

        List<DiscoveryRecord> loaded = new ArrayList<>();
        for (String key : section.getKeys(false)) {
            if (loaded.size() >= maximumRecords) {
                throw new IOException("Atlas discovery file exceeds the configured record limit; original file was preserved.");
            }
            ConfigurationSection entry = section.getConfigurationSection(key);
            if (entry == null) continue;
            try {
                loaded.add(new DiscoveryRecord(
                        entry.getString("world"),
                        entry.getString("profile"),
                        entry.getString("discovery-id"),
                        UUID.fromString(entry.getString("discovered-by", "")),
                        Instant.parse(entry.getString("discovered-at", ""))));
            } catch (RuntimeException invalid) {
                throw new IOException("Atlas discovery file contains an invalid record '" + key
                        + "'; original file was preserved.", invalid);
            }
        }
        return List.copyOf(loaded);
    }

    public synchronized void save(List<DiscoveryRecord> records) throws IOException {
        if (records.size() > DiscoveryRegistry.DEFAULT_MAX_RECORDS) {
            throw new IOException("Atlas discovery snapshot exceeds the configured record limit.");
        }
        YamlConfiguration yaml = new YamlConfiguration();
        int index = 0;
        for (DiscoveryRecord record : records) {
            String key = String.format(java.util.Locale.ROOT, "%05d", index++);
            String path = ROOT + "." + key;
            yaml.set(path + ".world", record.worldName());
            yaml.set(path + ".profile", record.profileId());
            yaml.set(path + ".discovery-id", record.discoveryId());
            yaml.set(path + ".discovered-by", record.discoveredBy().toString());
            yaml.set(path + ".discovered-at", record.discoveredAt().toString());
        }

        Files.createDirectories(file.getParent());
        Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
        yaml.save(temporary.toFile());
        try {
            if (Files.size(temporary) > MAXIMUM_FILE_BYTES) {
                throw new IOException("Atlas discovery snapshot exceeds the 8 MiB safety limit.");
            }
            Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING);
        } catch (java.nio.file.AtomicMoveNotSupportedException unsupported) {
            Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    public Path file() {
        return file;
    }
}
