package com.platinum.core.quest;

import com.platinum.test.MockBukkitExtension;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockBukkitExtension.class)
class WitherStewardshipLedgerTest {
    @TempDir Path temporaryDirectory;

    @Test
    void firstAndRepeatWitherDefeatsPersistIndependentlyByWorld() {
        Path file = temporaryDirectory.resolve("wither").resolve("stewardship.yml");
        UUID world = UUID.randomUUID();
        UUID firstEntity = UUID.randomUUID();
        UUID secondEntity = UUID.randomUUID();
        UUID contributor = UUID.randomUUID();
        var ledger = new WitherStewardshipLedger(file, Logger.getLogger("WitherStewardshipLedgerTest"));

        assertEquals(BossStewardshipLedger.Outcome.FIRST_DEFEAT,
                ledger.recordDefeat(world, firstEntity, 100L, Map.of(contributor, 12.0D)));
        assertEquals(BossStewardshipLedger.Outcome.REPEAT_DEFEAT,
                ledger.recordDefeat(world, secondEntity, 200L, Map.of(contributor, 8.0D)));

        var reopened = new WitherStewardshipLedger(file, Logger.getLogger("WitherStewardshipLedgerTest"));
        var snapshot = reopened.world(world);
        assertNotNull(snapshot);
        assertEquals(firstEntity, snapshot.firstEntityId());
        assertEquals(2L, snapshot.totalDefeats());
        assertEquals(12.0D, snapshot.firstContributors().get(contributor), 0.0001D);
    }

    @Test
    void dragonAndWitherReceiptsRemainIndependentWhenEntityIdsMatch() {
        Path dragonFile = temporaryDirectory.resolve("dragon").resolve("stewardship.yml");
        Path witherFile = temporaryDirectory.resolve("wither").resolve("stewardship.yml");
        Logger logger = Logger.getLogger("BossStewardshipLedgerTest");
        UUID world = UUID.randomUUID();
        UUID entity = UUID.randomUUID();
        var dragon = new DragonStewardshipLedger(dragonFile, logger);
        var wither = new WitherStewardshipLedger(witherFile, logger);

        assertEquals(BossStewardshipLedger.Outcome.FIRST_DEFEAT,
                dragon.recordDefeat(world, entity, 100L, Map.of()));
        assertEquals(BossStewardshipLedger.Outcome.FIRST_DEFEAT,
                wither.recordDefeat(world, entity, 100L, Map.of()));
        assertEquals(1L, dragon.world(world).totalDefeats());
        assertEquals(1L, wither.world(world).totalDefeats());
    }
}
