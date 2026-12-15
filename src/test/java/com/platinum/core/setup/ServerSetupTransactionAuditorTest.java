package com.platinum.core.setup;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ServerSetupTransactionAuditorTest {
    @TempDir
    Path directory;

    private static final String HASH = "a".repeat(64);
    private static final String BACKUP_HASH = "b".repeat(64);

    private ServerSetupTransactionCoordinator.State state(
            ServerSetupTransactionCoordinator.Phase terminal) {
        var state = ServerSetupTransactionCoordinator.begin("owner-uuid", HASH, HASH, HASH, 1_000);
        if (terminal == ServerSetupTransactionCoordinator.Phase.FAILED) {
            return ServerSetupTransactionCoordinator.advance(state, terminal, 2_000,
                    "preflight failed", "", "");
        }
        state = ServerSetupTransactionCoordinator.advance(state,
                ServerSetupTransactionCoordinator.Phase.BACKUP_VERIFIED, 2_000,
                "backup verified", "config.yml.backup", BACKUP_HASH);
        if (terminal == ServerSetupTransactionCoordinator.Phase.RECOVERY_FAILED
                || terminal == ServerSetupTransactionCoordinator.Phase.ROLLED_BACK) {
            state = ServerSetupTransactionCoordinator.advance(state,
                    ServerSetupTransactionCoordinator.Phase.PREFLIGHTED, 3_000, "ready", "", "");
            state = ServerSetupTransactionCoordinator.advance(state,
                    ServerSetupTransactionCoordinator.Phase.WRITE_ATTEMPTED, 4_000, "write attempted", "", "");
            state = ServerSetupTransactionCoordinator.advance(state,
                    ServerSetupTransactionCoordinator.Phase.ROLLBACK_ATTEMPTED, 5_000,
                    "rollback attempted", "", "");
            return ServerSetupTransactionCoordinator.advance(state, terminal, 6_000,
                    terminal == ServerSetupTransactionCoordinator.Phase.ROLLED_BACK
                            ? "rollback verified" : "recovery could not be verified", "", "");
        }
        state = ServerSetupTransactionCoordinator.advance(state,
                ServerSetupTransactionCoordinator.Phase.PREFLIGHTED, 3_000, "ready", "", "");
        state = ServerSetupTransactionCoordinator.advance(state,
                ServerSetupTransactionCoordinator.Phase.WRITE_ATTEMPTED, 4_000, "write attempted", "", "");
        if (terminal == ServerSetupTransactionCoordinator.Phase.WRITE_NOT_APPLIED) {
            return ServerSetupTransactionCoordinator.advance(state, terminal, 5_000,
                    "exact original bytes remain", "", "");
        }
        state = ServerSetupTransactionCoordinator.advance(state,
                ServerSetupTransactionCoordinator.Phase.RELOAD_ATTEMPTED, 5_000, "reload attempted", "", "");
        return ServerSetupTransactionCoordinator.advance(state, terminal, 6_000,
                "runtime verified", "", "");
    }

    @Test
    void mapsEveryTerminalPhaseToDistinctAuditOutcome() {
        assertEquals(ServerSetupAuditStore.Outcome.APPLIED,
                ServerSetupTransactionAuditor.terminalRecord(
                        state(ServerSetupTransactionCoordinator.Phase.VERIFIED), 7_000).outcome());
        assertEquals(ServerSetupAuditStore.Outcome.ROLLED_BACK,
                ServerSetupTransactionAuditor.terminalRecord(
                        state(ServerSetupTransactionCoordinator.Phase.ROLLED_BACK), 7_000).outcome());
        assertEquals(ServerSetupAuditStore.Outcome.FAILED,
                ServerSetupTransactionAuditor.terminalRecord(
                        state(ServerSetupTransactionCoordinator.Phase.FAILED), 7_000).outcome());
        assertEquals(ServerSetupAuditStore.Outcome.FAILED,
                ServerSetupTransactionAuditor.terminalRecord(
                        state(ServerSetupTransactionCoordinator.Phase.WRITE_NOT_APPLIED), 7_000).outcome());
        assertEquals(ServerSetupAuditStore.Outcome.RECOVERY_FAILED,
                ServerSetupTransactionAuditor.terminalRecord(
                        state(ServerSetupTransactionCoordinator.Phase.RECOVERY_FAILED), 7_000).outcome());
    }

    @Test
    void refusesNonTerminalTransactionState() {
        var pending = ServerSetupTransactionCoordinator.begin("owner-uuid", HASH, HASH, HASH, 1_000);
        assertThrows(IllegalArgumentException.class,
                () -> ServerSetupTransactionAuditor.terminalRecord(pending, 2_000));
    }

    @Test
    void terminalRecordCarriesTransactionAndBackupEvidence() {
        var record = ServerSetupTransactionAuditor.terminalRecord(
                state(ServerSetupTransactionCoordinator.Phase.RECOVERY_FAILED), 7_000);
        assertEquals("owner-uuid", record.ownerId());
        assertEquals("config.yml.backup", record.backupFileName());
        assertTrue(record.detail().contains("phase=RECOVERY_FAILED"));
        assertTrue(record.detail().contains("backupSha256=" + BACKUP_HASH));
    }

    @Test
    void appendsTerminalEventsToAuditStore() throws Exception {
        var store = new ServerSetupAuditStore(directory.resolve("audit.bin"));
        var applied = state(ServerSetupTransactionCoordinator.Phase.VERIFIED);
        var recoveryFailed = state(ServerSetupTransactionCoordinator.Phase.RECOVERY_FAILED);

        ServerSetupTransactionAuditor.appendTerminal(store, applied, 7_000);
        ServerSetupTransactionAuditor.appendTerminal(store, recoveryFailed, 8_000);

        var records = store.load();
        assertEquals(2, records.size());
        assertEquals(ServerSetupAuditStore.Outcome.APPLIED, records.get(0).outcome());
        assertEquals(ServerSetupAuditStore.Outcome.RECOVERY_FAILED, records.get(1).outcome());
    }
}
