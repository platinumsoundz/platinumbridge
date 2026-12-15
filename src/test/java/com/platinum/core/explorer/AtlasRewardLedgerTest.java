package com.platinum.core.explorer;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class AtlasRewardLedgerTest {
    @TempDir Path temporary;

    @Test
    void refusesUnexpectedYamlStructureWithoutOverwritingIt() throws Exception {
        Path directory = temporary.resolve("atlas");
        java.nio.file.Files.createDirectories(directory);
        Path file = directory.resolve("rewards.yml");
        String original = "other-root: preserve-me\n";
        java.nio.file.Files.writeString(file, original);
        AtlasRewardLedger ledger = new AtlasRewardLedger(temporary, Logger.getLogger("AtlasRewardLedgerTest"));

        assertThrows(java.io.IOException.class, ledger::load);
        assertEquals(original, java.nio.file.Files.readString(file));
    }

    @Test
    void awardsOnceAndKeepsWorldProfilesSeparate() throws Exception {
        UUID player = UUID.randomUUID();
        AtlasRewardLedger ledger = new AtlasRewardLedger(temporary, Logger.getLogger("AtlasRewardLedgerTest"));

        assertEquals(AtlasRewardLedger.ClaimResult.AWARDED,
                ledger.claim("platinum", "platinum", player, "ruins", 3));
        assertEquals(AtlasRewardLedger.ClaimResult.ALREADY_CLAIMED,
                ledger.claim("PLATINUM", "PLATINUM", player, "RUINS", 3));
        assertEquals(3L, ledger.balance("platinum", "platinum", player));
        assertEquals(0L, ledger.balance("legacy", "legacy", player));
        assertEquals(0L, ledger.balance("platinum", "legacy", player));
    }

    @Test
    void restoresClaimsAfterRestartAndDoesNotAwardTwice() throws Exception {
        UUID player = UUID.randomUUID();
        AtlasRewardLedger first = new AtlasRewardLedger(temporary, Logger.getLogger("AtlasRewardLedgerTest"));
        first.claim("platinum", "platinum", player, "village", 2);

        AtlasRewardLedger restarted = new AtlasRewardLedger(temporary, Logger.getLogger("AtlasRewardLedgerTest"));
        restarted.load();
        assertEquals(2L, restarted.balance("platinum", "platinum", player));
        assertEquals(AtlasRewardLedger.ClaimResult.ALREADY_CLAIMED,
                restarted.claim("platinum", "platinum", player, "village", 2));
    }

    @Test
    void rejectsInvalidPointAmounts() {
        assertThrows(IllegalArgumentException.class, () ->
                new AtlasRewardLedger.Claim("world", "profile", UUID.randomUUID(),
                        "landmark", 0, java.time.Instant.EPOCH));
    }
}
