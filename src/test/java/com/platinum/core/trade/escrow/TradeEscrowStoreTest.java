package com.platinum.core.trade.escrow;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Authored tests for the trade-escrow file store. Pure Java; evidence
 * level implemented (unverified) until run on a Java 25 host.
 */
class TradeEscrowStoreTest {

    private static final String HASH_A = "a".repeat(64);
    private static final String HASH_B = "b".repeat(64);
    private static final UUID TRADE = UUID.fromString("00000000-0000-4000-8000-000000000031");
    private static final UUID PLAYER_A = UUID.fromString("00000000-0000-4000-8000-000000000032");
    private static final UUID PLAYER_B = UUID.fromString("00000000-0000-4000-8000-000000000033");

    @TempDir
    Path dir;

    private Path file() {
        return dir.resolve("escrows.txt");
    }

    private static TradeEscrowRecord open() {
        return TradeEscrowRecord.open(TRADE, PLAYER_A, PLAYER_B, HASH_A, 3, HASH_B, 2, 1_000L);
    }

    private static TradeEscrowRecord committing() {
        TradeEscrowRecord record = TradeEscrowRules.confirm(open(), TradeEscrowRules.Side.A, 1L, 1_100L);
        record = TradeEscrowRules.confirm(record, TradeEscrowRules.Side.B, 1L, 1_200L);
        return TradeEscrowRules.beginCommit(record, 36, 36, 1_300L);
    }

    @Test
    void insertPersistsAcrossRestartAndRetryIsIdempotent() throws IOException {
        TradeEscrowStore store = new TradeEscrowStore(file());
        assertEquals(TradeEscrowStore.WriteResult.APPLIED, store.insert(open()));
        assertEquals(TradeEscrowStore.WriteResult.IDEMPOTENT_RETRY, store.insert(open()));
        TradeEscrowRecord different = TradeEscrowRecord.open(
                TRADE, PLAYER_A, PLAYER_B, HASH_B, 1, HASH_A, 1, 1_000L);
        assertEquals(TradeEscrowStore.WriteResult.CONFLICT_REJECT, store.insert(different));
        TradeEscrowStore reopened = new TradeEscrowStore(file());
        assertEquals(1, reopened.size());
        assertEquals(open(), reopened.find(TRADE).orElseThrow());
        assertFalse(reopened.recoveredFromBackup());
        assertEquals(1, reopened.openForPlayer(PLAYER_A).size());
        assertEquals(0, reopened.openForPlayer(UUID.randomUUID()).size());
    }

    @Test
    void insertRejectsNonOpenAndFullStoreFailsClosed() throws IOException {
        TradeEscrowStore store = new TradeEscrowStore(file(), 1);
        assertEquals(TradeEscrowStore.WriteResult.CONFLICT_REJECT, store.insert(committing()));
        assertEquals(0, store.size());
        assertEquals(TradeEscrowStore.WriteResult.APPLIED, store.insert(open()));
        TradeEscrowRecord second = TradeEscrowRecord.open(UUID.randomUUID(),
                PLAYER_A, PLAYER_B, HASH_A, 1, HASH_B, 1, 2_000L);
        assertThrows(IllegalStateException.class, () -> store.insert(second));
        assertEquals(1, new TradeEscrowStore(file()).size());
    }

