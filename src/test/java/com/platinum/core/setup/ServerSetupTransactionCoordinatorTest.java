package com.platinum.core.setup;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ServerSetupTransactionCoordinatorTest {
    private static final String PLAN = "a".repeat(64);
    private static final String SNAPSHOT = "b".repeat(64);
    private static final String SOURCE = "c".repeat(64);
    private static final String BACKUP = "d".repeat(64);

    private ServerSetupTransactionCoordinator.State captured() {
        return ServerSetupTransactionCoordinator.begin(
                "owner-uuid", PLAN, SNAPSHOT, SOURCE, 1_000L);
    }

    private ServerSetupTransactionCoordinator.State preflighted() {
        var backedUp = ServerSetupTransactionCoordinator.advance(
                captured(), ServerSetupTransactionCoordinator.Phase.BACKUP_VERIFIED,
                1_001L, "Backup verified", "setup-config.backup", BACKUP);
        return ServerSetupTransactionCoordinator.advance(
                backedUp, ServerSetupTransactionCoordinator.Phase.PREFLIGHTED,
                1_002L, "All read-only gates passed", "", "");
    }

    @Test
    void beginsWithExactCaptureAndNoBackupOrMutation() {
        var state = captured();
        assertEquals(ServerSetupTransactionCoordinator.Phase.CAPTURED, state.phase());
        assertEquals(SOURCE, state.originalConfigSha256());
        assertTrue(state.backupFileName().isEmpty());
        assertTrue(state.backupSha256().isEmpty());
    }

    @Test
    void backupMustBeAttachedAtBackupVerifiedStage() {
        assertThrows(IllegalArgumentException.class, () ->
                ServerSetupTransactionCoordinator.advance(
                        captured(), ServerSetupTransactionCoordinator.Phase.BACKUP_VERIFIED,
                        1_001L, "missing digest", "setup-config.backup", ""));
    }

    @Test
    void successfulPathMustPassEveryGateInOrder() {
        var state = preflighted();
        state = ServerSetupTransactionCoordinator.advance(state,
                ServerSetupTransactionCoordinator.Phase.WRITE_ATTEMPTED,
                1_003L, "Write started", "", "");
        state = ServerSetupTransactionCoordinator.advance(state,
                ServerSetupTransactionCoordinator.Phase.RELOAD_ATTEMPTED,
                1_004L, "Reload started", "", "");
        state = ServerSetupTransactionCoordinator.advance(state,
                ServerSetupTransactionCoordinator.Phase.VERIFIED,
                1_005L, "Persisted and runtime values verified", "", "");
        assertEquals(ServerSetupTransactionCoordinator.Phase.VERIFIED, state.phase());
        assertEquals("setup-config.backup", state.backupFileName());
        assertEquals(BACKUP, state.backupSha256());
    }

    @Test
    void confirmedUnchangedWriteHasItsOwnTerminalPhaseAndRetainsBackupEvidence() {
        var state = ServerSetupTransactionCoordinator.advance(preflighted(),
                ServerSetupTransactionCoordinator.Phase.WRITE_ATTEMPTED,
                1_003L, "Write invocation started", "", "");
        var unchanged = ServerSetupTransactionCoordinator.advance(state,
                ServerSetupTransactionCoordinator.Phase.WRITE_NOT_APPLIED,
                1_004L, "Exact original bytes remain present", "", "");
        assertEquals(ServerSetupTransactionCoordinator.Phase.WRITE_NOT_APPLIED, unchanged.phase());
        assertEquals("setup-config.backup", unchanged.backupFileName());
        assertEquals(BACKUP, unchanged.backupSha256());
        assertThrows(IllegalStateException.class, () ->
                ServerSetupTransactionCoordinator.advance(unchanged,
                        ServerSetupTransactionCoordinator.Phase.RELOAD_ATTEMPTED,
                        1_005L, "Cannot resume terminal transaction", "", ""));
    }

    @Test
    void cannotWriteBeforeBackupAndPreflight() {
        assertThrows(IllegalStateException.class, () ->
                ServerSetupTransactionCoordinator.advance(
                        captured(), ServerSetupTransactionCoordinator.Phase.WRITE_ATTEMPTED,
                        1_001L, "skip gates", "", ""));
    }

    @Test
    void cannotSkipReloadVerificationOrRollbackAfterWriteFailure() {
        var state = ServerSetupTransactionCoordinator.advance(preflighted(),
                ServerSetupTransactionCoordinator.Phase.WRITE_ATTEMPTED,
                1_003L, "Write started", "", "");
        assertThrows(IllegalStateException.class, () ->
                ServerSetupTransactionCoordinator.advance(state,
                        ServerSetupTransactionCoordinator.Phase.VERIFIED,
                        1_004L, "skip reload", "", ""));
        assertThrows(IllegalStateException.class, () ->
                ServerSetupTransactionCoordinator.advance(state,
                        ServerSetupTransactionCoordinator.Phase.FAILED,
                        1_004L, "skip rollback", "", ""));
    }

    @Test
    void rollbackMustEndInRolledBackOrCriticalRecoveryFailure() {
        var state = ServerSetupTransactionCoordinator.advance(preflighted(),
                ServerSetupTransactionCoordinator.Phase.WRITE_ATTEMPTED,
                1_003L, "Write started", "", "");
        state = ServerSetupTransactionCoordinator.advance(state,
                ServerSetupTransactionCoordinator.Phase.ROLLBACK_ATTEMPTED,
                1_004L, "Restoring original bytes", "", "");
        var recovered = ServerSetupTransactionCoordinator.advance(state,
                ServerSetupTransactionCoordinator.Phase.ROLLED_BACK,
                1_005L, "Original bytes restored and reloaded", "", "");
        assertEquals(ServerSetupTransactionCoordinator.Phase.ROLLED_BACK, recovered.phase());
        assertEquals(state.transactionId(), recovered.transactionId());

        var failedRecovery = ServerSetupTransactionCoordinator.advance(state,
                ServerSetupTransactionCoordinator.Phase.RECOVERY_FAILED,
                1_006L, "Restore or reload failed; operator intervention required", "", "");
        assertEquals(ServerSetupTransactionCoordinator.Phase.RECOVERY_FAILED, failedRecovery.phase());
    }

    @Test
    void timestampsMustIncreaseAndTerminalStatesCannotAdvance() {
        var state = captured();
        assertThrows(IllegalArgumentException.class, () ->
                ServerSetupTransactionCoordinator.advance(state,
                        ServerSetupTransactionCoordinator.Phase.FAILED,
                        1_000L, "same timestamp", "", ""));
        var failed = ServerSetupTransactionCoordinator.advance(state,
                ServerSetupTransactionCoordinator.Phase.FAILED,
                1_001L, "Capture rejected", "", "");
        assertThrows(IllegalStateException.class, () ->
                ServerSetupTransactionCoordinator.advance(failed,
                        ServerSetupTransactionCoordinator.Phase.BACKUP_VERIFIED,
                        1_002L, "cannot resume terminal transaction", "setup-config.backup", BACKUP));
    }

    @Test
    void stateRetainsIdentityAndRejectsInvalidFingerprints() {
        var state = captured();
        assertThrows(IllegalArgumentException.class, () ->
                new ServerSetupTransactionCoordinator.State(
                        state.transactionId(), state.phase(), state.updatedAtEpochMillis(),
                        state.ownerId(), "not-a-fingerprint", state.snapshotFingerprint(),
                        state.originalConfigSha256(), "", "", ""));
    }
}
