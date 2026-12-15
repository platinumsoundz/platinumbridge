package com.platinum.core.tombstone.recovery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Authored tests for the file-backed receipt store. Pure Java I/O:
 * no Paper/Bukkit runtime needed. Evidence level: implemented
 * (unverified) until run under the Gradle test task on Java 25.
 */
class RecoveryReceiptStoreTest {

    private static final String HASH = "b".repeat(64);
    private static final UUID OP = UUID.fromString("00000000-0000-4000-8000-000000000011");
    private static final UUID OP2 = UUID.fromString("00000000-0000-4000-8000-000000000012");
    private static final UUID TOMBSTONE = UUID.fromString("00000000-0000-4000-8000-000000000013");
    private static final UUID OWNER = UUID.fromString("00000000-0000-4000-8000-000000000014");
    private static final UUID STRANGER = UUID.fromString("00000000-0000-4000-8000-000000000015");

    @TempDir
    Path dir;

    private Path storeFile() {
        return dir.resolve("recovery-receipts.txt");
    }

    private static RecoveryMailboxReceipt pending(UUID op) {
        return RecoveryMailboxReceipt.pending(op, TOMBSTONE, OWNER, HASH, 64, 1_000L);
    }

    @Test
    void depositPersistsAndReloadsExactly() throws IOException {
        RecoveryReceiptStore store = new RecoveryReceiptStore(storeFile());
        assertEquals(RecoveryDeliveryRules.DepositDecision.ACCEPT_NEW, store.deposit(pending(OP)));
        assertEquals(RecoveryDeliveryRules.DepositDecision.IDEMPOTENT_RETRY,
                store.deposit(pending(OP)));
        RecoveryMailboxReceipt conflicting = RecoveryMailboxReceipt.pending(
                OP, TOMBSTONE, STRANGER, HASH, 64, 1_000L);
        assertEquals(RecoveryDeliveryRules.DepositDecision.CONFLICT_REJECT,
                store.deposit(conflicting));
        assertEquals(1, store.size());
        assertFalse(store.recoveredFromBackup());

        RecoveryReceiptStore reloaded = new RecoveryReceiptStore(storeFile());
        assertEquals(pending(OP), reloaded.find(OP).orElseThrow());
        assertEquals(1, reloaded.openForOwner(OWNER).size());
        assertTrue(reloaded.openForOwner(STRANGER).isEmpty());
    }

    @Test
    void transitionsAreOwnerOnlyAndNeverSkipDelivered() throws IOException {
        RecoveryReceiptStore store = new RecoveryReceiptStore(storeFile());
        store.deposit(pending(OP));
        assertEquals(RecoveryReceiptStore.TransitionResult.ILLEGAL_TRANSITION,
                store.transition(OP, OWNER, RecoveryDeliveryState.ACKNOWLEDGED, 2_000L));
        assertEquals(RecoveryReceiptStore.TransitionResult.NOT_OWNER,
                store.transition(OP, STRANGER, RecoveryDeliveryState.DELIVERED, 2_000L));
        assertEquals(RecoveryReceiptStore.TransitionResult.NOT_FOUND,
                store.transition(OP2, OWNER, RecoveryDeliveryState.DELIVERED, 2_000L));
        assertEquals(RecoveryReceiptStore.TransitionResult.APPLIED,
                store.transition(OP, OWNER, RecoveryDeliveryState.DELIVERED, 2_000L));
        assertEquals(RecoveryReceiptStore.TransitionResult.APPLIED,
                store.transition(OP, OWNER, RecoveryDeliveryState.ACKNOWLEDGED, 3_000L));
        // Terminal: nothing leaves ACKNOWLEDGED, even review flagging.
        assertEquals(RecoveryReceiptStore.TransitionResult.ILLEGAL_TRANSITION,
                store.flagForReview(OP, 4_000L));
        assertTrue(store.openForOwner(OWNER).isEmpty());
        assertEquals(RecoveryDeliveryState.ACKNOWLEDGED,
                new RecoveryReceiptStore(storeFile()).find(OP).orElseThrow().state());
    }

    @Test
    void reconcilePersistsReviewFlagForAmbiguousPendingOnly() throws IOException {
        RecoveryReceiptStore store = new RecoveryReceiptStore(storeFile());
        store.deposit(pending(OP));
        store.deposit(pending(OP2));
        Map<UUID, RecoveryDeliveryRules.RecoveryAction> actions =
                store.reconcileAll(Set.of(OP), 5_000L);
        assertEquals(RecoveryDeliveryRules.RecoveryAction.REVIEW_REQUIRED, actions.get(OP));
        assertEquals(RecoveryDeliveryRules.RecoveryAction.RETRY_DELIVERY, actions.get(OP2));
        // The flag survived a restart, so OP can never be auto-retried.
        RecoveryReceiptStore reloaded = new RecoveryReceiptStore(storeFile());
        assertEquals(RecoveryDeliveryState.REVIEW_REQUIRED,
                reloaded.find(OP).orElseThrow().state());
        assertEquals(RecoveryDeliveryState.PENDING, reloaded.find(OP2).orElseThrow().state());
    }

    @Test
    void corruptPrimaryRecoversFromBackupAndBothCorruptFailsClosed() throws IOException {
        RecoveryReceiptStore store = new RecoveryReceiptStore(storeFile());
        store.deposit(pending(OP));
        store.deposit(pending(OP2)); // second write leaves first state in .bak
        Files.writeString(storeFile(), "torn-write\n", StandardCharsets.UTF_8);

        RecoveryReceiptStore recovered = new RecoveryReceiptStore(storeFile());
        assertTrue(recovered.recoveredFromBackup());
        assertEquals(1, recovered.size());
        assertTrue(recovered.find(OP).isPresent());
        // Recovered store can write again without destroying the backup.
        assertEquals(RecoveryDeliveryRules.DepositDecision.ACCEPT_NEW,
                recovered.deposit(pending(OP2)));
        assertEquals(2, new RecoveryReceiptStore(storeFile()).size());

        Files.writeString(storeFile(), "torn\n", StandardCharsets.UTF_8);
        Files.writeString(dir.resolve("recovery-receipts.txt.bak"), "torn\n",
                StandardCharsets.UTF_8);
        assertThrows(IOException.class, () -> new RecoveryReceiptStore(storeFile()));
    }

    @Test
    void duplicateOperationIdsAndFullMailboxFailClosed() throws IOException {
        String record = RecoveryReceiptCodec.encode(pending(OP));
        Files.writeString(storeFile(), record + "\n" + record + "\n", StandardCharsets.UTF_8);
        assertThrows(IOException.class, () -> new RecoveryReceiptStore(storeFile()));

        Files.delete(storeFile());
        RecoveryReceiptStore tiny = new RecoveryReceiptStore(storeFile(), 1);
        tiny.deposit(pending(OP));
        assertThrows(IllegalStateException.class, () -> tiny.deposit(pending(OP2)));
        assertEquals(1, new RecoveryReceiptStore(storeFile()).size());
    }
}
