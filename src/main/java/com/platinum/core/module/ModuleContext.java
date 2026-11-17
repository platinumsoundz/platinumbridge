package com.platinum.core.module;

import com.platinum.Platinum;
import com.platinum.core.world.WorldProfile;
import com.platinum.core.world.WorldProfileContext;
import com.platinum.core.world.FeatureOwnership;
import com.platinum.core.world.FeatureProvider;
import org.bukkit.World;
import org.bukkit.entity.Player;
import java.util.Optional;

import org.bukkit.Bukkit;
import org.bukkit.event.Listener;
import org.bukkit.plugin.PluginManager;
import com.platinum.core.diagnostics.GuardedEventRegistrar;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import com.platinum.core.diagnostics.DiagnosticPhase;
import com.platinum.core.diagnostics.DiagnosticService;
import com.platinum.core.diagnostics.DiagnosticSeverity;

import java.util.concurrent.atomic.AtomicReference;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Resource scope supplied to a module during startup.
 *
 * Anything registered here is closed in reverse order on module shutdown,
 * including partial-startup rollback.
 */
public final class ModuleContext implements AutoCloseable {

    private final JavaPlugin plugin;
    private final String moduleId;
    private final DiagnosticService diagnostics;
    private final com.platinum.core.setup.TestModeStorageScope storageScope;
    private final Deque<AutoCloseable> resources = new ArrayDeque<>();
    private final Map<BukkitTask, AutoCloseable> taskResources = new IdentityHashMap<>();
    private final Map<AutoCloseable, Boolean> trackedResources = new IdentityHashMap<>();
    private final java.util.concurrent.atomic.AtomicBoolean acceptingTasks =
            new java.util.concurrent.atomic.AtomicBoolean(true);
    private boolean closed;
    private String blockedReason;

    ModuleContext(JavaPlugin plugin, String moduleId) {
        this(plugin, moduleId, null, defaultStorageScope(plugin));
    }

    ModuleContext(JavaPlugin plugin, String moduleId, DiagnosticService diagnostics) {
        this(plugin, moduleId, diagnostics, defaultStorageScope(plugin));
    }

    private static com.platinum.core.setup.TestModeStorageScope defaultStorageScope(JavaPlugin plugin) {
        if (plugin instanceof Platinum platinum) {
            return Objects.requireNonNull(platinum.storageScope(), "Platinum storage scope");
        }
        return com.platinum.core.setup.TestModeStorageScope.live();
    }

