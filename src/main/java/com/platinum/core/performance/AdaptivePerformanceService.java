package com.platinum.core.performance;

import com.platinum.Platinum;
import com.platinum.core.diagnostics.DiagnosticPhase;
import com.platinum.core.diagnostics.DiagnosticService;
import com.platinum.core.diagnostics.DiagnosticSeverity;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.ItemDespawnEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitTask;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * First-party, observation-first performance controller.
 *
 * It samples server pressure at a deliberately low frequency and exposes a
 * bounded workload recommendation for Platinum-owned background work. It
 * never changes vanilla gameplay rules, third-party plugin settings, chunks,
 * inventories, or player-owned items.
 */
public final class AdaptivePerformanceService implements Listener, AutoCloseable {
    private static final long SAMPLE_INTERVAL_TICKS = 1_200L;
    private static final int ADMIN_BUDGET_NORMAL = 100;
    private static final int ADMIN_BUDGET_ELEVATED = 75;
    private static final int ADMIN_BUDGET_CRITICAL = 50;

    public enum Pressure { NORMAL, ELEVATED, CRITICAL }

    public record ItemDespawnNoticePolicy(boolean players, boolean admins) {
        public boolean enabled() { return players || admins; }
    }

    public record Snapshot(
            Instant sampledAt,
            double tps,
            long usedMemoryBytes,
            long maxMemoryBytes,
            double systemLoadAverage,
            int processors,
            int onlinePlayers,
            int loadedChunks,
            int loadedEntities,
            int droppedItems,
            Pressure pressure,
            int platinumWorkBudgetPercent) {
        public double memoryUsePercent() {
            return maxMemoryBytes <= 0 ? 0.0 : usedMemoryBytes * 100.0 / maxMemoryBytes;
        }
    }

    private final Platinum plugin;
    private final DiagnosticService diagnostics;
    private final Path auditFile;
    private BukkitTask task;
    private final Object taskLock = new Object();
    private final Set<BukkitTask> pendingTasks = new HashSet<>();
    private Snapshot latest;
    private Pressure pressure = Pressure.NORMAL;
    private volatile boolean closed;
    private boolean notifyAdmins;
    private boolean notifyAffectedPlayers;
    private boolean adaptiveBackgroundWork;
    private ItemDespawnNoticePolicy itemDespawnNoticePolicy = new ItemDespawnNoticePolicy(false, false);
    private long observedNaturalItemDespawns;
    private final Map<java.util.UUID, Long> lastItemNoticeByPlayer = new HashMap<>();
    private long lastAdminItemNoticeMillis;

