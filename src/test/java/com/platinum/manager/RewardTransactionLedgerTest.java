package com.platinum.manager;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

class RewardTransactionLedgerTest {

    @TempDir
    Path temporaryDirectory;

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
}
