package com.platinum.core.population;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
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

/**
 * Durable, bounded storage for Living Population identities.
 *
 * <p>Entity UUIDs are deliberately not stored here: the identity repository
 * owns NPC identity and home anchors, while a future runtime adapter owns
 * replaceable entity references. All calls are synchronous and must be made
 * on the server thread.</p>
 */
public final class PopulationNpcRepository {
    static final long MAX_FILE_BYTES = 8L * 1024L * 1024L;
    static final int MAX_NPCS = 5_000;

    private final Path directory;
    private final Logger logger;
    private boolean recoveredFromBackup;
    private boolean damagedPrimary;

    public PopulationNpcRepository(JavaPlugin plugin) {
        this(Objects.requireNonNull(plugin, "plugin").getDataFolder().toPath(),
                plugin.getLogger());
    }

    PopulationNpcRepository(Path dataFolder, Logger logger) {
        this.directory = Objects.requireNonNull(dataFolder, "dataFolder")
                .resolve("population");
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    /**
     * Loads the complete identity index. A malformed primary may fall back to
     * a valid backup; otherwise loading fails closed rather than silently
     * dropping inhabitants and risking duplicate recreation.
     */
    public Map<UUID, PopulationNpcIdentity> loadAll() throws IOException {
        ensureSafeDirectory();
        Path primary = file();
        Path backup = backup();
        Path temporary = temporary();
        requireSafePath(primary);
        requireSafePath(backup);
        requireSafePath(temporary);

        boolean primaryExists = exists(primary);
        boolean backupExists = exists(backup);
        if (!primaryExists && !backupExists) {
            recoveredFromBackup = false;
            damagedPrimary = false;
            return Map.of();
        }

        IOException primaryFailure = null;
        if (primaryExists) {
            try {
                Map<UUID, PopulationNpcIdentity> loaded = read(primary);
                recoveredFromBackup = false;
                damagedPrimary = false;
                return loaded;
            } catch (IOException failure) {
                primaryFailure = failure;
                logger.warning("Living Population primary index is invalid; checking its backup: "
                        + failure.getMessage());
            }
        }

        if (backupExists) {
            try {
                Map<UUID, PopulationNpcIdentity> restored = read(backup);
                recoveredFromBackup = true;
                damagedPrimary = primaryExists;
                logger.warning("Loaded the last known-good Living Population identity backup.");
                return restored;
            } catch (IOException backupFailure) {
                if (primaryFailure != null) backupFailure.addSuppressed(primaryFailure);
                throw new IOException("Both Living Population identity files are invalid; no NPC data was discarded.",
                        backupFailure);
            }
        }
        throw new IOException("Living Population primary identity index is invalid and no backup exists.",
                primaryFailure);
    }

    /** Replaces the identity index using a bounded temporary file and atomic move where supported. */
    public void saveAll(Collection<PopulationNpcIdentity> identities) throws IOException {
        Objects.requireNonNull(identities, "identities");
        ensureSafeDirectory();

        if (identities.size() > MAX_NPCS) {
            throw new IOException("Living Population identity count exceeds the " + MAX_NPCS + " NPC safety limit.");
        }

        Map<UUID, PopulationNpcIdentity> unique = new LinkedHashMap<>();
        for (PopulationNpcIdentity identity : identities) {
            if (identity == null) throw new IOException("Living Population identity collection contains null.");
            if (unique.putIfAbsent(identity.npcId(), identity) != null) {
                throw new IOException("Duplicate Living Population NPC identity: " + identity.npcId());
            }
        }

        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("schema-version", PopulationNpcIdentity.CURRENT_SCHEMA_VERSION);
        yaml.set("npc-count", unique.size());
        for (PopulationNpcIdentity identity : unique.values()) {
            String prefix = "npcs." + identity.npcId();
            yaml.set(prefix + ".role", identity.role().name().toLowerCase(java.util.Locale.ROOT));
            yaml.set(prefix + ".faction-id", identity.factionId());
            yaml.set(prefix + ".display-name", identity.displayName());
            yaml.set(prefix + ".home.world", identity.home().worldKey());
            yaml.set(prefix + ".home.x", identity.home().x());
            yaml.set(prefix + ".home.y", identity.home().y());
            yaml.set(prefix + ".home.z", identity.home().z());
        }

        byte[] bytes = yaml.saveToString().getBytes(StandardCharsets.UTF_8);
        if (bytes.length > MAX_FILE_BYTES) {
            throw new IOException("Living Population identity index exceeds the 8 MiB safety limit.");
        }

        Path target = file();
        Path temp = temporary();
        Path backup = backup();
        Path backupTemp = target.resolveSibling(target.getFileName() + ".bak.tmp");
        requireSafePath(target);
        requireSafePath(temp);
        requireSafePath(backup);
        requireSafePath(backupTemp);
        if (!exists(target) && exists(backup) && !recoveredFromBackup) {
            throw new IOException("Living Population primary is missing while a backup exists; load recovery before saving.");
        }
        try {
            try (FileChannel channel = FileChannel.open(temp, StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE,
                    LinkOption.NOFOLLOW_LINKS)) {
                ByteBuffer buffer = ByteBuffer.wrap(bytes);
                while (buffer.hasRemaining()) channel.write(buffer);
                channel.force(true);
            }
            if (!read(temp).equals(unique)) {
                throw new IOException("Temporary Living Population identity index failed semantic validation.");
            }
            if (exists(backup) && !isSafeRegularFile(backup)) {
                throw new IOException("Refusing to replace an unsafe Living Population backup.");
            }
            if (recoveredFromBackup) {
                if (!isSafeRegularFile(backup) || !isValidIndex(backup)) {
                    throw new IOException("Living Population recovery backup became invalid before save.");
                }
                if (damagedPrimary && exists(target)) {
                    if (!Files.isSymbolicLink(target) && !isSafeRegularFile(target)) {
                        throw new IOException("Damaged Living Population primary cannot be safely archived.");
                    }
                    Path archive = target.resolveSibling(target.getFileName()
                            + ".corrupt-" + java.util.UUID.randomUUID());
                    if (!isSafePath(archive)) throw new IOException("Living Population corrupt archive path is unsafe.");
                    try {
                        Files.move(target, archive, StandardCopyOption.ATOMIC_MOVE);
                    } catch (AtomicMoveNotSupportedException unsupported) {
                        throw new IOException("Atomic preservation of damaged Living Population data is unavailable.", unsupported);
                    }
                }
            } else if (isSafeRegularFile(target)) {
                if (isValidIndex(target)) {
                    Files.copy(target, backupTemp, StandardCopyOption.REPLACE_EXISTING);
                    try (FileChannel channel = FileChannel.open(backupTemp, StandardOpenOption.WRITE,
                            LinkOption.NOFOLLOW_LINKS)) {
                        channel.force(true);
                    }
                    if (!read(backupTemp).equals(read(target))) {
                        throw new IOException("Living Population backup candidate failed semantic validation.");
                    }
                    try {
                        Files.move(backupTemp, backup, StandardCopyOption.REPLACE_EXISTING,
                                StandardCopyOption.ATOMIC_MOVE);
                    } catch (AtomicMoveNotSupportedException unsupported) {
                        throw new IOException("Atomic Living Population backup rotation is unavailable.", unsupported);
                    }
                } else if (isValidIndex(backup)) {
                    Path archive = target.resolveSibling(target.getFileName()
                            + ".corrupt-" + java.util.UUID.randomUUID());
                    if (!isSafePath(archive)) throw new IOException("Living Population corrupt archive path is unsafe.");
                    try {
                        Files.move(target, archive, StandardCopyOption.ATOMIC_MOVE);
                    } catch (AtomicMoveNotSupportedException unsupported) {
                        throw new IOException("Atomic preservation of damaged Living Population data is unavailable.", unsupported);
                    }
                } else {
                    throw new IOException("Refusing to replace an invalid Living Population index without a valid backup.");
                }
            } else if (exists(target)) {
                if (!isSafeRegularFile(backup) || !isValidIndex(backup)) {
                    throw new IOException("Living Population primary is unsafe and no validated backup is available.");
                }
                if (!Files.isSymbolicLink(target)
                        && !Files.isRegularFile(target, LinkOption.NOFOLLOW_LINKS)) {
                    throw new IOException("Living Population primary is a non-regular filesystem object.");
                }
                Path archive = target.resolveSibling(target.getFileName()
                        + ".corrupt-" + java.util.UUID.randomUUID());
                if (!isSafePath(archive)) throw new IOException("Living Population corrupt archive path is unsafe.");
                try {
                    Files.move(target, archive, StandardCopyOption.ATOMIC_MOVE);
                } catch (AtomicMoveNotSupportedException unsupported) {
                    throw new IOException("Atomic preservation of unsafe Living Population primary is unavailable.", unsupported);
                }
            }
            try {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException unsupported) {
                throw new IOException("Atomic replacement is unavailable; refusing a non-atomic persistence operation.", unsupported);
            }
            recoveredFromBackup = false;
            damagedPrimary = false;
        } finally {
            Files.deleteIfExists(temp);
            Files.deleteIfExists(backupTemp);
        }
    }

    private Map<UUID, PopulationNpcIdentity> read(Path source) throws IOException {
        if (!isSafeRegularFile(source)) throw new IOException("NPC identity path is not a safe regular file: " + source);
        if (Files.size(source) > MAX_FILE_BYTES) throw new IOException("NPC identity file exceeds the 8 MiB safety limit.");

        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.load(source.toFile());
        } catch (IOException | InvalidConfigurationException failure) {
            throw new IOException("Could not parse Living Population identity file: " + source, failure);
        }

        int schema = yaml.getInt("schema-version", -1);
        if (schema != PopulationNpcIdentity.CURRENT_SCHEMA_VERSION) {
            throw new IOException("Unsupported Living Population identity schema: " + schema);
        }
        ConfigurationSection section = yaml.getConfigurationSection("npcs");
        Map<UUID, PopulationNpcIdentity> identities = new LinkedHashMap<>();
        if (section != null) {
            if (section.getKeys(false).size() > MAX_NPCS) {
                throw new IOException("Living Population identity count exceeds the " + MAX_NPCS + " NPC safety limit.");
            }
            for (String rawId : section.getKeys(false)) {
                try {
                    UUID id = UUID.fromString(rawId);
                    ConfigurationSection entry = section.getConfigurationSection(rawId);
                    if (entry == null) throw new IllegalArgumentException("NPC entry is not a section.");
                    ConfigurationSection home = entry.getConfigurationSection("home");
                    if (home == null) throw new IllegalArgumentException("NPC home anchor is missing.");
                    Map<String, String> fields = new LinkedHashMap<>();
                    fields.put("schema-version", Integer.toString(PopulationNpcIdentity.CURRENT_SCHEMA_VERSION));
                    fields.put("npc-id", id.toString());
                    fields.put("role", required(entry.getString("role"), "role"));
                    fields.put("faction-id", required(entry.getString("faction-id"), "faction-id"));
                    fields.put("display-name", required(entry.getString("display-name"), "display-name"));
                    fields.put("home-world", required(home.getString("world"), "home.world"));
                    fields.put("home-x", Integer.toString(home.getInt("x", Integer.MIN_VALUE)));
                    fields.put("home-y", Integer.toString(home.getInt("y", Integer.MIN_VALUE)));
                    fields.put("home-z", Integer.toString(home.getInt("z", Integer.MIN_VALUE)));
                    PopulationNpcIdentity identity = PopulationNpcIdentity.fromStorage(fields);
                    if (identities.putIfAbsent(id, identity) != null) {
                        throw new IllegalArgumentException("Duplicate NPC UUID.");
                    }
                } catch (RuntimeException invalid) {
                    throw new IOException("Invalid Living Population identity entry '" + rawId
                            + "'; refusing partial load.", invalid);
                }
            }
        }
        int declaredCount = yaml.getInt("npc-count", identities.size());
        if (declaredCount != identities.size()) {
            throw new IOException("Living Population identity count does not match its stored entries.");
        }
        return Map.copyOf(identities);
    }

