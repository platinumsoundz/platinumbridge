package com.platinum.core.module;

import java.util.concurrent.atomic.AtomicBoolean;

/** One-shot guard for tasks that must never run again after their first failure. */
public final class TaskFailureGate {
    private final AtomicBoolean failed = new AtomicBoolean();

    public boolean mayRun() {
        return !failed.get();
    }

    /** Returns true only for the first failure. */
    public boolean failOnce() {
        return failed.compareAndSet(false, true);
    }
}
