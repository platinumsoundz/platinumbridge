package com.platinum.core.module;

import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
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
    void missingDiagnosticCollectorInTestScopeGetsMatchingSessionCollector() {
        MockBukkit.mock();
        JavaPlugin plugin = MockBukkit.createMockPlugin();
        var scope = com.platinum.core.setup.TestModeStorageScope.test(
                java.util.UUID.fromString("a3e0c22d-0f75-4f13-9a10-4a2d5c8f9e10"));

        ModuleContext context = new ModuleContext(plugin, "test-module", null, scope);

        assertEquals(scope, context.diagnostics().storageScope());
        context.close();
    }

    @Test
    void rejectsDiagnosticCollectorFromDifferentStorageScope() {
        MockBukkit.mock();
        JavaPlugin plugin = MockBukkit.createMockPlugin();
        var liveDiagnostics = new com.platinum.core.diagnostics.DiagnosticService(
                plugin.getLogger(), plugin.getDataFolder().toPath(),
                com.platinum.core.setup.TestModeStorageScope.live());
        var testScope = com.platinum.core.setup.TestModeStorageScope.test(
                java.util.UUID.fromString("b4f1d33e-1a86-4f24-8b21-5b3e6d9fa011"));

        assertThrows(IllegalArgumentException.class,
                () -> new ModuleContext(plugin, "test-module", liveDiagnostics, testScope));
    }

    @Test
    void completedOneShotTaskIsRemovedFromModuleCleanupRegistry() {
        ServerMock server = MockBukkit.mock();
        JavaPlugin plugin = MockBukkit.createMockPlugin();
        ModuleContext context = new ModuleContext(plugin, "test-module");
        AtomicInteger executions = new AtomicInteger();

        BukkitTask task = context.runTaskLater(executions::incrementAndGet, 1L);
        assertEquals(1, context.trackedResourceCount());

        server.getScheduler().performTicks(1);

        assertEquals(1, executions.get());
        assertNotNull(task);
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

        assertDoesNotThrow(() -> server.getScheduler().performTicks(1));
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
        server.getScheduler().performTicks(5);
        assertEquals(0, executions.get());
        assertEquals(0, context.trackedResourceCount());
    }

    @Test
    void manuallyCancelledRepeatingTaskReleasesItsCleanupRegistration() {
        MockBukkit.mock();
        JavaPlugin plugin = MockBukkit.createMockPlugin();
        ModuleContext context = new ModuleContext(plugin, "test-module");

        BukkitTask task = context.runTaskTimer(() -> { }, 1L, 1L);
        assertEquals(1, context.trackedResourceCount());

        context.cancelTask(task);

        assertTrue(task.isCancelled());
        assertEquals(0, context.trackedResourceCount());
        context.close();
    }


    @Test
    void explicitlyUntrackedCompletedResourceIsNotClosedAgainAtShutdown() {
        MockBukkit.mock();
        JavaPlugin plugin = MockBukkit.createMockPlugin();
        ModuleContext context = new ModuleContext(plugin, "test-module");
        AtomicInteger closes = new AtomicInteger();
        AutoCloseable resource = closes::incrementAndGet;

        context.track(resource);
        assertTrue(context.untrack(resource));
        assertFalse(context.untrack(resource));
        context.close();

        assertEquals(0, closes.get());
    }

    @Test
    void repeatingTaskFailureCancelsAndReleasesItsCleanupRegistration() {
        ServerMock server = MockBukkit.mock();
        JavaPlugin plugin = MockBukkit.createMockPlugin();
        ModuleContext context = new ModuleContext(plugin, "test-module");

        BukkitTask task = context.runTaskTimer(
                () -> { throw new IllegalStateException("expected repeating task failure"); }, 1L, 1L);
        assertEquals(1, context.trackedResourceCount());

        assertDoesNotThrow(() -> server.getScheduler().performTicks(1));

        assertTrue(task.isCancelled());
        assertEquals(0, context.trackedResourceCount());
        context.close();
    }

}
