package com.platinum.core.tombstone;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class TombstoneTransactionJournalTest {
    @TempDir Path directory;

    @Test
    void refusesOperationsBeforeJournalIsLoaded() {
        TombstoneTransactionJournal journal = new TombstoneTransactionJournal(directory,
                Logger.getLogger("tombstone-journal-test"));
        assertThrows(IllegalStateException.class, journal::snapshot);
        assertThrows(IllegalStateException.class, journal::unresolved);
        assertThrows(IllegalStateException.class, () -> journal.begin(UUID.randomUUID(), UUID.randomUUID(),
                TombstoneTransaction.Kind.CREATE, 1_800_000_000_000L));
    }

    @Test
    void persistsAndReloadsUnresolvedTransaction() throws Exception {
        TombstoneTransactionJournal journal = new TombstoneTransactionJournal(directory, Logger.getLogger("tombstone-journal-test"));
        UUID tombstone = UUID.randomUUID();
        UUID owner = UUID.randomUUID();
        journal.load();
        TombstoneTransaction created = journal.begin(tombstone, owner,
                TombstoneTransaction.Kind.CREATE, 1_800_000_000_000L);
        journal.advance(created.transactionId(), TombstoneTransaction.Phase.DATA_COMMITTED,
                1_800_000_000_001L);

        TombstoneTransactionJournal restored = new TombstoneTransactionJournal(directory, Logger.getLogger("tombstone-journal-test"));
        restored.load();

        assertEquals(1, restored.unresolved().size());
        TombstoneTransaction recovered = restored.unresolved().get(created.transactionId());
        assertNotNull(recovered);
        assertEquals(TombstoneTransaction.Phase.DATA_COMMITTED, recovered.phase());
        assertEquals(tombstone, recovered.tombstoneId());
        assertEquals(owner, recovered.ownerId());
    }

    @Test
    void refusesDuplicateTransactionOfSameKindForTombstone() throws Exception {
        TombstoneTransactionJournal journal = new TombstoneTransactionJournal(directory, Logger.getLogger("tombstone-journal-test"));
        journal.load();
        UUID tombstone = UUID.randomUUID();
        UUID owner = UUID.randomUUID();
        journal.begin(tombstone, owner, TombstoneTransaction.Kind.CREATE, 1_800_000_000_000L);

        assertThrows(IllegalStateException.class,
                () -> journal.begin(tombstone, owner, TombstoneTransaction.Kind.CREATE, 1_800_000_000_001L));
    }
}
