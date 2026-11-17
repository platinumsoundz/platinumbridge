package com.platinum.manager;

import org.junit.jupiter.api.Test;
import com.platinum.core.transaction.TransactionId;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class RewardTransactionLedgerTest {

    @TempDir
    Path temporaryDirectory;

    private RewardTransactionLedger ledger() {
        return new RewardTransactionLedger(temporaryDirectory, Logger.getLogger("reward-ledger-test"));
    }


    @Test
    void recoversFromSafeBackupButRejectsSymlinkedRewardLedgerPaths() throws IOException {
        RewardTransactionLedger first = ledger();
        assertEquals(RewardTransactionLedger.BeginResult.STARTED, first.begin("reward:first"));
        assertTrue(first.complete("reward:first"));
        assertEquals(RewardTransactionLedger.BeginResult.STARTED, first.begin("reward:second"));

        Path primary = temporaryDirectory.resolve("reward-transactions.yml");
        Path backup = temporaryDirectory.resolve("reward-transactions.yml.bak");
        Path outside = temporaryDirectory.resolve("outside.yml");
        Files.writeString(outside, "external target remains untouched");
        try {
            Files.delete(primary);
            Files.createSymbolicLink(primary, outside);
        } catch (UnsupportedOperationException | SecurityException | IOException unsupported) {
            Assumptions.assumeTrue(false, "Symbolic links are not supported in this test environment.");
            return;
        }

        RewardTransactionLedger recovered = ledger();
        assertTrue(recovered.isAvailable());
        assertEquals(RewardTransactionLedger.State.COMPLETED, recovered.state("reward:first"));
        assertEquals(RewardTransactionLedger.BeginResult.STARTED, recovered.begin("reward:third"));
        assertEquals("external target remains untouched", Files.readString(outside));

        Files.delete(backup);
        Files.createSymbolicLink(backup, outside);
        assertFalse(ledger().isAvailable());
    }

    @Test
    void refusesRewardLedgerInsideSymlinkedParentDirectory() throws Exception {
        Path real = temporaryDirectory.resolve("real-rewards");
        Files.createDirectory(real);
        Path linked = temporaryDirectory.resolve("linked-rewards");
        try {
            Files.createSymbolicLink(linked, real.getFileName());
        } catch (UnsupportedOperationException | SecurityException | IOException unsupported) {
            Assumptions.assumeTrue(false, "Symbolic links are not supported in this test environment.");
            return;
        }
        RewardTransactionLedger unsafe = new RewardTransactionLedger(linked,
                Logger.getLogger("reward-ledger-test"));
        assertFalse(unsafe.isAvailable());
        assertEquals(RewardTransactionLedger.BeginResult.UNAVAILABLE, unsafe.begin("reward:blocked"));
        assertFalse(Files.exists(real.resolve("reward-transactions.yml")));
    }

    @Test
    void persistsTransactionStatesAndPreventsDuplicateBeginAfterReload() {
        String id = "platinum:quest:player:intro";
        assertEquals(RewardTransactionLedger.BeginResult.STARTED, ledger().begin(id));
        assertTrue(ledger().complete(id));

        RewardTransactionLedger restored = ledger();
        assertEquals(RewardTransactionLedger.State.COMPLETED, restored.state(id));
        assertEquals(RewardTransactionLedger.BeginResult.ALREADY_EXISTS, restored.begin(id));
    }

    @Test
    void recoversFromBackupWithoutAutomaticallyReplayingAnUncertainTransaction() throws IOException {
        String id = "platinum:mob-kill:player:entity";
        RewardTransactionLedger first = ledger();
        assertEquals(RewardTransactionLedger.BeginResult.STARTED, first.begin(id));
        assertTrue(first.complete(id));

        Path primary = temporaryDirectory.resolve("reward-transactions.yml");
        Files.writeString(primary, "broken: [yaml");
        RewardTransactionLedger recovered = ledger();

        assertEquals(RewardTransactionLedger.State.STARTED, recovered.state(id));
        assertEquals(RewardTransactionLedger.BeginResult.ALREADY_EXISTS, recovered.begin(id));
    }

    @Test
    void preservesGoodBackupWhenReplacingDamagedRewardLedger() throws IOException {
        String firstId = "platinum:quest:player:first";
        String secondId = "platinum:quest:player:second";
        RewardTransactionLedger first = ledger();
        assertEquals(RewardTransactionLedger.BeginResult.STARTED, first.begin(firstId));
        assertTrue(first.complete(firstId));

        Path primary = temporaryDirectory.resolve("reward-transactions.yml");
        Path backup = temporaryDirectory.resolve("reward-transactions.yml.bak");
        Files.writeString(primary, "broken: [yaml");
        RewardTransactionLedger recovered = ledger();
        assertEquals(RewardTransactionLedger.State.STARTED, recovered.state(firstId));
        assertEquals(RewardTransactionLedger.BeginResult.STARTED, recovered.begin(secondId));
        try (var files = Files.list(temporaryDirectory)) {
            assertTrue(files.anyMatch(path -> path.getFileName().toString()
                    .startsWith("reward-transactions.yml.corrupt-")));
        }

        assertTrue(RewardTransactionLedger.isValidLedgerFile(backup));
        RewardTransactionLedger restored = ledger();
        assertEquals(RewardTransactionLedger.State.STARTED, restored.state(firstId));
        assertEquals(RewardTransactionLedger.State.STARTED, restored.state(secondId));
    }

    @Test
    void validatesCanonicalTransactionKeysAndKnownStates() throws IOException {
        String id = "platinum:mob-kill:player:entity";
        String key = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(id.getBytes(StandardCharsets.UTF_8));
        Path valid = temporaryDirectory.resolve("valid.yml");
        Files.writeString(valid, key + ": COMPLETED\n");
        assertTrue(RewardTransactionLedger.isValidLedgerFile(valid));

        Path invalidState = temporaryDirectory.resolve("invalid-state.yml");
        Files.writeString(invalidState, key + ": UNKNOWN\n");
        assertFalse(RewardTransactionLedger.isValidLedgerFile(invalidState));

        Path invalidKey = temporaryDirectory.resolve("invalid-key.yml");
        Files.writeString(invalidKey, "not-a-canonical-key: STARTED\n");
        assertFalse(RewardTransactionLedger.isValidLedgerFile(invalidKey));
    }

    @Test
    void rejectsMalformedLedgerYaml() throws IOException {
        Path damaged = temporaryDirectory.resolve("damaged.yml");
        Files.writeString(damaged, "unterminated: [");
        assertFalse(RewardTransactionLedger.isValidLedgerFile(damaged));
    }
    @Test
    void typedTransactionIdsUseTheSameDurableAtMostOnceGate() {
        TransactionId id = TransactionId.deterministic("quest", "player:abc:quest:opening");
        RewardTransactionLedger ledger = ledger();
        assertEquals(RewardTransactionLedger.BeginResult.STARTED, ledger.begin(id));
        assertTrue(ledger.complete(id));
        RewardTransactionLedger restored = ledger();
        assertEquals(RewardTransactionLedger.State.COMPLETED, restored.state(id));
        assertEquals(RewardTransactionLedger.BeginResult.ALREADY_EXISTS, restored.begin(id));
    }

    @Test
    void failedTransactionsRemainAtMostOnceAndRequireManualReconciliation() {
        String id = "platinum:quest:player:partial";
        RewardTransactionLedger ledger = ledger();
        assertEquals(RewardTransactionLedger.BeginResult.STARTED, ledger.begin(id));
        assertTrue(ledger.fail(id));

        RewardTransactionLedger restored = ledger();
        assertEquals(RewardTransactionLedger.State.FAILED, restored.state(id));
        assertEquals(RewardTransactionLedger.BeginResult.ALREADY_EXISTS, restored.begin(id));
    }


    @Test
    void rejectsSymlinkedRewardLedgerBackupTemporaryPath() throws Exception {
        Path outside = temporaryDirectory.resolve("outside.yml");
        Path backupTemporary = temporaryDirectory.resolve("reward-transactions.yml.bak.tmp");
        Files.writeString(outside, "external target remains untouched");
        try {
            Files.createSymbolicLink(backupTemporary, outside.getFileName());
        } catch (UnsupportedOperationException | SecurityException | IOException unsupported) {
            Assumptions.assumeTrue(false, "Symbolic links are not supported in this test environment.");
            return;
        }

        RewardTransactionLedger unsafe = ledger();
        assertFalse(unsafe.isAvailable());
        assertEquals(RewardTransactionLedger.BeginResult.UNAVAILABLE, unsafe.begin("reward:blocked"));
        assertEquals("external target remains untouched", Files.readString(outside));
    }


    @Test
    void rejectsSymlinkedRewardLedgerPrimaryTemporaryPath() throws Exception {
        Path outside = temporaryDirectory.resolve("outside-primary.tmp");
        Path temporary = temporaryDirectory.resolve("reward-transactions.yml.tmp");
        Files.writeString(outside, "external target remains untouched");
        try {
            Files.createSymbolicLink(temporary, outside.getFileName());
        } catch (UnsupportedOperationException | SecurityException | IOException unsupported) {
            Assumptions.assumeTrue(false, "Symbolic links are not supported in this test environment.");
            return;
        }

        RewardTransactionLedger unsafe = ledger();
        assertFalse(unsafe.isAvailable());
        assertEquals(RewardTransactionLedger.BeginResult.UNAVAILABLE, unsafe.begin("reward:blocked"));
        assertEquals("external target remains untouched", Files.readString(outside));
    }

}
