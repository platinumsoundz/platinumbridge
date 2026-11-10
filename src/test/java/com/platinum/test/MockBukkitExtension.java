package com.platinum.test;

import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.mockbukkit.mockbukkit.MockBukkit;

/**
 * Starts one mock Paper server before tests touch registry-backed Bukkit types.
 * The server remains alive for the test JVM so static Bukkit registries are
 * initialised once and shared consistently across test classes.
 */
public final class MockBukkitExtension implements BeforeAllCallback {
    private static boolean started;

    @Override
    public synchronized void beforeAll(ExtensionContext context) {
        if (!started) {
            MockBukkit.mock();
            started = true;
        }
    }
}
