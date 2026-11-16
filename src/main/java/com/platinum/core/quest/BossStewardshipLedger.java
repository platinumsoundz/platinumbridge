package com.platinum.core.quest;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import com.platinum.core.setup.TestModeStoragePaths;
import com.platinum.core.setup.TestModeStorageScope;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * Shared world-scoped, non-rewarding record of vanilla boss defeats.
 * Boss-specific facades keep separate files and never create or duplicate vanilla drops.
 */
public class BossStewardshipLedger {
    public enum Outcome { FIRST_DEFEAT, REPEAT_DEFEAT, DUPLICATE, UNAVAILABLE }
    public record WorldSnapshot(UUID worldId, long firstDefeatAt, UUID firstEntityId,
                                long totalDefeats, long lastDefeatAt,
                                Map<UUID, Double> firstContributors) {
        public WorldSnapshot { firstContributors = Map.copyOf(firstContributors); }
    }

    private static final int MAXIMUM_WORLDS = 256;
    private static final int MAXIMUM_PROCESSED_ENTITIES = 8192;
    private static final int MAXIMUM_CONTRIBUTORS = 128;
    private static final long MAXIMUM_FILE_BYTES = 2L * 1024L * 1024L;

    private final Logger logger;
    private final String label;
    private final Path file;
    private final Map<UUID, MutableWorld> worlds = new LinkedHashMap<>();
    private final Map<UUID, UUID> processedEntities = new LinkedHashMap<>();
    private boolean available = true;

    public BossStewardshipLedger(JavaPlugin plugin, String bossId) {
        this(plugin, bossId, defaultStorageScope(plugin));
    }

    private static TestModeStorageScope defaultStorageScope(JavaPlugin plugin) {
        if (plugin instanceof com.platinum.Platinum platinum) return platinum.storageScope();
        return TestModeStorageScope.live();
    }

    public BossStewardshipLedger(JavaPlugin plugin, String bossId, TestModeStorageScope storageScope) {
        this(TestModeStoragePaths.resolve(plugin.getDataFolder().toPath(), storageScope,
                        normalizeLabel(bossId) + "/stewardship.yml"),
                plugin.getLogger(), bossId);
    }

    protected BossStewardshipLedger(Path file, Logger logger, String label) {
        this.logger = java.util.Objects.requireNonNull(logger, "logger");
        this.label = normalizeLabel(label);
        this.file = java.util.Objects.requireNonNull(file, "file").toAbsolutePath().normalize();
        load();
    }

    public synchronized boolean available() { return available; }

    public synchronized Outcome recordDefeat(UUID worldId, UUID entityId, long nowMillis,
                                               Map<UUID, Double> contributions) {
        requirePrimaryThread();
        if (!available || worldId == null || entityId == null || nowMillis < 0L
                || contributions == null || contributions.size() > MAXIMUM_CONTRIBUTORS) {
            return Outcome.UNAVAILABLE;
        }
        if (processedEntities.containsKey(entityId)) return Outcome.DUPLICATE;
        if (!worlds.containsKey(worldId) && worlds.size() >= MAXIMUM_WORLDS) return Outcome.UNAVAILABLE;
        if (processedEntities.size() >= MAXIMUM_PROCESSED_ENTITIES) return Outcome.UNAVAILABLE;

        Map<UUID, Double> safeContributors = new LinkedHashMap<>();
        for (Map.Entry<UUID, Double> entry : contributions.entrySet()) {
            if (entry.getKey() == null || entry.getValue() == null
                    || !Double.isFinite(entry.getValue()) || entry.getValue() <= 0.0D) {
                return Outcome.UNAVAILABLE;
            }
            safeContributors.put(entry.getKey(), entry.getValue());
        }

        Map<UUID, MutableWorld> previousWorlds = copyWorlds();
        Map<UUID, UUID> previousEntities = new LinkedHashMap<>(processedEntities);
        MutableWorld world = worlds.computeIfAbsent(worldId, ignored -> new MutableWorld());
        boolean first = world.totalDefeats == 0L;
        if (first) {
            world.firstDefeatAt = nowMillis;
            world.firstEntityId = entityId;
            world.firstContributors.putAll(safeContributors);
        }
        try {
            world.totalDefeats = Math.addExact(world.totalDefeats, 1L);
        } catch (ArithmeticException overflow) {
            worlds.clear();
            worlds.putAll(previousWorlds);
            return Outcome.UNAVAILABLE;
        }
        world.lastDefeatAt = Math.max(world.lastDefeatAt, nowMillis);
        processedEntities.put(entityId, worldId);
        if (persist()) return first ? Outcome.FIRST_DEFEAT : Outcome.REPEAT_DEFEAT;
        worlds.clear();
        worlds.putAll(previousWorlds);
        processedEntities.clear();
        processedEntities.putAll(previousEntities);
        return Outcome.UNAVAILABLE;
    }

