package com.platinum.core.adventure;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CompanionPurchaseJournalTest {
    @TempDir Path directory;

    private CompanionPurchaseRecord record() {
        UUID id = UUID.randomUUID();
        return new CompanionPurchaseRecord(id, UUID.randomUUID(), "wolf", 250L, "platinum",
                "companionbuy:" + id, "companionrefund:" + id,
                CompanionPurchaseRecord.Status.PREPARED, 100L);
    }

    @Test
    void persistsStateBeforeExposingTransitions() throws Exception {
        Path file = directory.resolve("purchases.yml");
        CompanionPurchaseRecord initial = record();
        CompanionPurchaseJournal journal = new CompanionPurchaseJournal(file);
        journal.create(initial);
        journal.transition(initial.purchaseId(), CompanionPurchaseRecord.Status.DEBITED, 101L);

        CompanionPurchaseJournal reloaded = new CompanionPurchaseJournal(file);
        assertEquals(CompanionPurchaseRecord.Status.DEBITED,
                reloaded.find(initial.purchaseId()).orElseThrow().status());
        assertEquals(1, reloaded.unresolved().size());
    }

    @Test
    void rejectsDuplicatePurchaseIdsAndIllegalTransitions() throws Exception {
        CompanionPurchaseJournal journal = new CompanionPurchaseJournal(directory.resolve("purchases.yml"));
        CompanionPurchaseRecord initial = record();
        journal.create(initial);

        assertThrows(IllegalArgumentException.class, () -> journal.create(initial));
        assertThrows(IllegalStateException.class, () -> journal.transition(
                initial.purchaseId(), CompanionPurchaseRecord.Status.GRANTED, 101L));
    }
}
