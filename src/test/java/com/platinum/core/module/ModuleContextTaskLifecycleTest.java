package com.platinum.core.module;

import be.seeseemelk.mockbukkit.MockBukkit;
import be.seeseemelk.mockbukkit.ServerMock;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class ModuleContextTaskLifecycleTest {

    @AfterEach
    void tearDown() {
        if (MockBukkit.isMocked()) MockBukkit.unmock();
    }

    @Test
    void completedOneShotTaskIsRemovedFromModuleCleanupRegistry() {
        ServerMock server = MockBukkit.mock();
        JavaPlugin plugin = MockBukkit.createMockPlugin();
        ModuleContext context = new ModuleContext(plugin, "test-module");
        AtomicInteger executions = new AtomicInteger();

        BukkitTask task = context.runTaskLater(executions::incrementAndGet, 1L);
        assertEquals(1, context.trackedResourceCount());

        server.getScheduler().performTicks(1L);

        assertEquals(1, executions.get());
        assertTrue(task.isCancelled() || !task.isQueued());
        assertEquals(0, context.trackedResourceCount());
        context.close();
    }

    @Test
    void failedOneShotTaskIsAlsoRemovedFromModuleCleanupRegistry() {
        ServerMock server = MockBukkit.mock();
        JavaPlugin plugin = MockBukkit.createMockPlugin();
        ModuleContext context = new ModuleContext(plugin, "test-module");

        context.runTaskLater(() -> { throw new IllegalStateException("expected test failure"); }, 1L);
        assertEquals(1, context.trackedResourceCount());

        assertDoesNotThrow(() -> server.getScheduler().performTicks(1L));
        assertEquals(0, context.trackedResourceCount());
        context.close();
    }

    @Test
    void closingModuleContextCancelsPendingOneShotTask() {
        ServerMock server = MockBukkit.mock();
        JavaPlugin plugin = MockBukkit.createMockPlugin();
        ModuleContext context = new ModuleContext(plugin, "test-module");
        AtomicInteger executions = new AtomicInteger();

        BukkitTask task = context.runTaskLater(executions::incrementAndGet, 5L);
        context.close();

        assertTrue(task.isCancelled());
        server.getScheduler().performTicks(5L);
        assertEquals(0, executions.get());
        assertEquals(0, context.trackedResourceCount());
    }
}
