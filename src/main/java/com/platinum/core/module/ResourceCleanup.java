package com.platinum.core.module;

import java.util.Deque;
import java.util.Objects;
import java.util.function.Consumer;

/** Closes a resource stack in reverse order without abandoning later cleanup. */
public final class ResourceCleanup {
    private ResourceCleanup() { }

    /** Removes the exact resource instance, even when another resource compares equal. */
    static boolean removeIdentity(Deque<? extends AutoCloseable> resources, AutoCloseable target) {
        if (resources == null || target == null) return false;
        java.util.Iterator<? extends AutoCloseable> iterator = resources.iterator();
        while (iterator.hasNext()) {
            if (iterator.next() == target) {
                iterator.remove();
                return true;
            }
        }
        return false;
    }

    public static int closeAll(Deque<? extends AutoCloseable> resources,
                              Consumer<Throwable> failureHandler) {
        Objects.requireNonNull(resources, "resources");
        Objects.requireNonNull(failureHandler, "failureHandler");
        int failures = 0;
        while (!resources.isEmpty()) {
            AutoCloseable resource = resources.pop();
            try {
                resource.close();
            } catch (Exception | LinkageError failure) {
                failures++;
                try {
                    failureHandler.accept(failure);
                } catch (RuntimeException | LinkageError reportingFailure) {
                    failure.addSuppressed(reportingFailure);
                }
            }
        }
        return failures;
    }
}