    public AdaptivePerformanceService(Platinum plugin, DiagnosticService diagnostics) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.diagnostics = Objects.requireNonNull(diagnostics, "diagnostics");
        this.auditFile = plugin.getDataFolder().toPath().resolve("performance").resolve("adaptive-audit.log");
    }

    public synchronized void start() {
        if (closed) throw new IllegalStateException("Performance service is closed.");
        if (task != null) return;
        if (!plugin.getConfig().getBoolean("core.performance.enabled", true)) return;
        notifyAdmins = plugin.getConfig().getBoolean("core.performance.notify-admins", true);
        notifyAffectedPlayers = plugin.getConfig().getBoolean("core.performance.notify-affected-players", true);
        adaptiveBackgroundWork = plugin.getConfig().getBoolean("core.performance.adaptive-background-work", true);
        itemDespawnNoticePolicy = new ItemDespawnNoticePolicy(
                plugin.getConfig().getBoolean("core.performance.notify-item-despawn-players", false),
                plugin.getConfig().getBoolean("core.performance.notify-item-despawn-admins", false));
        long intervalSeconds = Math.max(10L, Math.min(3600L,
                plugin.getConfig().getLong("core.performance.sample-interval-seconds", 60L)));
        long intervalTicks = intervalSeconds * 20L;
        Bukkit.getPluginManager().registerEvents(this, plugin);
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::sampleSafely,
                intervalTicks, intervalTicks);
        sampleSafely();
    }

    private void sampleSafely() {
        try {
            Snapshot next = collectSnapshot();
            Pressure previous = pressure;
            pressure = next.pressure();
            latest = next;
            applyPopulationBudget(next.platinumWorkBudgetPercent());
            if (previous != pressure) {
                String reason = pressureReason(next);
                String message = "Adaptive performance mode changed from " + previous + " to "
                        + pressure + ". Platinum background-work budget is now "
                        + next.platinumWorkBudgetPercent() + "%; reason: " + reason
                        + ". No player content or third-party settings were changed.";
                diagnostics.record(pressure == Pressure.CRITICAL ? DiagnosticSeverity.WARNING
                                : DiagnosticSeverity.INFO,
                        "adaptive-performance", DiagnosticPhase.RUNTIME, message, null);
                notifyAdmins(message);
                appendAudit(message);
            }
        } catch (RuntimeException | LinkageError failure) {
            diagnostics.record(DiagnosticSeverity.ERROR, "adaptive-performance",
                    DiagnosticPhase.RUNTIME,
                    "Performance sampling failed; the last known workload budget remains in force.", failure);
        }
    }

    private Snapshot collectSnapshot() {
        double[] tpsValues = plugin.getServer().getTPS();
        double tps = tpsValues.length == 0 || !Double.isFinite(tpsValues[0]) ? 20.0
                : Math.max(0.0, Math.min(20.0, tpsValues[0]));
        Runtime runtime = Runtime.getRuntime();
        long used = runtime.totalMemory() - runtime.freeMemory();
        long max = runtime.maxMemory();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        int chunks = 0;
        int entities = 0;
        int dropped = 0;
        for (World world : plugin.getServer().getWorlds()) {
            chunks += world.getLoadedChunks().length;
            for (var entity : world.getEntities()) {
                entities++;
                if (entity instanceof Item) dropped++;
            }
        }
        double memoryPercent = max <= 0 ? 0.0 : used * 100.0 / max;
        Pressure nextPressure = tps < 12.0 || memoryPercent >= 95.0 ? Pressure.CRITICAL
                : tps < 17.0 || memoryPercent >= 85.0 || entities >= 1500 || chunks >= 1200
                ? Pressure.ELEVATED : Pressure.NORMAL;
        int budget = nextPressure == Pressure.CRITICAL ? ADMIN_BUDGET_CRITICAL
                : nextPressure == Pressure.ELEVATED ? ADMIN_BUDGET_ELEVATED : ADMIN_BUDGET_NORMAL;
        return new Snapshot(Instant.now(), tps, used, max, load,
                runtime.availableProcessors(), plugin.getServer().getOnlinePlayers().size(),
                chunks, entities, dropped, nextPressure, budget);
    }

    private void applyPopulationBudget(int percent) {
        if (!adaptiveBackgroundWork) return;
        var population = plugin.getPopulationModule();
        if (population == null || !population.isAdaptiveRuntimeActive()) return;
        int before = population.adaptiveUpdateBudget();
        population.setAdaptiveUpdateBudgetPercent(percent);
        int after = population.adaptiveUpdateBudget();
        if (after > 0 && before > 0 && before != after && notifyAffectedPlayers) {
            String detail = "Living Population NPC updates are temporarily adjusted from "
                    + before + " to " + after + " operations per tick because server performance is "
                    + pressure.toString().toLowerCase(Locale.ROOT) + ". This is reversible; no NPCs or player property were removed.";
            for (Player player : plugin.getServer().getOnlinePlayers()) {
                player.sendMessage(Component.text("[Platinum] " + detail));
            }
        }
    }

    private String pressureReason(Snapshot snapshot) {
        List<String> reasons = new ArrayList<>();
        if (snapshot.tps() < 17.0) reasons.add(String.format(Locale.ROOT, "TPS %.1f", snapshot.tps()));
        if (snapshot.memoryUsePercent() >= 85.0) {
            reasons.add(String.format(Locale.ROOT, "memory %.1f%%", snapshot.memoryUsePercent()));
        }
        if (snapshot.loadedEntities() >= 1500) reasons.add("loaded entities " + snapshot.loadedEntities());
        if (snapshot.loadedChunks() >= 1200) reasons.add("loaded chunks " + snapshot.loadedChunks());
        return reasons.isEmpty() ? "server pressure returned to normal" : String.join(", ", reasons);
    }

    private void notifyAdmins(String message) {
        if (!notifyAdmins) return;
        Component notice = Component.text("[Platinum Performance] " + message);
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            if (player.hasPermission("platinum.performance.notify")
                    || player.hasPermission("platinum.admin")
                    || player.hasPermission("platinum.developer")) {
                player.sendMessage(notice);
            }
        }
    }

    private static final long ITEM_NOTICE_COOLDOWN_MILLIS = 60_000L;

    private void notifyItemAffectedPlayer(Player player, String message) {
        if (!notifyAffectedPlayers || player == null || !player.isOnline()) return;
        long now = System.currentTimeMillis();
        java.util.UUID playerId = player.getUniqueId();
        long lastNotice = lastItemNoticeByPlayer.getOrDefault(playerId, 0L);
        if (now - lastNotice < ITEM_NOTICE_COOLDOWN_MILLIS) return;
        lastItemNoticeByPlayer.put(playerId, now);
        player.sendMessage(Component.text("[Platinum] " + message));
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        lastItemNoticeByPlayer.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onItemDespawn(ItemDespawnEvent event) {
        if (closed) return;
        observedNaturalItemDespawns++;
        // Natural Minecraft despawns are routine, not performance incidents.
        // Keep them silent by default; optional notices are independently configurable.
        if (!itemDespawnNoticePolicy.enabled()) return;
        Item item = event.getEntity();
        var ownerId = item.getOwner();
        var location = item.getLocation().clone();
        scheduleOwnedTask(() -> {
            if (item.isValid()) return;
            String message = "A dropped item despawned naturally near "
                    + location.getBlockX() + ", " + location.getBlockY() + ", "
                    + location.getBlockZ() + ". Platinum did not remove it.";
            if (itemDespawnNoticePolicy.players()) {
                if (ownerId != null) {
                    Player owner = Bukkit.getPlayer(ownerId);
                    if (owner != null && owner.isOnline()) notifyItemAffectedPlayer(owner, message);
                } else if (location.getWorld() != null) {
                    for (Player player : location.getWorld().getPlayers()) {
                        if (player.getLocation().distanceSquared(location) <= 256.0) {
                            notifyItemAffectedPlayer(player, message);
                        }
                    }
                }
            }
            long now = System.currentTimeMillis();
            if (itemDespawnNoticePolicy.admins() && now - lastAdminItemNoticeMillis >= 300_000L) {
                lastAdminItemNoticeMillis = now;
                notifyAdmins("Natural dropped-item despawns have been observed. See /performance for current dropped-item counts; Platinum did not run item cleanup.");
            }
        }, false);
    }

    private void appendAudit(String message) {
        String line = Instant.now() + " | " + message + System.lineSeparator();
        scheduleOwnedTask(() -> {
            try {
                Files.createDirectories(auditFile.getParent());
                Files.writeString(auditFile, line, StandardCharsets.UTF_8,
                        StandardOpenOption.CREATE, StandardOpenOption.WRITE, StandardOpenOption.APPEND);
            } catch (IOException | SecurityException failure) {
                diagnostics.record(DiagnosticSeverity.WARNING, "adaptive-performance",
                        DiagnosticPhase.RUNTIME, "Could not append the adaptive performance audit log.", failure);
            }
        }, true);
    }

    private boolean scheduleOwnedTask(Runnable action, boolean asynchronous) {
        if (closed || !plugin.isEnabled()) return false;
        final BukkitTask[] handle = new BukkitTask[1];
        final boolean[] completed = {false};
        Runnable guarded = () -> {
            synchronized (taskLock) {
                completed[0] = true;
                if (handle[0] != null) pendingTasks.remove(handle[0]);
            }
            if (!closed && plugin.isEnabled()) action.run();
        };
        try {
            BukkitTask scheduled = asynchronous
                    ? Bukkit.getScheduler().runTaskAsynchronously(plugin, guarded)
                    : Bukkit.getScheduler().runTask(plugin, guarded);
            synchronized (taskLock) {
                handle[0] = scheduled;
                if (closed) scheduled.cancel();
                else if (!completed[0]) pendingTasks.add(scheduled);
            }
            return !closed;
        } catch (org.bukkit.plugin.IllegalPluginAccessException shuttingDown) {
            if (handle[0] != null) handle[0].cancel();
            return false;
        }
    }

    public Snapshot latestSnapshot() {
        return latest;
    }

    /** Recommended allowance for Platinum-owned background work; it does not alter server-wide rules. */
    public int platinumWorkBudgetPercent() {
        if (!adaptiveBackgroundWork) return ADMIN_BUDGET_NORMAL;
        return latest == null ? ADMIN_BUDGET_NORMAL : latest.platinumWorkBudgetPercent();
    }

    public List<String> statusLines() {
        Snapshot snapshot = latest;
        if (snapshot == null) return List.of("Performance metrics are not available yet.");
        return List.of(
                "Mode: " + snapshot.pressure(),
                String.format(Locale.ROOT, "TPS: %.2f", snapshot.tps()),
                String.format(Locale.ROOT, "Memory: %.1f%% (%d / %d MiB)",
                        snapshot.memoryUsePercent(), snapshot.usedMemoryBytes() / 1048576L,
                        snapshot.maxMemoryBytes() / 1048576L),
                String.format(Locale.ROOT, "System load: %.2f | CPU cores: %d",
                        snapshot.systemLoadAverage(), snapshot.processors()),
                "Players: " + snapshot.onlinePlayers() + " | Loaded chunks: " + snapshot.loadedChunks(),
                "Loaded entities: " + snapshot.loadedEntities() + " | Dropped items: " + snapshot.droppedItems(),
                "Natural item despawns observed since startup: " + observedNaturalItemDespawns,
                "Platinum background-work budget: " + snapshot.platinumWorkBudgetPercent() + "%"
        );
    }

    @Override
    public synchronized void close() {
        if (closed) return;
        closed = true;
        if (task != null) {
            task.cancel();
            task = null;
        }
        synchronized (taskLock) {
            for (BukkitTask pending : Set.copyOf(pendingTasks)) pending.cancel();
            pendingTasks.clear();
        }
        org.bukkit.event.HandlerList.unregisterAll(this);
    }
}
