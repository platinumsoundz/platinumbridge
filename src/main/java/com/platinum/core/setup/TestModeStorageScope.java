package com.platinum.core.setup;

import java.util.Objects;
import java.util.UUID;

/**
 * Immutable storage scope captured when an operation begins.
 *
 * <p>This value is only a routing contract. It does not create a test
 * namespace, redirect a store, or authorize Test Mode activation. Callers
 * must pass the same captured instance/value through the complete operation,
 * including callbacks, journals, compensation and recovery.</p>
 */
public record TestModeStorageScope(Kind kind, UUID testSessionId) {

    public enum Kind {
        LIVE,
        TEST
    }

    private static final TestModeStorageScope LIVE_SCOPE =
            new TestModeStorageScope(Kind.LIVE, null);

    public TestModeStorageScope {
        Objects.requireNonNull(kind, "kind");
        if (kind == Kind.LIVE && testSessionId != null) {
            throw new IllegalArgumentException("Live scope cannot carry a test session ID.");
        }
        if (kind == Kind.TEST && testSessionId == null) {
            throw new IllegalArgumentException("Test scope requires a unique test session ID.");
        }
    }

    public static TestModeStorageScope live() {
        return LIVE_SCOPE;
    }

    public static TestModeStorageScope test(UUID testSessionId) {
        return new TestModeStorageScope(Kind.TEST,
                Objects.requireNonNull(testSessionId, "testSessionId"));
    }

    public boolean isTest() {
        return kind == Kind.TEST;
    }

    /**
     * Returns a single safe namespace segment for a future scoped store.
     * This string alone does not make a store scope-aware or safe.
     */
    public String namespaceSegment() {
        return isTest() ? "test-" + testSessionId : "live";
    }
}
