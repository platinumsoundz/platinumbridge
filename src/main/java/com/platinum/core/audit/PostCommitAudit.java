package com.platinum.core.audit;

import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Keeps an audit-writer failure separate from an already committed business mutation.
 * Callers must invoke this only after the authoritative mutation has succeeded.
 */
public final class PostCommitAudit {

    private PostCommitAudit() {
    }

    /**
     * Attempts to record a committed outcome without allowing audit failure to be
     * mistaken for failure of the mutation itself.
     *
     * @return true only when the audit writer accepted the record
     */
    public static boolean record(BooleanSupplier writer, Consumer<String> failureReporter) {
        Objects.requireNonNull(writer, "writer");
        Objects.requireNonNull(failureReporter, "failureReporter");
        try {
            if (writer.getAsBoolean()) {
                return true;
            }
            failureReporter.accept("Audit writer rejected the committed outcome.");
        } catch (RuntimeException failure) {
            String message = failure.getMessage();
            failureReporter.accept("Audit writer failed for the committed outcome: "
                    + (message == null || message.isBlank()
                    ? failure.getClass().getSimpleName() : message));
        }
        return false;
    }
}