    private boolean isValidIndex(Path path) {
        if (!isSafeRegularFile(path)) return false;
        try {
            read(path);
            return true;
        } catch (IOException | RuntimeException invalid) {
            return false;
        }
    }

    private void ensureSafeDirectory() throws IOException {
        if (!isSafeDirectoryPath(directory)) {
            throw new IOException("Living Population storage directory or a parent path is unsafe.");
        }
        Files.createDirectories(directory);
        if (!isSafeDirectoryPath(directory)) {
            throw new IOException("Living Population storage directory became unsafe during creation.");
        }
    }

    private static String required(String value, String field) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException("Missing " + field + ".");
        return value;
    }

    private static boolean exists(Path path) {
        return Files.exists(path, LinkOption.NOFOLLOW_LINKS);
    }

    private void requireSafePath(Path path) throws IOException {
        if (!isSafePath(path)) throw new IOException("Refusing unsafe Living Population storage path: " + path);
    }

    private Path file() { return directory.resolve("npcs.yml"); }
    private Path backup() { return directory.resolve("npcs.yml.bak"); }
    private Path temporary() { return directory.resolve("npcs.yml.tmp"); }

    private static boolean isSafeDirectoryPath(Path path) {
        if (path == null) return false;
        Path current = path.toAbsolutePath().normalize();
        while (current != null) {
            if (Files.isSymbolicLink(current)) return false;
            if (exists(current) && !Files.isDirectory(current, LinkOption.NOFOLLOW_LINKS)) return false;
            current = current.getParent();
        }
        return true;
    }

    private static boolean isSafePath(Path path) {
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

    private static boolean isSafeRegularFile(Path path) {
        return isSafePath(path) && Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS);
    }
}
