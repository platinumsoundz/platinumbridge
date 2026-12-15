package com.platinum.core.setup;

import java.io.IOException;
import java.util.Objects;

/**
 * Converts terminal setup transaction evidence into a durable audit event.
 *
 * This adapter does not advance the transaction state machine or execute
 * configuration changes. Call it after the transaction reaches a terminal
 * phase, and treat an IOException as an audit-persistence failure.
 */
public final class ServerSetupTransactionAuditor {
    private ServerSetupTransactionAuditor() {
    }

    public static ServerSetupAuditStore.AuditRecord terminalRecord(
            ServerSetupTransactionCoordinator.State state,
            long timestampEpochMillis) {
        Objects.requireNonNull(state, "state");
        if (timestampEpochMillis <= 0) {
            throw new IllegalArgumentException("Audit timestamp must be positive");
        }

        ServerSetupAuditStore.Outcome outcome = switch (state.phase()) {
            case VERIFIED -> ServerSetupAuditStore.Outcome.APPLIED;
            case ROLLED_BACK -> ServerSetupAuditStore.Outcome.ROLLED_BACK;
            case FAILED, WRITE_NOT_APPLIED -> ServerSetupAuditStore.Outcome.FAILED;
            case RECOVERY_FAILED -> ServerSetupAuditStore.Outcome.RECOVERY_FAILED;
            default -> throw new IllegalArgumentException(
                    "Only terminal transaction phases can be written as terminal audit records");
        };

        String backupName = state.backupFileName();
        String detail = "transaction=" + state.transactionId()
                + "; phase=" + state.phase()
                + "; backupSha256=" + (state.backupSha256().isEmpty() ? "none" : state.backupSha256())
                + "; " + state.detail();
        if (detail.length() > 512) {
            detail = detail.substring(0, 512);
        }
        return new ServerSetupAuditStore.AuditRecord(timestampEpochMillis, outcome,
                state.ownerId(), state.planFingerprint(), state.snapshotFingerprint(),
                backupName, detail);
    }

    /**
     * Appends a terminal event. A persistence failure is propagated and must
     * remain visible to the caller; it must never be treated as transaction
     * success or as proof that a recovery failure was recorded.
     */
    public static void appendTerminal(
            ServerSetupAuditStore store,
            ServerSetupTransactionCoordinator.State state,
            long timestampEpochMillis) throws IOException {
        Objects.requireNonNull(store, "store");
        store.append(terminalRecord(state, timestampEpochMillis));
    }
}
