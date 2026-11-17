package com.platinum.config;

import java.util.Objects;

/**
 * Applies a configuration mutation, persists it, and restores the previous
 * in-memory state if either the mutation or persistence fails.
 *
 * This does not claim that a storage provider which throws after a partial
 * write has left the on-disk file unchanged; callers must report that failure.
 */
public final class ConfigSaveTransaction {
    private ConfigSaveTransaction() { }

    public enum Status {
        SAVED,
        FAILED_ROLLED_BACK,
        FAILED_ROLLBACK_FAILED
    }

    public record Result(Status status, RuntimeException failure,
                         RuntimeException rollbackFailure) {
        public boolean saved() {
            return status == Status.SAVED;
        }
    }

    public static Result execute(Runnable apply, Runnable rollback, Runnable persist) {
        Objects.requireNonNull(apply, "apply");
        Objects.requireNonNull(rollback, "rollback");
        Objects.requireNonNull(persist, "persist");
        try {
            apply.run();
            persist.run();
            return new Result(Status.SAVED, null, null);
        } catch (RuntimeException failure) {
            try {
                rollback.run();
                return new Result(Status.FAILED_ROLLED_BACK, failure, null);
            } catch (RuntimeException rollbackFailure) {
                failure.addSuppressed(rollbackFailure);
                return new Result(Status.FAILED_ROLLBACK_FAILED, failure, rollbackFailure);
            }
        }
    }
}
