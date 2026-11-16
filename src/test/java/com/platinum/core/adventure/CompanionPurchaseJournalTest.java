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

    @Test
    void restoresValidatedBackupWhenPrimaryIsMalformedAndPreservesBothInputs() throws Exception {
        Path file = directory.resolve("purchases.yml");
        Path backup = directory.resolve("purchases.yml.bak");
        CompanionPurchaseRecord initial = record();
        CompanionPurchaseJournal journal = new CompanionPurchaseJournal(file);
        journal.create(initial);
        byte[] validBackup = java.nio.file.Files.readAllBytes(file);
        byte[] corruptPrimary = "schema: [broken".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        java.nio.file.Files.write(backup, validBackup);
        java.nio.file.Files.write(file, corruptPrimary);

        CompanionPurchaseJournal recovered = new CompanionPurchaseJournal(file);

        assertEquals(initial, recovered.find(initial.purchaseId()).orElseThrow());
        assertArrayEquals(validBackup, java.nio.file.Files.readAllBytes(backup));
        assertFalse(java.util.Arrays.equals(corruptPrimary, java.nio.file.Files.readAllBytes(file)));
    }

    @Test
    void rejectsMalformedUtf8WithoutMutatingThePrimary() throws Exception {
        Path file = directory.resolve("malformed-purchases.yml");
        byte[] malformed = new byte[] { 's', 'c', 'h', 'e', 'm', 'a', ':', ' ', '1', (byte) 0xC3 };
        java.nio.file.Files.write(file, malformed);

        assertThrows(java.io.IOException.class, () -> new CompanionPurchaseJournal(file));
        assertArrayEquals(malformed, java.nio.file.Files.readAllBytes(file));
    }

    @Test
    void removesStaleHardLinkedTempWithoutTruncatingItsExternalTarget() throws Exception {
        Path file = directory.resolve("hardlink-purchases.yml");
        CompanionPurchaseJournal journal = new CompanionPurchaseJournal(file);
        Path temporary = directory.resolve("hardlink-purchases.yml.tmp");
        Path outside = directory.resolve("outside-purchases.tmp");
        byte[] externalBytes = "external purchase data".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        java.nio.file.Files.write(outside, externalBytes);
        try {
            java.nio.file.Files.createLink(temporary, outside);
        } catch (UnsupportedOperationException | SecurityException | java.io.IOException unsupported) {
            org.junit.jupiter.api.Assumptions.assumeTrue(false, "Hard links are not supported in this test environment.");
            return;
        }

        journal.create(record());

        assertArrayEquals(externalBytes, java.nio.file.Files.readAllBytes(outside));
        assertTrue(java.nio.file.Files.isRegularFile(file));
    }



    @Test
    void testScopeKeepsCompanionPurchasesSeparateFromLiveAndOtherSessions() throws Exception {
        UUID sessionId = UUID.randomUUID();
        CompanionPurchaseJournal test = new CompanionPurchaseJournal(directory,
                com.platinum.core.setup.TestModeStorageScope.test(sessionId));
        CompanionPurchaseJournal live = new CompanionPurchaseJournal(directory,
                com.platinum.core.setup.TestModeStorageScope.live());
        CompanionPurchaseJournal other = new CompanionPurchaseJournal(directory,
                com.platinum.core.setup.TestModeStorageScope.test(UUID.randomUUID()));
        CompanionPurchaseRecord purchase = record();

        test.create(purchase);

        assertEquals(purchase, test.find(purchase.purchaseId()).orElseThrow());
        assertTrue(live.find(purchase.purchaseId()).isEmpty());
        assertTrue(other.find(purchase.purchaseId()).isEmpty());
        assertTrue(java.nio.file.Files.exists(directory.resolve("test-" + sessionId)
                .resolve("adventure").resolve("companion-purchases.yml")));
    }
}
