package com.platinum.core.population;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.logging.Logger;

/** Bounded, backup-protected persistence for NPC defeat and respawn state. */
public final class PopulationNpcLifeRepository {
    private static final int SCHEMA_VERSION = 1;
    private static final long MAX_FILE_BYTES = 8L * 1024L * 1024L;
    static final int MAX_RECORDS = 5_000;

    private final Path directory;
    private final Logger logger;

    public PopulationNpcLifeRepository(JavaPlugin plugin) {
        this(Objects.requireNonNull(plugin, "plugin").getDataFolder().toPath(), plugin.getLogger());
    }

    PopulationNpcLifeRepository(Path dataFolder, Logger logger) {
        directory = Objects.requireNonNull(dataFolder, "dataFolder").resolve("population");
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    public Map<UUID, PopulationNpcLifeState> loadAll() throws IOException {
        ensureDirectory();
        Path primary = primary();
        Path backup = backup();
        requireSafe(primary);
        requireSafe(backup);
        boolean hasPrimary = exists(primary);
        boolean hasBackup = exists(backup);
        if (!hasPrimary && !hasBackup) return Map.of();
        IOException primaryFailure = null;
        if (hasPrimary) {
            try { return read(primary); }
            catch (IOException failure) {
                primaryFailure = failure;
                logger.warning("NPC life-state data is invalid; checking backup: " + failure.getMessage());
            }
        }
        if (hasBackup) {
            try {
                logger.warning("Loaded last known-good NPC life-state backup.");
                return read(backup);
            } catch (IOException backupFailure) {
                if (primaryFailure != null) backupFailure.addSuppressed(primaryFailure);
                throw new IOException("Both NPC life-state files are invalid; no defeat data was discarded.", backupFailure);
            }
        }
        throw new IOException("NPC life-state primary is invalid and no backup exists.", primaryFailure);
    }

    public void saveAll(Collection<PopulationNpcLifeState> states) throws IOException {
        Objects.requireNonNull(states, "states");
        if (states.size() > MAX_RECORDS) throw new IOException("NPC life-state record limit exceeded.");
        Map<UUID, PopulationNpcLifeState> unique = new LinkedHashMap<>();
        for (PopulationNpcLifeState state : states) {
            if (state == null) throw new IOException("NPC life-state collection contains null.");
            if (unique.putIfAbsent(state.npcId(), state) != null) {
                throw new IOException("Duplicate NPC life-state identity: " + state.npcId());
            }
        }

        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("schema-version", SCHEMA_VERSION);
        yaml.set("record-count", unique.size());
        for (PopulationNpcLifeState state : unique.values()) {
            String base = "npcs." + state.npcId();
            yaml.set(base + ".status", state.status().name());
            yaml.set(base + ".changed-at", state.changedAtEpochMillis());
            yaml.set(base + ".respawn-at", state.respawnAtEpochMillis());
            yaml.set(base + ".death-world", state.deathWorldKey());
            yaml.set(base + ".death-x", state.deathX());
            yaml.set(base + ".death-y", state.deathY());
            yaml.set(base + ".death-z", state.deathZ());
            yaml.set(base + ".death-cause", state.deathCause());
        }
        byte[] bytes = yaml.saveToString().getBytes(StandardCharsets.UTF_8);
        if (bytes.length > MAX_FILE_BYTES) throw new IOException("NPC life-state file exceeds 8 MiB.");

        ensureDirectory();
        Path target = primary();
        Path temp = temporary();
        Path backup = backup();
        requireSafe(target);
        requireSafe(temp);
        requireSafe(backup);
        try {
            Files.write(temp, bytes);
            try (FileChannel channel = FileChannel.open(temp, StandardOpenOption.WRITE)) {
                channel.force(true);
            }
            if (exists(target) && safeFile(target)) {
                if (isValid(target)) Files.copy(target, backup, StandardCopyOption.REPLACE_EXISTING);
                else if (!isValid(backup)) throw new IOException("Refusing to replace invalid life-state data without a valid backup.");
            } else if (exists(target)) {
                throw new IOException("NPC life-state primary path is unsafe.");
            }
            if (exists(backup) && !safeFile(backup)) throw new IOException("NPC life-state backup path is unsafe.");
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException failure) {
            Files.deleteIfExists(temp);
            throw failure;
        }
    }

    private Map<UUID, PopulationNpcLifeState> read(Path source) throws IOException {
        if (!safeFile(source) || Files.size(source) > MAX_FILE_BYTES) {
            throw new IOException("NPC life-state file is unsafe or exceeds its size limit.");
        }
        YamlConfiguration yaml = new YamlConfiguration();
        try { yaml.load(source.toFile()); }
        catch (IOException | InvalidConfigurationException failure) {
            throw new IOException("Could not parse NPC life-state data.", failure);
        }
        if (yaml.getInt("schema-version", -1) != SCHEMA_VERSION) {
            throw new IOException("Unsupported NPC life-state schema.");
        }
        ConfigurationSection section = yaml.getConfigurationSection("npcs");
        Map<UUID, PopulationNpcLifeState> result = new LinkedHashMap<>();
        if (section != null) {
            if (section.getKeys(false).size() > MAX_RECORDS) throw new IOException("NPC life-state record limit exceeded.");
            for (String rawId : section.getKeys(false)) {
                try {
                    UUID id = UUID.fromString(rawId);
                    ConfigurationSection entry = section.getConfigurationSection(rawId);
                    if (entry == null) throw new IllegalArgumentException("Life-state entry is not a section.");
                    PopulationNpcLifeState state = new PopulationNpcLifeState(id,
                            PopulationNpcLifeState.Status.valueOf(required(entry.getString("status"), "status")),
                            requiredLong(entry, "changed-at"), requiredLong(entry, "respawn-at"),
                            required(entry.getString("death-world"), "death-world"),
                            requiredInt(entry, "death-x"), requiredInt(entry, "death-y"),
                            requiredInt(entry, "death-z"),
                            required(entry.getString("death-cause"), "death-cause"));
                    if (result.putIfAbsent(id, state) != null) throw new IllegalArgumentException("Duplicate NPC life-state.");
                } catch (RuntimeException invalid) {
                    throw new IOException("Invalid NPC life-state entry '" + rawId + "'; refusing partial load.", invalid);
                }
            }
        }
        if (yaml.getInt("record-count", result.size()) != result.size()) {
            throw new IOException("NPC life-state record count does not match its entries.");
        }
        return Map.copyOf(result);
    }

    private boolean isValid(Path path) {
        try { read(path); return true; }
        catch (IOException | RuntimeException invalid) { return false; }
    }

    private void ensureDirectory() throws IOException {
        if (!safeDirectory(directory)) throw new IOException("NPC life-state directory is unsafe.");
        Files.createDirectories(directory);
        if (!safeDirectory(directory)) throw new IOException("NPC life-state directory became unsafe.");
    }

    private Path primary() { return directory.resolve("life-states.yml"); }
    private Path backup() { return directory.resolve("life-states.yml.bak"); }
    private Path temporary() { return directory.resolve("life-states.yml.tmp"); }

    private static String required(String value, String field) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException("Missing " + field + ".");
        return value;
    }
    private static long requiredLong(ConfigurationSection section, String key) {
        if (!section.contains(key)) throw new IllegalArgumentException("Missing " + key + ".");
        return section.getLong(key);
    }
    private static int requiredInt(ConfigurationSection section, String key) {
        if (!section.contains(key)) throw new IllegalArgumentException("Missing " + key + ".");
        return section.getInt(key);
    }
    private static boolean exists(Path path) { return Files.exists(path, LinkOption.NOFOLLOW_LINKS); }
    private static void requireSafe(Path path) throws IOException {
        if (!safePath(path)) throw new IOException("NPC life-state storage path is unsafe.");
    }

    private static boolean safeFile(Path path) {
        return safePath(path) && Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS);
    }
    private static boolean safeDirectory(Path path) {
        if (path == null) return false;
        Path current = path.toAbsolutePath().normalize();
        while (current != null) {
            if (Files.isSymbolicLink(current)) return false;
            if (exists(current) && !Files.isDirectory(current, LinkOption.NOFOLLOW_LINKS)) return false;
            current = current.getParent();
        }
        return true;
    }
    private static boolean safePath(Path path) {
        if (path == null) return false;
        Path current = path.toAbsolutePath().normalize();
        boolean first = true;
        while (current != null) {
            if (Files.isSymbolicLink(current)) return false;
            if (exists(current)) {
                if (first && !Files.isRegularFile(current, LinkOption.NOFOLLOW_LINKS)) return false;
                if (!first && !Files.isDirectory(current, LinkOption.NOFOLLOW_LINKS)) return false;
            }
            first = false;
            current = current.getParent();
        }
        return true;
    }
}
