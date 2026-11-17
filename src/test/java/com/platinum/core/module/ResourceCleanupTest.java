package com.platinum.core.module;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class ResourceCleanupTest {
    @Test
    void removesTheExactResourceInstanceRatherThanAnEqualResource() {
        class EqualResource implements AutoCloseable {
            @Override public void close() { }
            @Override public boolean equals(Object other) { return other instanceof EqualResource; }
            @Override public int hashCode() { return 1; }
        }
        EqualResource first = new EqualResource();
        EqualResource second = new EqualResource();
        ArrayDeque<AutoCloseable> resources = new ArrayDeque<>();
        resources.push(first);
        resources.push(second);

        assertTrue(ResourceCleanup.removeIdentity(resources, second));
        assertEquals(1, resources.size());
        assertSame(first, resources.peek());
        assertFalse(ResourceCleanup.removeIdentity(resources, second));
    }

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