    public synchronized WorldSnapshot world(UUID worldId) {
        if (!available || worldId == null) return null;
        MutableWorld world = worlds.get(worldId);
        return world == null ? null : world.snapshot(worldId);
    }

    private void load() {
        if (!safePath(file)) {
            failClosed(displayLabel() + " stewardship path is unsafe.");
            return;
        }
        if (!Files.exists(file, LinkOption.NOFOLLOW_LINKS)) return;
        try {
            if (Files.size(file) > MAXIMUM_FILE_BYTES) throw new IOException("Stewardship file exceeds 2 MiB.");
            YamlConfiguration yaml = new YamlConfiguration();
            try { yaml.load(file.toFile()); }
            catch (InvalidConfigurationException invalid) { throw new IOException("Stewardship YAML is invalid.", invalid); }
            ConfigurationSection root = yaml.getConfigurationSection("worlds");
            if (root == null && !yaml.getKeys(false).isEmpty()) throw new IOException("Unexpected stewardship root.");
            if (root != null) {
                if (root.getKeys(false).size() > MAXIMUM_WORLDS) throw new IOException("World record limit exceeded.");
                for (String key : root.getKeys(false)) {
                    UUID worldId = UUID.fromString(key);
                    if (!worldId.toString().equals(key)) throw new IOException("Non-canonical world UUID.");
                    ConfigurationSection section = root.getConfigurationSection(key);
                    if (section == null) throw new IOException("Invalid world record.");
                    long firstAt = section.getLong("first-at", -1L);
                    long total = section.getLong("total-defeats", -1L);
                    long lastAt = section.getLong("last-at", -1L);
                    UUID firstEntity = UUID.fromString(section.getString("first-entity", ""));
                    if (firstAt < 0L || total < 1L || lastAt < firstAt) throw new IOException("Invalid world timestamps/count.");
                    MutableWorld world = new MutableWorld();
                    world.firstDefeatAt = firstAt;
                    world.firstEntityId = firstEntity;
                    world.totalDefeats = total;
                    world.lastDefeatAt = lastAt;
                    ConfigurationSection contributors = section.getConfigurationSection("first-contributors");
                    if (contributors != null) {
                        if (contributors.getKeys(false).size() > MAXIMUM_CONTRIBUTORS) throw new IOException("Contributor limit exceeded.");
                        for (String player : contributors.getKeys(false)) {
                            UUID playerId = UUID.fromString(player);
                            double value = contributors.getDouble(player, Double.NaN);
                            if (!Double.isFinite(value) || value <= 0.0D) throw new IOException("Invalid contribution.");
                            world.firstContributors.put(playerId, value);
                        }
                    }
                    worlds.put(worldId, world);
                }
            }
            ConfigurationSection processed = yaml.getConfigurationSection("processed-entities");
            if (processed != null) {
                if (processed.getKeys(false).size() > MAXIMUM_PROCESSED_ENTITIES) throw new IOException("Processed entity limit exceeded.");
                for (String entity : processed.getKeys(false)) {
                    UUID entityId = UUID.fromString(entity);
                    UUID worldId = UUID.fromString(processed.getString(entity, ""));
                    if (!worlds.containsKey(worldId) || processedEntities.put(entityId, worldId) != null) {
                        throw new IOException("Invalid processed entity reference.");
                    }
                }
            }
            if (processedEntities.size() != worlds.values().stream().mapToLong(w -> w.totalDefeats).sum()) {
                throw new IOException("Processed entity history does not match recorded defeat totals.");
            }
            for (Map.Entry<UUID, MutableWorld> entry : worlds.entrySet()) {
                if (!entry.getKey().equals(processedEntities.get(entry.getValue().firstEntityId))) {
                    throw new IOException("First-defeat entity receipt does not match its world.");
                }
            }
        } catch (Exception failure) {
            worlds.clear();
            processedEntities.clear();
            failClosed("Could not load " + displayLabel() + " stewardship ledger: " + safeMessage(failure));
        }
    }

