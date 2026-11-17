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
        Path dataFolder = directory.resolve("journal-one");
        Path file = dataFolder.resolve("adventure/companion-purchases.yml");
        CompanionPurchaseRecord initial = record();
        CompanionPurchaseJournal journal = new CompanionPurchaseJournal(dataFolder);
        journal.create(initial);
        journal.transition(initial.purchaseId(), CompanionPurchaseRecord.Status.DEBITED, 101L);

        CompanionPurchaseJournal reloaded = new CompanionPurchaseJournal(dataFolder);
        assertEquals(CompanionPurchaseRecord.Status.DEBITED,
                reloaded.find(initial.purchaseId()).orElseThrow().status());
        assertEquals(1, reloaded.unresolved().size());
    }

    @Test
    void rejectsDuplicatePurchaseIdsAndIllegalTransitions() throws Exception {
        CompanionPurchaseJournal journal = new CompanionPurchaseJournal(directory.resolve("journal-two"));
        CompanionPurchaseRecord initial = record();
        journal.create(initial);

        assertThrows(IllegalArgumentException.class, () -> journal.create(initial));
        assertThrows(IllegalStateException.class, () -> journal.transition(
                initial.purchaseId(), CompanionPurchaseRecord.Status.GRANTED, 101L));
    }

    @Test
    void restoresValidatedBackupWhenPrimaryIsMalformedAndPreservesBothInputs() throws Exception {
        Path dataFolder = directory.resolve("journal-recovery");
        Path file = dataFolder.resolve("adventure/companion-purchases.yml");
        Path backup = file.resolveSibling(file.getFileName() + ".bak");
        CompanionPurchaseRecord initial = record();
        CompanionPurchaseJournal journal = new CompanionPurchaseJournal(dataFolder);
        journal.create(initial);
        byte[] validBackup = java.nio.file.Files.readAllBytes(file);
        byte[] corruptPrimary = "schema: [broken".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        java.nio.file.Files.write(backup, validBackup);
        java.nio.file.Files.write(file, corruptPrimary);

        CompanionPurchaseJournal recovered = new CompanionPurchaseJournal(dataFolder);

        assertEquals(initial, recovered.find(initial.purchaseId()).orElseThrow());
        assertArrayEquals(validBackup, java.nio.file.Files.readAllBytes(backup));
        assertFalse(java.util.Arrays.equals(corruptPrimary, java.nio.file.Files.readAllBytes(file)));
    }

    @Test
    void rejectsMalformedUtf8WithoutMutatingThePrimary() throws Exception {
        Path dataFolder = directory.resolve("journal-malformed");
        Path file = dataFolder.resolve("adventure/companion-purchases.yml");
        java.nio.file.Files.createDirectories(file.getParent());
        byte[] malformed = new byte[] { 's', 'c', 'h', 'e', 'm', 'a', ':', ' ', '1', (byte) 0xC3 };
        java.nio.file.Files.write(file, malformed);

        assertThrows(java.io.IOException.class, () -> new CompanionPurchaseJournal(dataFolder));
        assertArrayEquals(malformed, java.nio.file.Files.readAllBytes(file));
    }

    @Test
    void removesStaleHardLinkedTempWithoutTruncatingItsExternalTarget() throws Exception {
        Path dataFolder = directory.resolve("journal-hardlink");
        Path file = dataFolder.resolve("adventure/companion-purchases.yml");
        CompanionPurchaseJournal journal = new CompanionPurchaseJournal(dataFolder);
        Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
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
