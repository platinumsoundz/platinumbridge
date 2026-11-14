package com.platinum.core.quest;

import com.platinum.Platinum;
import com.platinum.core.profile.PlayerProfile;
import com.platinum.core.profile.PlayerProfileModule;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Configured, marker-based parkour courses. The service never creates or edits
 * terrain, never loads chunks, and only advances a player through the exact
 * configured marker sequence in one loaded world.
 */
public final class ParkourCourseService implements Listener, AutoCloseable {
    private static final int MAXIMUM_COURSES = 16;
    private static final int MAXIMUM_CHECKPOINTS = 20;
    private static final long MAXIMUM_RUN_NANOS = 30L * 60L * 1_000_000_000L;
    private static final double MAXIMUM_MOVE_DISTANCE_SQUARED = 64.0D;

    public record Point(int x, int y, int z) { }
    public record Course(String id, String worldName, Point start,
                         List<Point> checkpoints, Point finish) {
        public Course { checkpoints = List.copyOf(checkpoints); }
    }
    private record Attempt(String courseId, long startedAtNanos, int nextCheckpoint) {
        Attempt advance() { return new Attempt(courseId, startedAtNanos, nextCheckpoint + 1); }
    }

    private final Platinum plugin;
    private final PlayerProfileModule profiles;
    private final QuestService quests;
    private final Map<String, Course> courses = new LinkedHashMap<>();
    private final Map<UUID, Attempt> active = new LinkedHashMap<>();
    private boolean closed;

    public ParkourCourseService(Platinum plugin, PlayerProfileModule profiles, QuestService quests) {
        this.plugin = plugin;
        this.profiles = profiles;
        this.quests = quests;
        loadConfiguredCourses();
    }

    public List<Course> courses() { return List.copyOf(courses.values()); }

    private void loadConfiguredCourses() {
        List<Map<?, ?>> configured = plugin.getConfig().getMapList("core.dungeons.parkour.courses");
        if (configured.size() > MAXIMUM_COURSES) {
            plugin.getLogger().warning("[Parkour] Course list exceeds " + MAXIMUM_COURSES + "; extra entries are ignored.");
        }
        for (int index = 0; index < Math.min(configured.size(), MAXIMUM_COURSES); index++) {
            Map<?, ?> row = configured.get(index);
            Course course = parseCourse(row);
            if (course == null || courses.containsKey(course.id()) || overlapsExistingMarkers(course)) {
                plugin.getLogger().warning("[Parkour] Ignoring invalid, duplicate or marker-overlapping course at index " + index + ".");
                continue;
            }
            courses.put(course.id(), course);
        }
        plugin.getLogger().info("[Parkour] Loaded " + courses.size() + " validated course(s).");
    }

    private boolean overlapsExistingMarkers(Course candidate) {
        for (Course existing : courses.values()) {
            if (!existing.worldName().equals(candidate.worldName())) continue;
            java.util.Set<Point> occupied = new java.util.LinkedHashSet<>();
            occupied.add(existing.start());
            occupied.add(existing.finish());
            occupied.addAll(existing.checkpoints());
            if (occupied.contains(candidate.start()) || occupied.contains(candidate.finish())
                    || candidate.checkpoints().stream().anyMatch(occupied::contains)) return true;
        }
        return false;
    }

    private static Course parseCourse(Map<?, ?> row) {
        if (row == null) return null;
        Object rawId = row.get("id");
        Object rawWorld = row.get("world");
        if (!(rawId instanceof String id) || !id.matches("[a-z0-9][a-z0-9_-]{0,31}")
                || !(rawWorld instanceof String world) || !world.matches("[A-Za-z0-9._-]{1,64}")) return null;
        Point start = parsePoint(row.get("start"));
        Point finish = parsePoint(row.get("finish"));
        Object rawCheckpoints = row.get("checkpoints");
        if (start == null || finish == null || !(rawCheckpoints instanceof List<?> list)
                || list.size() > MAXIMUM_CHECKPOINTS) return null;
        List<Point> checkpoints = new ArrayList<>();
        for (Object value : list) {
            Point point = parsePoint(value);
            if (point == null) return null;
            checkpoints.add(point);
        }
        if (start.equals(finish) || checkpoints.contains(start) || checkpoints.contains(finish)
                || new java.util.LinkedHashSet<>(checkpoints).size() != checkpoints.size()) return null;
        return new Course(id, world, start, checkpoints, finish);
    }

    private static Point parsePoint(Object value) {
        if (!(value instanceof Map<?, ?> map)) return null;
        Integer x = coordinate(map.get("x"));
        Integer y = coordinate(map.get("y"));
        Integer z = coordinate(map.get("z"));
        return x == null || y == null || z == null ? null : new Point(x, y, z);
    }

    private static Integer coordinate(Object value) {
        if (!(value instanceof Number number)) return null;
        double raw = number.doubleValue();
        if (!Double.isFinite(raw) || raw != Math.rint(raw) || raw < -30_000_000D || raw > 30_000_000D) return null;
        return (int) raw;
    }

