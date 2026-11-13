package com.platinum.core.adventure;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CompanionMarketplaceHistoryTest {
    @TempDir Path directory;

    @Test
    void historyIsOwnerScopedNewestFirstAndBounded() throws Exception {
        CompanionPurchaseJournal journal = new CompanionPurchaseJournal(directory.resolve("purchases.yml"));
        UUID owner = UUID.randomUUID();
        UUID otherOwner = UUID.randomUUID();
        CompanionPurchaseRecord older = record(owner, "wolf", 100L, 100L);
        CompanionPurchaseRecord newer = record(owner, "horse", 200L, 200L);
        CompanionPurchaseRecord privateRecord = record(otherOwner, "cat", 300L, 300L);
        journal.create(older);
        journal.create(newer);
        journal.create(privateRecord);
        CompanionMarketplaceService service = new CompanionMarketplaceService(journal, ignored -> { });

        var history = service.history(owner, 1);

        assertEquals(1, history.size());
        assertEquals(newer.purchaseId(), history.getFirst().purchaseId());
        assertThrows(IllegalArgumentException.class, () -> service.history(owner, 22));
    }

    private static CompanionPurchaseRecord record(UUID owner, String catalogueId,
                                                   long timestamp, long price) {
        UUID id = UUID.randomUUID();
        return new CompanionPurchaseRecord(id, owner, catalogueId, price, "platinum",
                "companionbuy:" + id, "companionrefund:" + id,
                CompanionPurchaseRecord.Status.PREPARED, timestamp);
    }
}
