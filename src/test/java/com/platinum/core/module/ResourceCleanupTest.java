package com.platinum.core.module;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class ResourceCleanupTest {
    @Test
    void continuesClosingResourcesAfterOneCleanupFailure() {
        ArrayDeque<AutoCloseable> resources = new ArrayDeque<>();
        AtomicBoolean laterResourceClosed = new AtomicBoolean();
        AtomicInteger failures = new AtomicInteger();
        resources.push(() -> laterResourceClosed.set(true));
        resources.push(() -> { throw new IOException("injected close failure"); });

        int count = ResourceCleanup.closeAll(resources, ignored -> failures.incrementAndGet());

        assertEquals(1, count);
        assertEquals(1, failures.get());
        assertTrue(laterResourceClosed.get());
        assertTrue(resources.isEmpty());
    }
}
