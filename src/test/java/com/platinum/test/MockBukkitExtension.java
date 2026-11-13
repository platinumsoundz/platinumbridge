package com.platinum.test;

import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.mockbukkit.mockbukkit.MockBukkit;

/**
 * Ensures registry-backed Bukkit types have an active mock server before each
 * test. Tests share the JVM server; individual tests must not unmock it.
 */
public final class MockBukkitExtension implements BeforeEachCallback {

    @Override
    public synchronized void beforeEach(ExtensionContext context) {
        try {
            MockBukkit.getMock();
        } catch (IllegalStateException notStarted) {
            MockBukkit.mock();
        }
    }
}
