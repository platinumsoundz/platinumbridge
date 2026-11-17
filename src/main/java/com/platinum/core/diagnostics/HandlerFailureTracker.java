package com.platinum.core.diagnostics;

/**
 * Small per-handler circuit breaker. A successful invocation resets the
 * consecutive-failure counter; a handler is disabled after repeated failures.
 */
public final class HandlerFailureTracker {
    private final int failureThreshold;
    private int consecutiveFailures;
    private boolean disabled;

    public HandlerFailureTracker(int failureThreshold) {
        if (failureThreshold < 1) {
            throw new IllegalArgumentException("Failure threshold must be at least one.");
        }
        this.failureThreshold = failureThreshold;
    }

    public synchronized boolean recordFailure() {
        if (disabled) return false;
        consecutiveFailures++;
        if (consecutiveFailures >= failureThreshold) {
            disabled = true;
            return true;
        }
        return false;
    }

    public synchronized void recordSuccess() {
        if (!disabled) consecutiveFailures = 0;
    }

    public synchronized int consecutiveFailures() {
        return consecutiveFailures;
    }

    public synchronized boolean disabled() {
        return disabled;
    }
}