    @EventHandler(ignoreCancelled = true)
    public synchronized void onMove(PlayerMoveEvent event) {
        if (closed || event instanceof PlayerTeleportEvent || event.getTo() == null) return;
        Player player = event.getPlayer();
        Location from = event.getFrom();
        Location to = event.getTo();
        if (from.getBlockX() == to.getBlockX() && from.getBlockY() == to.getBlockY()
                && from.getBlockZ() == to.getBlockZ()) return;
        if (player.isFlying() || (player.getGameMode() != GameMode.SURVIVAL
                && player.getGameMode() != GameMode.ADVENTURE)
                || from.getWorld() == null || !from.getWorld().equals(to.getWorld())
                || from.distanceSquared(to) > MAXIMUM_MOVE_DISTANCE_SQUARED) {
            active.remove(player.getUniqueId());
            return;
        }

        Point marker = markerUnder(to);
        for (Course course : courses.values()) {
            if (!course.worldName().equals(to.getWorld().getName())) continue;
            if (course.start().equals(marker)) {
                active.put(player.getUniqueId(), new Attempt(course.id(), System.nanoTime(), 0));
                player.sendMessage("§6Parkour started: §f" + course.id() + "§6. Follow every checkpoint in order.");
                return;
            }
        }

        Attempt attempt = active.get(player.getUniqueId());
        if (attempt == null) return;
        Course course = courses.get(attempt.courseId());
        if (course == null || !course.worldName().equals(to.getWorld().getName())) {
            active.remove(player.getUniqueId());
            return;
        }
        long elapsed = System.nanoTime() - attempt.startedAtNanos();
        if (elapsed < 0L || elapsed > MAXIMUM_RUN_NANOS) {
            active.remove(player.getUniqueId());
            player.sendMessage("§eParkour attempt expired. Start again when ready.");
            return;
        }
        if (attempt.nextCheckpoint() < course.checkpoints().size()
                && course.checkpoints().get(attempt.nextCheckpoint()).equals(marker)) {
            active.put(player.getUniqueId(), attempt.advance());
            player.sendMessage("§aParkour checkpoint " + (attempt.nextCheckpoint() + 1)
                    + "/" + course.checkpoints().size() + " reached.");
            return;
        }
        if (course.finish().equals(marker)) {
            if (attempt.nextCheckpoint() != course.checkpoints().size()) {
                player.sendMessage("§eReach the remaining checkpoints before the finish.");
                return;
            }
            complete(player, course, elapsed);
        }
    }

    @EventHandler
    public synchronized void onTeleport(PlayerTeleportEvent event) {
        active.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public synchronized void onDeath(PlayerDeathEvent event) {
        active.remove(event.getEntity().getUniqueId());
    }

    @EventHandler
    public synchronized void onQuit(PlayerQuitEvent event) {
        active.remove(event.getPlayer().getUniqueId());
    }

    private void complete(Player player, Course course, long elapsedNanos) {
        active.remove(player.getUniqueId());
        long elapsedMillis = Math.max(1L, elapsedNanos / 1_000_000L);
        try {
            PlayerProfile profile = profiles.profiles().getOrLoad(player.getUniqueId());
            String prefix = "parkour." + course.id() + ".";
            long oldAttempts = profile.longStatistic(prefix + "attempts");
            long oldCompletions = profile.longStatistic(prefix + "completions");
            long oldBest = profile.longStatistic(prefix + "best-ms");
            long nextAttempts = Math.min(1_000_000L, Math.max(0L, oldAttempts) + 1L);
            long nextCompletions = Math.min(1_000_000L, Math.max(0L, oldCompletions) + 1L);
            boolean newBest = oldBest <= 0L || elapsedMillis < oldBest;
            long nextBest = newBest ? elapsedMillis : oldBest;
            profile.setLongStatistic(prefix + "attempts", nextAttempts);
            profile.setLongStatistic(prefix + "completions", nextCompletions);
            profile.setLongStatistic(prefix + "best-ms", nextBest);
            try {
                profiles.profiles().save(player.getUniqueId());
            } catch (IOException failure) {
                profile.setLongStatistic(prefix + "attempts", oldAttempts);
                profile.setLongStatistic(prefix + "completions", oldCompletions);
                profile.setLongStatistic(prefix + "best-ms", oldBest);
                throw failure;
            }
            quests.recordActivity(player, "complete_parkour");
            player.sendMessage("§aParkour complete! §f" + formatTime(elapsedMillis)
                    + (newBest ? " §6(New personal best!)" : "")
                    + " §7Best: " + formatTime(nextBest));
        } catch (IOException | RuntimeException failure) {
            plugin.getLogger().warning("[Parkour] Completion could not be saved for "
                    + player.getUniqueId() + ": " + failure.getMessage());
            player.sendMessage("§cYour parkour result could not be saved. Please try again later.");
        }
    }

    private static Point markerUnder(Location location) {
        return new Point(location.getBlockX(), location.getBlockY() - 1, location.getBlockZ());
    }

    private static String formatTime(long millis) {
        long minutes = millis / 60_000L;
        long seconds = (millis % 60_000L) / 1_000L;
        long centiseconds = (millis % 1_000L) / 10L;
        return String.format(java.util.Locale.ROOT, "%02d:%02d.%02d", minutes, seconds, centiseconds);
    }

    @Override
    public synchronized void close() {
        closed = true;
        active.clear();
    }
}
