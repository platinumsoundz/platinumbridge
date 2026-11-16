package com.platinum.core.explorer;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.nio.file.Path;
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
    private final AtlasYamlPersistence persistence;

    public DiscoveryStore(Path pluginDataFolder, Logger logger) {
        this(pluginDataFolder, com.platinum.core.setup.TestModeStorageScope.live(), logger);
    }

    public DiscoveryStore(Path pluginDataFolder,
                          com.platinum.core.setup.TestModeStorageScope scope,
                          Logger logger) {
        this.file = com.platinum.core.setup.TestModeStoragePaths.resolve(
                pluginDataFolder, scope, "atlas/discoveries.yml");
        this.logger = logger;
        this.persistence = new AtlasYamlPersistence(file, MAXIMUM_FILE_BYTES, "discovery history", logger);
    }

    public List<DiscoveryRecord> load(int maximumRecords) throws IOException {
        if (maximumRecords < 1) throw new IllegalArgumentException("maximumRecords must be positive.");
        YamlConfiguration yaml = persistence.load(candidate -> parse(candidate, maximumRecords));
        return parse(yaml, maximumRecords);
    }

    private List<DiscoveryRecord> parse(YamlConfiguration yaml, int maximumRecords) throws IOException {
        ConfigurationSection section = yaml.getConfigurationSection(ROOT);
        if (section == null) {
            if (yaml.getKeys(false).isEmpty()) return List.of();
            throw new IOException("Discovery history has an unexpected structure; original file was preserved.");
        }

        List<DiscoveryRecord> loaded = new ArrayList<>();
        java.util.Set<String> keys = new java.util.HashSet<>();
        for (String key : section.getKeys(false)) {
            if (loaded.size() >= maximumRecords) {
                throw new IOException("Atlas discovery file exceeds the configured record limit; original file was preserved.");
            }
            ConfigurationSection entry = section.getConfigurationSection(key);
            if (entry == null) {
                throw new IOException("Atlas discovery record '" + key
                        + "' is not a section; original file was preserved.");
            }
            try {
                DiscoveryRecord record = new DiscoveryRecord(
                        entry.getString("world"),
                        entry.getString("profile"),
                        entry.getString("discovery-id"),
                        UUID.fromString(entry.getString("discovered-by", "")),
                        Instant.parse(entry.getString("discovered-at", "")));
                if (!keys.add(record.key())) {
                    throw new IllegalArgumentException("duplicate discovery record key");
                }
                loaded.add(record);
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
        java.util.Set<String> uniqueKeys = new java.util.HashSet<>();
        for (DiscoveryRecord record : records) {
            if (record == null || !uniqueKeys.add(record.key())) {
                throw new IOException("Atlas discovery snapshot contains a null or duplicate record.");
            }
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

        persistence.save(yaml, candidate -> parse(candidate, DiscoveryRegistry.DEFAULT_MAX_RECORDS));
    }

    public Path file() {
        return file;
    }
}
