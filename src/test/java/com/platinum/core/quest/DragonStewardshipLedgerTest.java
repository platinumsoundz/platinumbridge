package com.platinum.core.quest;

import com.platinum.test.MockBukkitExtension;
import org.bukkit.Bukkit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.extension.ExtendWith;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockBukkitExtension.class)
class DragonStewardshipLedgerTest {
    @TempDir Path temporaryDirectory;

    private DragonStewardshipLedger ledger(Path file) {
        return new DragonStewardshipLedger(file, Logger.getLogger("DragonStewardshipLedgerTest"));
    }

    @Test
    void firstAndRepeatDefeatsAreWorldScopedAndPersisted() {
        Path file = temporaryDirectory.resolve("dragon").resolve("stewardship.yml");
        UUID world = UUID.randomUUID();
        UUID entityOne = UUID.randomUUID();
        UUID entityTwo = UUID.randomUUID();
        UUID player = UUID.randomUUID();
        var first = ledger(file);

        assertEquals(DragonStewardshipLedger.Outcome.FIRST_DEFEAT,
                first.recordDefeat(world, entityOne, 100L, Map.of(player, 25.0D)));
        assertEquals(DragonStewardshipLedger.Outcome.REPEAT_DEFEAT,
                first.recordDefeat(world, entityTwo, 200L, Map.of(player, 10.0D)));

        var reopened = ledger(file);
        var snapshot = reopened.world(world);
        assertNotNull(snapshot);
        assertEquals(100L, snapshot.firstDefeatAt());
        assertEquals(entityOne, snapshot.firstEntityId());
        assertEquals(2L, snapshot.totalDefeats());
        assertEquals(200L, snapshot.lastDefeatAt());
        assertEquals(25.0D, snapshot.firstContributors().get(player));
    }

    @Test
    void entityReceiptPreventsDuplicateCountingAfterRestart() {
        Path file = temporaryDirectory.resolve("dragon").resolve("stewardship.yml");
        UUID world = UUID.randomUUID();
        UUID entity = UUID.randomUUID();
        var first = ledger(file);
        assertEquals(DragonStewardshipLedger.Outcome.FIRST_DEFEAT,
                first.recordDefeat(world, entity, 100L, Map.of()));

        var reopened = ledger(file);
        assertEquals(DragonStewardshipLedger.Outcome.DUPLICATE,
                reopened.recordDefeat(world, entity, 200L, Map.of()));
        assertEquals(1L, reopened.world(world).totalDefeats());
    }

    @Test
    void differentWorldsHaveIndependentFirstDefeats() {
        Path file = temporaryDirectory.resolve("dragon").resolve("stewardship.yml");
        var ledger = ledger(file);
        UUID firstWorld = UUID.randomUUID();
        UUID secondWorld = UUID.randomUUID();
        assertEquals(DragonStewardshipLedger.Outcome.FIRST_DEFEAT,
                ledger.recordDefeat(firstWorld, UUID.randomUUID(), 100L, Map.of()));
        assertEquals(DragonStewardshipLedger.Outcome.FIRST_DEFEAT,
                ledger.recordDefeat(secondWorld, UUID.randomUUID(), 110L, Map.of()));
        assertEquals(1L, ledger.world(firstWorld).totalDefeats());
        assertEquals(1L, ledger.world(secondWorld).totalDefeats());
    }

    @Test
    void invalidContributionAndTimestampInputsAreRejectedWithoutMutation() {
        Path file = temporaryDirectory.resolve("dragon").resolve("stewardship.yml");
        var ledger = ledger(file);
        UUID world = UUID.randomUUID();
        UUID entity = UUID.randomUUID();
        UUID player = UUID.randomUUID();
        assertEquals(DragonStewardshipLedger.Outcome.UNAVAILABLE,
                ledger.recordDefeat(world, entity, -1L, Map.of()));
        assertEquals(DragonStewardshipLedger.Outcome.UNAVAILABLE,
                ledger.recordDefeat(world, entity, 1L, Map.of(player, Double.POSITIVE_INFINITY)));
        assertNull(ledger.world(world));
    }

    @Test
    void corruptLedgerFailsClosedAndPreservesOriginalFile() throws Exception {
        Path file = temporaryDirectory.resolve("dragon").resolve("stewardship.yml");
        Files.createDirectories(file.getParent());
        Files.writeString(file, "worlds: [");
        var ledger = ledger(file);
        assertFalse(ledger.available());
        assertEquals(DragonStewardshipLedger.Outcome.UNAVAILABLE,
                ledger.recordDefeat(UUID.randomUUID(), UUID.randomUUID(), 1L, Map.of()));
        assertEquals("worlds: [", Files.readString(file));
    }
}
