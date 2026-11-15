package com.platinum.test;

import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.mockbukkit.mockbukkit.MockBukkit;

/**
 * Ensures registry-backed Bukkit types have an active mock server before each
 * test. Tests share the JVM server; individual tests must not unmock it.
 */
public final class MockBukkitExtension implements BeforeEachCallback, AfterEachCallback {

    private static final ExtensionContext.Namespace NAMESPACE =
            ExtensionContext.Namespace.create(MockBukkitExtension.class);
    private static final String STARTED_BY_EXTENSION = "started-by-extension";

    @Override
    public synchronized void beforeEach(ExtensionContext context) {
        boolean started = MockBukkit.getMock() == null;
        if (started) MockBukkit.mock();
        context.getStore(NAMESPACE).put(STARTED_BY_EXTENSION, started);
    }

    @Override
    public synchronized void afterEach(ExtensionContext context) {
        Boolean started = context.getStore(NAMESPACE).remove(STARTED_BY_EXTENSION, Boolean.class);
        if (Boolean.TRUE.equals(started) && MockBukkit.isMocked()) {
            MockBukkit.unmock();
        }
    }
}
