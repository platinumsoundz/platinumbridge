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
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.logging.Logger;

/** Bounded, backup-protected persistence for NPC daily routines and patrol routes. */
public final class PopulationBehaviourRepository {
    private static final int SCHEMA_VERSION = 1;
    static final long MAX_FILE_BYTES = 8L * 1024L * 1024L;
    static final int MAX_SCHEDULES = 5_000;
    static final int MAX_PATROL_GROUPS = 1_000;

    public record Snapshot(Map<UUID, PopulationSchedule> schedules,
                           Map<UUID, PopulationPatrolGroup> patrolGroups) {
        public Snapshot {
            schedules = Map.copyOf(schedules);
            patrolGroups = Map.copyOf(patrolGroups);
        }
    }

    private final Path directory;
    private final Logger logger;
    private boolean recoveredFromBackup;
    private boolean damagedPrimary;

    public PopulationBehaviourRepository(JavaPlugin plugin) {
        this(Objects.requireNonNull(plugin, "plugin").getDataFolder().toPath(), plugin.getLogger());
    }

    PopulationBehaviourRepository(Path dataFolder, Logger logger) {
        directory = Objects.requireNonNull(dataFolder, "dataFolder").resolve("population");
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    public Snapshot load() throws IOException {
        ensureDirectory();
        Path primary = primary();
        Path backup = backup();
        requireSafe(primary);
        requireSafe(backup);
        boolean hasPrimary = exists(primary);
        boolean hasBackup = exists(backup);
        if (!hasPrimary && !hasBackup) {
            recoveredFromBackup = false;
            damagedPrimary = false;
            return new Snapshot(Map.of(), Map.of());
        }

        IOException primaryFailure = null;
        if (hasPrimary) {
            try {
                Snapshot loaded = read(primary);
                recoveredFromBackup = false;
                damagedPrimary = false;
                return loaded;
            } catch (IOException failure) {
                primaryFailure = failure;
                logger.warning("Population behaviour data is invalid; checking backup: " + failure.getMessage());
            }
        }
        if (hasBackup) {
            try {
                Snapshot restored = read(backup);
                recoveredFromBackup = true;
                damagedPrimary = hasPrimary;
                logger.warning("Loaded the last known-good population behaviour backup.");
                return restored;
            } catch (IOException backupFailure) {
                if (primaryFailure != null) backupFailure.addSuppressed(primaryFailure);
                throw new IOException("Both population behaviour files are invalid; no routine or patrol data was discarded.",
                        backupFailure);
            }
        }
        throw new IOException("Population behaviour primary is invalid and no backup exists.", primaryFailure);
    }

    public void save(Snapshot snapshot) throws IOException {
        Objects.requireNonNull(snapshot, "snapshot");
        if (snapshot.schedules().size() > MAX_SCHEDULES
                || snapshot.patrolGroups().size() > MAX_PATROL_GROUPS) {
            throw new IOException("Population behaviour record limit exceeded.");
        }
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("schema-version", SCHEMA_VERSION);
        yaml.set("schedule-count", snapshot.schedules().size());
        for (Map.Entry<UUID, PopulationSchedule> entry : snapshot.schedules().entrySet()) {
            String base = "schedules." + entry.getKey();
            PopulationSchedule schedule = Objects.requireNonNull(entry.getValue(), "schedule");
            yaml.set(base + ".default-action", schedule.defaultAction().name());
            yaml.set(base + ".window-count", schedule.windows().size());
            for (int i = 0; i < schedule.windows().size(); i++) {
                PopulationSchedule.Window window = schedule.windows().get(i);
                String path = base + ".windows." + i;
                yaml.set(path + ".start", window.startInclusive());
                yaml.set(path + ".end", window.endExclusive());
                yaml.set(path + ".action", window.action().name());
                yaml.set(path + ".route-index", window.routeIndex());
            }
        }
        yaml.set("patrol-count", snapshot.patrolGroups().size());
        for (Map.Entry<UUID, PopulationPatrolGroup> entry : snapshot.patrolGroups().entrySet()) {
            String base = "patrols." + entry.getKey();
            PopulationPatrolGroup group = Objects.requireNonNull(entry.getValue(), "patrolGroup");
            if (!entry.getKey().equals(group.groupId())) {
                throw new IOException("Patrol map key does not match the group's stable UUID.");
            }
            yaml.set(base + ".faction-id", group.factionId());
            yaml.set(base + ".leader", group.leaderNpcId().toString());
            yaml.set(base + ".member-count", group.memberNpcIds().size());
            for (int i = 0; i < group.memberNpcIds().size(); i++) {
                yaml.set(base + ".members." + i, group.memberNpcIds().get(i).toString());
            }
            yaml.set(base + ".waypoint-count", group.route().size());
            for (int i = 0; i < group.route().size(); i++) {
                PopulationPatrolGroup.Waypoint point = group.route().get(i);
                String path = base + ".route." + i;
                yaml.set(path + ".world", point.worldKey());
                yaml.set(path + ".x", point.x());
                yaml.set(path + ".y", point.y());
                yaml.set(path + ".z", point.z());
            }
        }

        byte[] bytes = yaml.saveToString().getBytes(StandardCharsets.UTF_8);
        if (bytes.length > MAX_FILE_BYTES) throw new IOException("Population behaviour file exceeds 8 MiB.");
        ensureDirectory();
        Path target = primary();
        Path temp = temporary();
        Path backup = backup();
        Path backupTemp = backupTemporary();
        requireSafe(target);
        requireSafe(temp);
        requireSafe(backup);
        requireSafe(backupTemp);
        if (!exists(target) && exists(backup) && !recoveredFromBackup) {
            throw new IOException("Population behaviour primary is missing while a backup exists; load recovery before saving.");
        }
        try {
            try (FileChannel channel = FileChannel.open(temp, StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS)) {
                java.nio.ByteBuffer buffer = java.nio.ByteBuffer.wrap(bytes);
                while (buffer.hasRemaining()) channel.write(buffer);
                channel.force(true);
            }
            if (!read(temp).equals(snapshot)) {
                throw new IOException("Temporary population behaviour snapshot failed semantic validation.");
            }
            if (exists(backup) && !safeFile(backup)) {
                throw new IOException("Population behaviour backup path is unsafe.");
            }
            if (recoveredFromBackup) {
                if (!safeFile(backup) || !isValid(backup)) {
                    throw new IOException("Population behaviour recovery backup became invalid before save.");
                }
                if (damagedPrimary && exists(target)) archiveDamagedPrimary(target);
            } else if (safeFile(target)) {
                if (isValid(target)) {
                    Files.copy(target, backupTemp, StandardCopyOption.REPLACE_EXISTING);
                    forceFile(backupTemp);
                    if (!read(backupTemp).equals(read(target))) {
                        throw new IOException("Population behaviour backup candidate failed validation.");
                    }
                    Files.move(backupTemp, backup, StandardCopyOption.REPLACE_EXISTING,
                            StandardCopyOption.ATOMIC_MOVE);
                } else if (isValid(backup)) {
                    archiveDamagedPrimary(target);
                } else {
                    throw new IOException("Refusing to replace invalid behaviour data without a valid backup.");
                }
            } else if (exists(target)) {
                if (!safeFile(backup) || !isValid(backup)) throw new IOException("Population behaviour primary is unsafe without a valid backup.");
                archiveDamagedPrimary(target);
            }
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            recoveredFromBackup = false;
            damagedPrimary = false;
        } catch (java.nio.file.AtomicMoveNotSupportedException unsupported) {
            throw new IOException("Atomic population behaviour persistence is unavailable.", unsupported);
        } finally {
            Files.deleteIfExists(temp);
            Files.deleteIfExists(backupTemp);
        }
    }

    private void archiveDamagedPrimary(Path target) throws IOException {
        if (!Files.isSymbolicLink(target) && !safeFile(target)) {
            throw new IOException("Damaged population behaviour primary cannot be safely archived.");
        }
        Path archive = target.resolveSibling(target.getFileName()
                + ".corrupt-" + java.util.UUID.randomUUID());
        requireSafe(archive);
        try {
            Files.move(target, archive, StandardCopyOption.ATOMIC_MOVE);
        } catch (java.nio.file.AtomicMoveNotSupportedException unsupported) {
            throw new IOException("Atomic preservation of damaged population behaviour data is unavailable.", unsupported);
        }
    }

    private static void forceFile(Path path) throws IOException {
        try (FileChannel channel = FileChannel.open(path, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS)) {
            channel.force(true);
        }
    }

    private Snapshot read(Path source) throws IOException {
        if (!safeFile(source) || Files.size(source) > MAX_FILE_BYTES) {
            throw new IOException("Population behaviour file is unsafe or exceeds its size limit.");
        }
        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.load(source.toFile());
        } catch (IOException | InvalidConfigurationException failure) {
            throw new IOException("Could not parse population behaviour data.", failure);
        }
        if (yaml.getInt("schema-version", -1) != SCHEMA_VERSION) {
            throw new IOException("Unsupported population behaviour schema.");
        }

        Map<UUID, PopulationSchedule> schedules = new LinkedHashMap<>();
        ConfigurationSection scheduleSection = yaml.getConfigurationSection("schedules");
        if (scheduleSection != null) {
            if (scheduleSection.getKeys(false).size() > MAX_SCHEDULES) throw new IOException("Schedule limit exceeded.");
            for (String rawId : scheduleSection.getKeys(false)) {
                try {
                    UUID npcId = UUID.fromString(rawId);
                    ConfigurationSection entry = scheduleSection.getConfigurationSection(rawId);
                    if (entry == null) throw new IllegalArgumentException("Schedule entry is not a section.");
                    PopulationSchedule.Action defaultAction = PopulationSchedule.Action.valueOf(
                            required(entry.getString("default-action"), "default-action"));
                    int count = boundedCount(entry.getInt("window-count", -1), 24, "window-count");
                    ConfigurationSection windows = entry.getConfigurationSection("windows");
                    if ((windows == null ? 0 : windows.getKeys(false).size()) != count) {
                        throw new IllegalArgumentException("Schedule window count does not match its entries.");
                    }
                    List<PopulationSchedule.Window> values = new ArrayList<>();
                    for (int i = 0; i < count; i++) {
                        ConfigurationSection window = windows == null ? null : windows.getConfigurationSection(Integer.toString(i));
                        if (window == null) throw new IllegalArgumentException("Missing schedule window " + i);
                        values.add(new PopulationSchedule.Window(window.getInt("start", -1),
                                window.getInt("end", -1),
                                PopulationSchedule.Action.valueOf(required(window.getString("action"), "window.action")),
                                window.getInt("route-index", -2)));
                    }
                    PopulationSchedule schedule = new PopulationSchedule(defaultAction, values);
                    if (schedules.putIfAbsent(npcId, schedule) != null) throw new IllegalArgumentException("Duplicate NPC schedule.");
                } catch (RuntimeException invalid) {
                    throw new IOException("Invalid schedule entry '" + rawId + "'; refusing partial load.", invalid);
                }
            }
        }

        Map<UUID, PopulationPatrolGroup> patrols = new LinkedHashMap<>();
        ConfigurationSection patrolSection = yaml.getConfigurationSection("patrols");
        if (patrolSection != null) {
            if (patrolSection.getKeys(false).size() > MAX_PATROL_GROUPS) throw new IOException("Patrol group limit exceeded.");
            for (String rawId : patrolSection.getKeys(false)) {
                try {
                    UUID groupId = UUID.fromString(rawId);
                    ConfigurationSection entry = patrolSection.getConfigurationSection(rawId);
                    if (entry == null) throw new IllegalArgumentException("Patrol entry is not a section.");
                    String faction = required(entry.getString("faction-id"), "faction-id");
                    UUID leader = UUID.fromString(required(entry.getString("leader"), "leader"));
                    int memberCount = boundedCount(entry.getInt("member-count", -1),
                            PopulationPatrolGroup.MAX_MEMBERS, "member-count");
                    if (memberCount < 2) throw new IllegalArgumentException("Patrol requires at least two members.");
                    ConfigurationSection members = entry.getConfigurationSection("members");
                    if ((members == null ? 0 : members.getKeys(false).size()) != memberCount) {
                        throw new IllegalArgumentException("Patrol member count does not match its entries.");
                    }
                    List<UUID> memberIds = new ArrayList<>();
                    for (int i = 0; i < memberCount; i++) {
                        memberIds.add(UUID.fromString(required(members == null ? null
                                : members.getString(Integer.toString(i)), "member-" + i)));
                    }
                    int waypointCount = boundedCount(entry.getInt("waypoint-count", -1),
                            PopulationPatrolGroup.MAX_WAYPOINTS, "waypoint-count");
                    if (waypointCount < 2) throw new IllegalArgumentException("Patrol requires at least two waypoints.");
                    ConfigurationSection route = entry.getConfigurationSection("route");
                    if ((route == null ? 0 : route.getKeys(false).size()) != waypointCount) {
                        throw new IllegalArgumentException("Patrol waypoint count does not match its entries.");
                    }
                    List<PopulationPatrolGroup.Waypoint> waypoints = new ArrayList<>();
                    for (int i = 0; i < waypointCount; i++) {
                        ConfigurationSection point = route == null ? null : route.getConfigurationSection(Integer.toString(i));
                        if (point == null || !point.contains("x") || !point.contains("y") || !point.contains("z")) {
                            throw new IllegalArgumentException("Missing route waypoint coordinates " + i);
                        }
                        waypoints.add(new PopulationPatrolGroup.Waypoint(
                                required(point.getString("world"), "route.world"),
                                point.getInt("x"), point.getInt("y"), point.getInt("z")));
                    }
                    PopulationPatrolGroup group = new PopulationPatrolGroup(groupId, faction, leader, memberIds, waypoints);
                    if (patrols.putIfAbsent(groupId, group) != null) throw new IllegalArgumentException("Duplicate patrol group.");
                } catch (RuntimeException invalid) {
                    throw new IOException("Invalid patrol entry '" + rawId + "'; refusing partial load.", invalid);
                }
            }
        }

        if (yaml.getInt("schedule-count", schedules.size()) != schedules.size()
                || yaml.getInt("patrol-count", patrols.size()) != patrols.size()) {
            throw new IOException("Population behaviour record counts do not match their entries.");
        }
        return new Snapshot(schedules, patrols);
    }

    private boolean isValid(Path path) {
        try { read(path); return true; }
        catch (IOException | RuntimeException invalid) { return false; }
    }

    private void ensureDirectory() throws IOException {
        if (!safeDirectory(directory)) throw new IOException("Population behaviour directory is unsafe.");
        Files.createDirectories(directory);
        if (!safeDirectory(directory)) throw new IOException("Population behaviour directory became unsafe.");
    }

    private Path primary() { return directory.resolve("behaviours.yml"); }
    private Path backup() { return directory.resolve("behaviours.yml.bak"); }
    private Path temporary() { return directory.resolve("behaviours.yml.tmp"); }
    private Path backupTemporary() { return directory.resolve("behaviours.yml.bak.tmp"); }

    private static int boundedCount(int value, int maximum, String field) {
        if (value < 0 || value > maximum) throw new IllegalArgumentException("Invalid " + field + ".");
        return value;
    }
    private static String required(String value, String field) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException("Missing " + field + ".");
        return value;
    }
    private static boolean exists(Path path) { return Files.exists(path, LinkOption.NOFOLLOW_LINKS); }
    private static void requireSafe(Path path) throws IOException {
        if (!safePath(path)) throw new IOException("NPC behaviour storage path is unsafe.");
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