    @Test
    void updateFollowsLifecycleAndTerminalIsImmutable() throws IOException {
        TradeEscrowStore store = new TradeEscrowStore(file());
        store.insert(open());
        assertEquals(TradeEscrowStore.WriteResult.NOT_FOUND, store.update(
                TradeEscrowRecord.open(UUID.randomUUID(), PLAYER_A, PLAYER_B, HASH_A, 1, HASH_B, 1, 1_000L)));
        // OPEN -> COMMITTED directly rewrites history: rejected.
        TradeEscrowRecord committed = TradeEscrowRules.recordDelivery(
                TradeEscrowRules.recordDelivery(committing(), TradeEscrowRules.Side.A, 1_400L),
                TradeEscrowRules.Side.B, 1_500L);
        assertEquals(TradeEscrowStore.WriteResult.CONFLICT_REJECT, store.update(committed));
        assertEquals(TradeEscrowStore.WriteResult.APPLIED, store.update(committing()));
        TradeEscrowRecord oneDelivered = TradeEscrowRules.recordDelivery(
                committing(), TradeEscrowRules.Side.A, 1_400L);
        assertEquals(TradeEscrowStore.WriteResult.APPLIED, store.update(oneDelivered));
        // Un-recording delivery evidence is rejected.
        assertEquals(TradeEscrowStore.WriteResult.CONFLICT_REJECT, store.update(committing()));
        assertEquals(TradeEscrowStore.WriteResult.APPLIED, store.update(committed));
        assertEquals(TradeEscrowStore.WriteResult.IDEMPOTENT_RETRY, store.update(committed));
        // flagForReview on a terminal record returns it unchanged: idempotent.
        assertEquals(TradeEscrowStore.WriteResult.IDEMPOTENT_RETRY,
                store.update(TradeEscrowRules.flagForReview(committed, 1_600L)));
        assertEquals(committed, new TradeEscrowStore(file()).find(TRADE).orElseThrow());
    }

    @Test
    void updateRejectsBackwardsVersionTimeAndIdentityChange() throws IOException {
        TradeEscrowStore store = new TradeEscrowStore(file());
        store.insert(open());
        TradeEscrowRecord changed = TradeEscrowRules.offerChanged(
                open(), TradeEscrowRules.Side.A, HASH_B, 4, 1_100L);
        assertEquals(TradeEscrowStore.WriteResult.APPLIED, store.update(changed));
        // Back to version 1 / earlier clock: rejected even though OPEN.
        assertEquals(TradeEscrowStore.WriteResult.CONFLICT_REJECT, store.update(open()));
        TradeEscrowRecord otherPlayer = new TradeEscrowRecord(TRADE, PLAYER_A, UUID.randomUUID(),
                2L, HASH_B, 4, HASH_B, 2, 0L, 0L, 0L, TradeEscrowState.OPEN,
                false, false, false, false, 1_000L, 1_200L);
        assertEquals(TradeEscrowStore.WriteResult.CONFLICT_REJECT, store.update(otherPlayer));
    }

    @Test
    void corruptPrimaryRecoversFromBackupBothCorruptThrows() throws IOException {
        TradeEscrowStore store = new TradeEscrowStore(file());
        store.insert(open());
        store.update(committing()); // .bak now holds the OPEN record
        Files.writeString(file(), "garbage\n", StandardCharsets.UTF_8);
        TradeEscrowStore recovered = new TradeEscrowStore(file());
        assertTrue(recovered.recoveredFromBackup());
        assertEquals(open(), recovered.find(TRADE).orElseThrow());
        Files.writeString(dir.resolve("escrows.txt.bak"), "garbage\n", StandardCharsets.UTF_8);
        assertThrows(IOException.class, () -> new TradeEscrowStore(file()));
    }

    @Test
    void reconcileFlagsAmbiguousCommittingForReviewPersistently() throws IOException {
        TradeEscrowStore store = new TradeEscrowStore(file());
        store.insert(open());
        Map<UUID, TradeEscrowRules.RecoveryAction> openActions = store.reconcileAll(2_000L);
        assertEquals(TradeEscrowRules.RecoveryAction.RETURN_ESCROW_TO_OWNERS, openActions.get(TRADE));
        assertEquals(TradeEscrowState.OPEN, store.find(TRADE).orElseThrow().state());
        store.update(committing());
        Map<UUID, TradeEscrowRules.RecoveryAction> actions = store.reconcileAll(2_100L);
        assertEquals(TradeEscrowRules.RecoveryAction.REVIEW_REQUIRED, actions.get(TRADE));
        TradeEscrowStore reopened = new TradeEscrowStore(file());
        assertEquals(TradeEscrowState.REVIEW_REQUIRED, reopened.find(TRADE).orElseThrow().state());
        assertEquals(0, reopened.openForPlayer(PLAYER_A).size());
    }
}