    private boolean persist() {
        if (!available || !safePath(file)) {
            failClosed(displayLabel() + " stewardship path became unsafe.");
            return false;
        }
        Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
        boolean temporaryOwned = false;
        try {
            if (!safePath(temporary)) throw new IOException(displayLabel() + " stewardship temporary path is unsafe.");
            Files.createDirectories(file.getParent());
            if (!safePath(file) || !safePath(temporary)) {
                throw new IOException(displayLabel() + " stewardship path changed during save.");
            }

            YamlConfiguration yaml = new YamlConfiguration();
            for (Map.Entry<UUID, MutableWorld> entry : worlds.entrySet()) {
                String key = entry.getKey().toString();
                MutableWorld world = entry.getValue();
                yaml.set("worlds." + key + ".first-at", world.firstDefeatAt);
                yaml.set("worlds." + key + ".first-entity", world.firstEntityId.toString());
                yaml.set("worlds." + key + ".total-defeats", world.totalDefeats);
                yaml.set("worlds." + key + ".last-at", world.lastDefeatAt);
                world.firstContributors.forEach((player, value) ->
                        yaml.set("worlds." + key + ".first-contributors." + player, value));
            }
            processedEntities.forEach((entity, world) ->
                    yaml.set("processed-entities." + entity, world.toString()));

            byte[] bytes = yaml.saveToString().getBytes(StandardCharsets.UTF_8);
            if (bytes.length > MAXIMUM_FILE_BYTES) throw new IOException("Stewardship file exceeds 2 MiB.");
            temporaryOwned = true;
            try (FileChannel channel = FileChannel.open(temporary,
                    java.nio.file.StandardOpenOption.CREATE,
                    java.nio.file.StandardOpenOption.TRUNCATE_EXISTING,
                    java.nio.file.StandardOpenOption.WRITE,
                    LinkOption.NOFOLLOW_LINKS)) {
                ByteBuffer buffer = ByteBuffer.wrap(bytes);
                while (buffer.hasRemaining()) channel.write(buffer);
                channel.force(true);
            }
            if (Files.size(temporary) != bytes.length || !safePath(temporary) || !safePath(file)) {
                throw new IOException(displayLabel() + " stewardship temporary snapshot failed validation.");
            }
            // Never fall back to a non-atomic replacement: the previous committed file must survive.
            Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            temporaryOwned = false;
            return true;
        } catch (IOException failure) {
            available = false;
            logger.severe("[" + label + "] Stewardship ledger save failed; tracking is disabled and the previous file is preserved: "
                    + safeMessage(failure));
            return false;
        } finally {
            if (temporaryOwned && safePath(temporary)) {
                try { Files.deleteIfExists(temporary); } catch (IOException ignored) { }
            }
        }
    }

    private Map<UUID, MutableWorld> copyWorlds() {
        Map<UUID, MutableWorld> copy = new LinkedHashMap<>();
        worlds.forEach((id, value) -> copy.put(id, value.copy()));
        return copy;
    }

    private void failClosed(String message) {
        available = false;
        logger.severe("[" + label + "] " + message + " Stewardship tracking is disabled; vanilla boss behaviour is unchanged.");
    }

    private static boolean safePath(Path path) {
        if (path == null) return false;
        Path current = path.toAbsolutePath().normalize();
        boolean first = true;
        while (current != null) {
            if (Files.isSymbolicLink(current)) return false;
            if (Files.exists(current, LinkOption.NOFOLLOW_LINKS)) {
                if (first && !Files.isRegularFile(current, LinkOption.NOFOLLOW_LINKS)) return false;
                if (!first && !Files.isDirectory(current, LinkOption.NOFOLLOW_LINKS)) return false;
            }
            first = false;
            current = current.getParent();
        }
        return true;
    }

    private static String normalizeLabel(String value) {
        if (value == null) throw new IllegalArgumentException("Boss ID is required.");
        String normalized = value.trim().toLowerCase(java.util.Locale.ROOT);
        if (!normalized.matches("[a-z0-9][a-z0-9_-]{0,31}")) {
            throw new IllegalArgumentException("Invalid boss ID.");
        }
        return normalized;
    }

    private static String safeMessage(Throwable failure) {
        String message = failure.getMessage();
        if (message == null || message.isBlank()) message = failure.getClass().getSimpleName();
        return message.length() > 200 ? message.substring(0, 200) : message;
    }

    private String displayLabel() {
        return label.substring(0, 1).toUpperCase(java.util.Locale.ROOT) + label.substring(1);
    }

    private void requirePrimaryThread() {
        if (!org.bukkit.Bukkit.isPrimaryThread()) {
            throw new IllegalStateException(displayLabel() + " stewardship is server-thread only.");
        }
    }

    private static final class MutableWorld {
        long firstDefeatAt;
        UUID firstEntityId;
        long totalDefeats;
        long lastDefeatAt;
        final Map<UUID, Double> firstContributors = new LinkedHashMap<>();
        MutableWorld copy() {
            MutableWorld copy = new MutableWorld();
            copy.firstDefeatAt = firstDefeatAt;
            copy.firstEntityId = firstEntityId;
            copy.totalDefeats = totalDefeats;
            copy.lastDefeatAt = lastDefeatAt;
            copy.firstContributors.putAll(firstContributors);
            return copy;
        }
        WorldSnapshot snapshot(UUID worldId) {
            return new WorldSnapshot(worldId, firstDefeatAt, firstEntityId, totalDefeats,
                    lastDefeatAt, firstContributors);
        }
    }
}
