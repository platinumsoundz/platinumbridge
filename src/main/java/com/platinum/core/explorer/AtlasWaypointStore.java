package com.platinum.core.explorer;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

/** Bounded atomic persistence for per-player, per-world Atlas bookmarks. */
public final class AtlasWaypointStore {
    public static final int MAXIMUM_TOTAL = 100_000;
    public static final int MAXIMUM_PER_PLAYER_SCOPE = 25;
    private static final long MAXIMUM_FILE_BYTES = 16L * 1024L * 1024L;
    private final Path file;
    private final Logger logger;
    private final AtlasYamlPersistence persistence;
    private final Map<String, AtlasWaypoint> waypoints = new LinkedHashMap<>();

    public AtlasWaypointStore(Path dataFolder, Logger logger) {
        this.file = dataFolder.resolve("atlas").resolve("waypoints.yml");
        this.logger = logger;
        this.persistence = new AtlasYamlPersistence(file, MAXIMUM_FILE_BYTES, "waypoint data", logger);
    }

    public synchronized void load() throws IOException {
        YamlConfiguration yaml = persistence.load();
        ConfigurationSection section = yaml.getConfigurationSection("waypoints");
        if (section == null) {
            if (yaml.getKeys(false).isEmpty()) return;
            throw new IOException("Waypoint storage has an unexpected structure; original file was preserved.");
        }
        for (String id : section.getKeys(false)) {
            if (waypoints.size() >= MAXIMUM_TOTAL) {
                logger.warning("[Atlas] Waypoint file reached its record limit; remaining entries were ignored.");
                break;
            }
            ConfigurationSection entry = section.getConfigurationSection(id);
            if (entry == null) continue;
            try {
                AtlasWaypoint waypoint = new AtlasWaypoint(entry.getString("world"),
                        entry.getString("profile"), UUID.fromString(entry.getString("player", "")),
                        entry.getString("name"), entry.getDouble("x"), entry.getDouble("y"),
                        entry.getDouble("z"), (float) entry.getDouble("yaw"),
                        (float) entry.getDouble("pitch"),
                        Instant.parse(entry.getString("created-at", "")));
                if (waypoints.putIfAbsent(waypoint.key(), waypoint) != null) {
                    throw new IllegalArgumentException("duplicate waypoint key");
                }
            } catch (RuntimeException invalid) {
                throw new IOException("Atlas waypoint file contains an invalid record '" + id
                        + "'; original file was preserved.", invalid);
            }
        }
    }

    public synchronized boolean add(AtlasWaypoint waypoint) throws IOException {
        if (waypoints.containsKey(waypoint.key())) return false;
        if (waypoints.size() >= MAXIMUM_TOTAL) throw new IOException("Atlas waypoint storage is full.");
        if (list(waypoint.world(), waypoint.profile(), waypoint.playerId()).size()
                >= MAXIMUM_PER_PLAYER_SCOPE) {
            throw new IllegalStateException("You have reached the 25-waypoint limit for this world.");
        }
        Map<String, AtlasWaypoint> candidate = new LinkedHashMap<>(waypoints);
        candidate.put(waypoint.key(), waypoint);
        save(candidate);
        waypoints.put(waypoint.key(), waypoint);
        return true;
    }

    public synchronized boolean remove(String world, String profile, UUID playerId, String name)
            throws IOException {
        String normalized = AtlasWaypoint.normalizeName(name);
        String key = world.toLowerCase(java.util.Locale.ROOT) + "|"
                + profile.toLowerCase(java.util.Locale.ROOT) + "|" + playerId + "|" + normalized;
        if (!waypoints.containsKey(key)) return false;
        Map<String, AtlasWaypoint> candidate = new LinkedHashMap<>(waypoints);
        candidate.remove(key);
        save(candidate);
        waypoints.remove(key);
        return true;
    }

    public synchronized java.util.Optional<AtlasWaypoint> find(
            String world, String profile, UUID playerId, String name) {
        if (playerId == null) return java.util.Optional.empty();
        String normalized = AtlasWaypoint.normalizeName(name);
        String key = world.toLowerCase(java.util.Locale.ROOT) + "|"
                + profile.toLowerCase(java.util.Locale.ROOT) + "|" + playerId + "|" + normalized;
        return java.util.Optional.ofNullable(waypoints.get(key));
    }

    public synchronized List<AtlasWaypoint> list(String world, String profile, UUID playerId) {
        return waypoints.values().stream().filter(item -> item.playerId().equals(playerId)
                && item.world().equalsIgnoreCase(world)
                && item.profile().equalsIgnoreCase(profile)).toList();
    }

    private void save(Map<String, AtlasWaypoint> snapshot) throws IOException {
        YamlConfiguration yaml = new YamlConfiguration();
        int index = 0;
        for (AtlasWaypoint item : snapshot.values()) {
            String root = String.format(java.util.Locale.ROOT, "waypoints.%06d", index++);
            yaml.set(root + ".world", item.world());
            yaml.set(root + ".profile", item.profile());
            yaml.set(root + ".player", item.playerId().toString());
            yaml.set(root + ".name", item.name());
            yaml.set(root + ".x", item.x());
            yaml.set(root + ".y", item.y());
            yaml.set(root + ".z", item.z());
            yaml.set(root + ".yaw", item.yaw());
            yaml.set(root + ".pitch", item.pitch());
            yaml.set(root + ".created-at", item.createdAt().toString());
        }
        persistence.save(yaml);
    }
}
