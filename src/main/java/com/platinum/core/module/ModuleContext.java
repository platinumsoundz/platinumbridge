package com.platinum.core.module;

import org.bukkit.Bukkit;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayDeque;
import java.util.Deque;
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
    private final Deque<AutoCloseable> resources = new ArrayDeque<>();
    private boolean closed;

    ModuleContext(JavaPlugin plugin, String moduleId) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.moduleId = Objects.requireNonNull(moduleId, "moduleId");
    }

    public JavaPlugin plugin() {
        return plugin;
    }

    public String moduleId() {
        return moduleId;
    }

    public synchronized <T extends Listener> T registerListener(T listener) {
        ensureOpen();
        Objects.requireNonNull(listener, "listener");
        Bukkit.getPluginManager().registerEvents(listener, plugin);
        track(() -> org.bukkit.event.HandlerList.unregisterAll(listener));
        return listener;
    }

    public synchronized BukkitTask runTaskTimer(Runnable task, long delayTicks, long periodTicks) {
        ensureOpen();
        if (delayTicks < 0 || periodTicks < 1) {
            throw new IllegalArgumentException("Task delay must be >= 0 and period must be >= 1 tick.");
        }
        BukkitTask scheduled = Bukkit.getScheduler().runTaskTimer(plugin, task, delayTicks, periodTicks);
        track(scheduled::cancel);
        return scheduled;
    }

    public synchronized BukkitTask runTaskLater(Runnable task, long delayTicks) {
        ensureOpen();
        if (delayTicks < 0) {
            throw new IllegalArgumentException("Task delay must be >= 0.");
        }
        BukkitTask scheduled = Bukkit.getScheduler().runTaskLater(plugin, task, delayTicks);
        track(scheduled::cancel);
        return scheduled;
    }

    public synchronized <T extends AutoCloseable> T track(T resource) {
        ensureOpen();
        resources.push(Objects.requireNonNull(resource, "resource"));
        return resource;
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
        while (!resources.isEmpty()) {
            try {
                resources.pop().close();
            } catch (Exception exception) {
                plugin.getLogger().warning("[Module:" + moduleId + "] Resource cleanup failed: "
                        + exception.getMessage());
            }
        }
    }
}