    ModuleContext(JavaPlugin plugin, String moduleId, DiagnosticService diagnostics,
                  com.platinum.core.setup.TestModeStorageScope storageScope) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.moduleId = Objects.requireNonNull(moduleId, "moduleId");
        this.storageScope = Objects.requireNonNull(storageScope, "storageScope");
        // A missing collector must never silently fall back to LIVE report
        // paths or shared detailed logging when a scoped module is created.
        if (diagnostics != null && !diagnostics.storageScope().equals(this.storageScope)) {
            throw new IllegalArgumentException(
                    "Module context and diagnostic collector must share the same immutable storage scope.");
        }
        this.diagnostics = diagnostics != null ? diagnostics
                : new DiagnosticService(plugin.getLogger(), plugin.getDataFolder().toPath(), this.storageScope);
    }

    public JavaPlugin plugin() {
        return plugin;
    }

    public String moduleId() {
        return moduleId;
    }

    public DiagnosticService diagnostics() {
        return diagnostics;
    }

    /** Immutable storage scope captured for this module's entire lifecycle. */
    public com.platinum.core.setup.TestModeStorageScope storageScope() {
        return storageScope;
    }

    /** Returns true only for a feature whose module, config and feature dependencies resolved. */
    public boolean isFeatureEnabled(String featureId) {
        return plugin instanceof Platinum platinum
                && platinum.getModuleRegistry() != null
                && platinum.getModuleRegistry().isFeatureEnabled(featureId);
    }

    /** Registers a listener only when its independently configured feature is available. */
    public synchronized <T extends Listener> Optional<T> registerFeatureListener(String featureId, T listener) {
        if (!isFeatureEnabled(featureId)) return Optional.empty();
        return Optional.of(registerListener(listener));
    }

    /** Resolves the supplied world's profile using its stable namespaced world key. */
    public WorldProfile worldProfile(World world) {
        if (!(plugin instanceof Platinum platinum)) {
            throw new IllegalStateException("World profiles are only available from PlatinumBridge.");
        }
        return platinum.getWorldProfile(world);
    }

    /** Returns a fresh player/world policy snapshot; do not cache across world changes. */
    public WorldProfileContext worldProfile(Player player) {
        if (!(plugin instanceof Platinum platinum)) {
            throw new IllegalStateException("Player world profiles are only available from PlatinumBridge.");
        }
        return platinum.getWorldProfileContext(player);
    }

    /** Resolves only an explicitly configured feature owner for this world. */
    public Optional<FeatureOwnership> featureOwnership(String featureId, World world) {
        if (!(plugin instanceof Platinum platinum) || world == null) return Optional.empty();
        return platinum.getFeatureOwnershipService().resolve(featureId, world.getKey().toString());
    }

    /** Native behaviour is off unless an explicit ownership rule assigns it to Platinum. */
    public boolean isPlatinumFeatureEnabled(String featureId, World world) {
        if (!(plugin instanceof Platinum platinum) || world == null) return false;
        return platinum.isPlatinumFeatureEnabled(featureId, world);
    }

    /** Player-scoped native feature guard, including the player's current world. */
    public boolean isPlatinumFeatureEnabled(String featureId, Player player) {
        if (!(plugin instanceof Platinum platinum) || player == null) return false;
        return worldProfile(player).ownershipFor(featureId)
                .map(rule -> rule.provider() == FeatureProvider.PLATINUM)
                .orElse(false);
    }

    public synchronized <T extends Listener> T registerListener(T listener) {
        ensureOpen();
        Objects.requireNonNull(listener, "listener");
        PluginManager manager = Bukkit.getPluginManager();
        // Register cleanup before touching Bukkit so even a partial registration
        // failure is rolled back with the rest of this module's resources.
        track(() -> org.bukkit.event.HandlerList.unregisterAll(listener));
        GuardedEventRegistrar.register(manager, listener, plugin, diagnostics, moduleId + ".events");
        return listener;
    }

    public synchronized BukkitTask runTaskTimer(Runnable task, long delayTicks, long periodTicks) {
        ensureOpen();
        if (delayTicks < 0 || periodTicks < 1) {
            throw new IllegalArgumentException("Task delay must be >= 0 and period must be >= 1 tick.");
        }
        Objects.requireNonNull(task, "task");
        AtomicReference<BukkitTask> scheduledReference = new AtomicReference<>();
        TaskFailureGate failureGate = new TaskFailureGate();
        Runnable guardedTask = () -> {
            if (!acceptingTasks.get() || !failureGate.mayRun()) return;
            try {
                task.run();
            } catch (Exception | LinkageError failure) {
                if (!failureGate.failOnce()) return;
                recordTaskFailure("Repeating task failed and was isolated: " + safeFailureMessage(failure), failure);
                BukkitTask scheduled = scheduledReference.get();
                if (scheduled != null) {
                    cancelTask(scheduled);
                }
            }
        };
        BukkitTask scheduled = Bukkit.getScheduler().runTaskTimer(
                plugin, guardedTask, delayTicks, periodTicks);
        scheduledReference.set(scheduled);
        registerTaskResource(scheduled);
        // Cover the rare case where a short-delay task fails before its
        // cleanup registration has been installed by the scheduling caller.
        if (!failureGate.mayRun()) cancelTask(scheduled);
        return scheduled;
    }

    public synchronized BukkitTask runTaskLater(Runnable task, long delayTicks) {
        ensureOpen();
        if (delayTicks < 0) {
            throw new IllegalArgumentException("Task delay must be >= 0.");
        }
        Objects.requireNonNull(task, "task");
        AtomicReference<BukkitTask> scheduledReference = new AtomicReference<>();
        AtomicReference<AutoCloseable> cleanupReference = new AtomicReference<>();
        java.util.concurrent.atomic.AtomicBoolean completed = new java.util.concurrent.atomic.AtomicBoolean();
        Runnable guardedTask = () -> {
            try {
                if (!acceptingTasks.get()) return;
                try {
                    task.run();
                } catch (Exception | LinkageError failure) {
                    recordTaskFailure("One-shot task failed: " + safeFailureMessage(failure), failure);
                }
            } finally {
                completed.set(true);
                releaseCompletedTask(scheduledReference.get(), cleanupReference.get());
            }
        };
        BukkitTask scheduled = Bukkit.getScheduler().runTaskLater(plugin, guardedTask, delayTicks);
        scheduledReference.set(scheduled);
        AutoCloseable cleanup = registerTaskResource(scheduled);
        cleanupReference.set(cleanup);
        // A zero-delay task may run before its cleanup handle is registered if
        // the caller scheduled from another thread. Recheck after registration.
        if (completed.get()) releaseCompletedTask(scheduled, cleanup);
        return scheduled;
    }

    private synchronized AutoCloseable registerTaskResource(BukkitTask task) {
        AutoCloseable cleanup = task::cancel;
        taskResources.put(task, cleanup);
        track(cleanup);
        return cleanup;
    }

    private synchronized void releaseCompletedTask(BukkitTask task, AutoCloseable cleanup) {
        if (task != null && taskResources.get(task) == cleanup) taskResources.remove(task);
        if (cleanup != null) {
            ResourceCleanup.removeIdentity(resources, cleanup);
            trackedResources.remove(cleanup);
        }
    }

    /** Cancels a task and releases its module-owned cleanup handle immediately. */
    public synchronized void cancelTask(BukkitTask task) {
        if (task == null) return;
        AutoCloseable cleanup = taskResources.remove(task);
        if (cleanup != null) {
            ResourceCleanup.removeIdentity(resources, cleanup);
            trackedResources.remove(cleanup);
        }
        try {
            task.cancel();
        } catch (RuntimeException | LinkageError failure) {
            recordCleanupFailure(failure);
        }
    }

    synchronized int trackedResourceCount() {
        return resources.size();
    }

    /** Marks a module as intentionally unavailable without treating its safety gate as a startup error. */
    public synchronized void markBlocked(String reason) {
        ensureOpen();
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("A non-empty blocked reason is required.");
        }
        if (blockedReason != null) {
            throw new IllegalStateException("Module has already been marked blocked.");
        }
        blockedReason = reason.trim();
    }

    /** Returns the intentional startup block reason, if the module requested one. */
    public synchronized Optional<String> blockedReason() {
        return Optional.ofNullable(blockedReason);
    }

    public synchronized <T extends AutoCloseable> T track(T resource) {
        ensureOpen();
        Objects.requireNonNull(resource, "resource");
        if (trackedResources.containsKey(resource)) {
            throw new IllegalArgumentException("The same resource instance cannot be tracked more than once.");
        }
        resources.push(resource);
        trackedResources.put(resource, Boolean.TRUE);
        return resource;
    }

    /**
     * Removes a previously tracked resource after its owner has completed
     * cleanup. This does not close the resource; callers must close it first.
     */
    public synchronized boolean untrack(AutoCloseable resource) {
        if (resource == null || !trackedResources.containsKey(resource)) return false;
        boolean removed = ResourceCleanup.removeIdentity(resources, resource);
        trackedResources.remove(resource);
        return removed;
    }

    private static String safeFailureMessage(Throwable failure) {
        String message = failure.getMessage();
        return message == null || message.isBlank()
                ? failure.getClass().getSimpleName() : message;
    }

    private void recordTaskFailure(String message, Throwable failure) {
        if (diagnostics != null) {
            diagnostics.record(DiagnosticSeverity.ERROR, moduleId, DiagnosticPhase.RUNTIME, message, failure);
        } else {
            plugin.getLogger().log(java.util.logging.Level.SEVERE,
                    "[Module:" + moduleId + "] " + message, failure);
        }
    }

    private void ensureOpen() {
        if (closed) {
            throw new IllegalStateException("Module context '" + moduleId + "' is already closed.");
        }
    }

    @Override
    public synchronized void close() {
        if (closed) {
            return;
        }
        closed = true;
        acceptingTasks.set(false);
        ResourceCleanup.closeAll(resources, this::recordCleanupFailure);
        taskResources.clear();
        trackedResources.clear();
    }

    private void recordCleanupFailure(Throwable failure) {
        if (diagnostics != null) {
            diagnostics.record(DiagnosticSeverity.WARNING, moduleId, DiagnosticPhase.MODULE_SHUTDOWN,
                    "Module resource cleanup failed: " + safeFailureMessage(failure), failure);
        } else {
            plugin.getLogger().log(java.util.logging.Level.WARNING,
                    "[Module:" + moduleId + "] Resource cleanup failed.", failure);
        }
    }
}
