package com.platinum.manager;

import org.junit.jupiter.api.Test;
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
    void failedTransactionsRemainAtMostOnceAndRequireManualReconciliation() {
        String id = "platinum:quest:player:partial";
        RewardTransactionLedger ledger = ledger();
        assertEquals(RewardTransactionLedger.BeginResult.STARTED, ledger.begin(id));
        assertTrue(ledger.fail(id));

        RewardTransactionLedger restored = ledger();
        assertEquals(RewardTransactionLedger.State.FAILED, restored.state(id));
        assertEquals(RewardTransactionLedger.BeginResult.ALREADY_EXISTS, restored.begin(id));
    }

}
