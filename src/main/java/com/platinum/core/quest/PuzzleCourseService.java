package com.platinum.core.quest;

import com.platinum.Platinum;
import com.platinum.core.profile.PlayerProfile;
import com.platinum.core.profile.PlayerProfileModule;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.entity.Player;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Configured, ordered block-interaction puzzle courses. The service validates
 * exact coordinates and sequence order but never edits blocks or executes scripts.
 */
public final class PuzzleCourseService implements Listener, AutoCloseable {
    private static final int MAXIMUM_COURSES = 16;
    private static final int MAXIMUM_STEPS = 12;
    private static final long MAXIMUM_ATTEMPT_NANOS = 3L * 60L * 1_000_000_000L;

    public record Point(int x, int y, int z) { }
    public record Course(String id, String worldName, List<Point> sequence) {
        public Course { sequence = List.copyOf(sequence); }
    }
    private record Attempt(String courseId, long startedAtNanos, int nextStep) { }

    private final Platinum plugin;
    private final PlayerProfileModule profiles;
    private final QuestService quests;
    private final Map<String, Course> courses = new LinkedHashMap<>();
    private final Map<UUID, Attempt> active = new LinkedHashMap<>();
    private boolean closed;

    public PuzzleCourseService(Platinum plugin, PlayerProfileModule profiles, QuestService quests) {
        this.plugin = plugin;
        this.profiles = profiles;
        this.quests = quests;
        loadConfiguredCourses();
    }

    public List<Course> courses() { return List.copyOf(courses.values()); }

    private void loadConfiguredCourses() {
        List<Map<?, ?>> configured = plugin.getConfig().getMapList("core.dungeons.puzzles.courses");
        if (configured.size() > MAXIMUM_COURSES) {
            plugin.getLogger().warning("[Puzzles] Course list exceeds " + MAXIMUM_COURSES + "; extra entries are ignored.");
        }
        for (int index = 0; index < Math.min(configured.size(), MAXIMUM_COURSES); index++) {
            Course course = parse(configured.get(index));
            if (course == null || courses.containsKey(course.id()) || overlapsExisting(course)) {
                plugin.getLogger().warning("[Puzzles] Ignoring invalid, duplicate or marker-overlapping course at index " + index + ".");
                continue;
            }
            courses.put(course.id(), course);
        }
        plugin.getLogger().info("[Puzzles] Loaded " + courses.size() + " validated sequence course(s).");
    }

    private boolean overlapsExisting(Course candidate) {
        for (Course existing : courses.values()) {
            if (!existing.worldName().equals(candidate.worldName())) continue;
            if (candidate.sequence().stream().anyMatch(existing.sequence()::contains)) return true;
        }
        return false;
    }

    private static Course parse(Map<?, ?> row) {
        if (row == null || !(row.get("id") instanceof String id)
                || !id.matches("[a-z0-9][a-z0-9_-]{0,31}")
                || !(row.get("world") instanceof String world)
                || !world.matches("[A-Za-z0-9._-]{1,64}")
                || !(row.get("sequence") instanceof List<?> raw)
                || raw.size() < 3 || raw.size() > MAXIMUM_STEPS) return null;
        List<Point> points = new ArrayList<>();
        for (Object value : raw) {
            if (!(value instanceof Map<?, ?> map)) return null;
            Integer x = coordinate(map.get("x"));
            Integer y = coordinate(map.get("y"));
            Integer z = coordinate(map.get("z"));
            if (x == null || y == null || z == null) return null;
            points.add(new Point(x, y, z));
        }
        if (new LinkedHashSet<>(points).size() != points.size()) return null;
        return new Course(id, world, points);
    }

    private static Integer coordinate(Object value) {
        if (!(value instanceof Number number)) return null;
        double raw = number.doubleValue();
        if (!Double.isFinite(raw) || raw != Math.rint(raw)
                || raw < -30_000_000D || raw > 30_000_000D) return null;
        return (int) raw;
    }

    @EventHandler(ignoreCancelled = true)
    public synchronized void onPuzzleInteract(PlayerInteractEvent event) {
        if (closed || event.getHand() != EquipmentSlot.HAND
                || event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getClickedBlock() == null) return;
        Player player = event.getPlayer();
        if (player.isFlying() || (player.getGameMode() != GameMode.SURVIVAL
                && player.getGameMode() != GameMode.ADVENTURE)) return;
        Point clicked = new Point(event.getClickedBlock().getX(),
                event.getClickedBlock().getY(), event.getClickedBlock().getZ());
        String worldName = event.getClickedBlock().getWorld().getName();

        for (Course course : courses.values()) {
            if (!course.worldName().equals(worldName) || !course.sequence().contains(clicked)) continue;
            Attempt attempt = active.get(player.getUniqueId());
            if (attempt == null || !attempt.courseId().equals(course.id())) {
                if (clicked.equals(course.sequence().get(0))) {
                    active.put(player.getUniqueId(), new Attempt(course.id(), System.nanoTime(), 1));
                    player.sendMessage("§6Puzzle started: §f" + course.id() + "§6. Activate the markers in order.");
                }
                return;
            }
            long elapsed = System.nanoTime() - attempt.startedAtNanos();
            if (elapsed < 0L || elapsed > MAXIMUM_ATTEMPT_NANOS) {
                active.remove(player.getUniqueId());
                player.sendMessage("§ePuzzle attempt expired. Start again.");
                return;
            }
            Point expected = course.sequence().get(attempt.nextStep());
            if (!expected.equals(clicked)) {
                if (clicked.equals(course.sequence().get(0))) {
                    active.put(player.getUniqueId(), new Attempt(course.id(), System.nanoTime(), 1));
                    player.sendMessage("§eSequence restarted from the first marker.");
                } else {
                    active.remove(player.getUniqueId());
                    player.sendMessage("§cWrong marker. The puzzle attempt has reset.");
                }
                return;
            }
            int completedSteps = attempt.nextStep() + 1;
            if (completedSteps >= course.sequence().size()) {
                complete(player, course);
                return;
            }
            active.put(player.getUniqueId(), new Attempt(course.id(), attempt.startedAtNanos(), completedSteps));
            player.sendMessage("§aPuzzle step " + completedSteps + "/" + course.sequence().size() + " correct.");
            return;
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

    private void complete(Player player, Course course) {
        active.remove(player.getUniqueId());
        try {
            PlayerProfile profile = profiles.profiles().getOrLoad(player.getUniqueId());
            String prefix = "puzzles." + course.id() + ".";
            long oldAttempts = profile.longStatistic(prefix + "attempts");
            long oldCompletions = profile.longStatistic(prefix + "completions");
            profile.setLongStatistic(prefix + "attempts", Math.min(1_000_000L, Math.max(0L, oldAttempts) + 1L));
            profile.setLongStatistic(prefix + "completions", Math.min(1_000_000L, Math.max(0L, oldCompletions) + 1L));
            try {
                profiles.profiles().save(player.getUniqueId());
            } catch (IOException failure) {
                profile.setLongStatistic(prefix + "attempts", oldAttempts);
                profile.setLongStatistic(prefix + "completions", oldCompletions);
                throw failure;
            }
            quests.recordActivity(player, "complete_puzzle");
            player.sendMessage("§aPuzzle solved! §f" + course.id());
        } catch (IOException | RuntimeException failure) {
            plugin.getLogger().warning("[Puzzles] Completion could not be saved for "
                    + player.getUniqueId() + ": " + failure.getMessage());
            player.sendMessage("§cYour puzzle result could not be saved. Please try again later.");
        }
    }

    @Override
    public synchronized void close() {
        closed = true;
        active.clear();
    }
}
