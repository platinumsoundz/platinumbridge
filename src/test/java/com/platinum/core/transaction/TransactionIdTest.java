package com.platinum.core.transaction;

import org.junit.jupiter.api.Test;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class TransactionIdTest {
    @Test
    void randomAndDeterministicIdsAreNamespacedAndParseable() {
        TransactionId random = TransactionId.random("Marketplace");
        assertEquals("marketplace", random.namespace());
        assertEquals(random, TransactionId.parse(random.toString()));

        TransactionId first = TransactionId.deterministic("quest", "player:123:daily:2026-11-12");
        TransactionId retry = TransactionId.deterministic("QUEST", "player:123:daily:2026-11-12");
        assertEquals(first, retry);
        assertEquals(first, TransactionId.parse(first.toString()));
    }

    @Test
    void typedIdsPreserveExistingShopAndForgeWireFormats() {
        UUID orderId = UUID.fromString("00000000-0000-0000-0000-000000000042");
        assertEquals("shop:" + orderId, new TransactionId("shop", orderId.toString()).toString());
        TransactionId forge = TransactionId.random("forge");
        assertTrue(forge.toString().matches("forge:[0-9a-f-]{36}"));
    }

    @Test
    void namespaceSeparatesOtherwiseIdenticalStableSeeds() {
        assertNotEquals(
                TransactionId.deterministic("quest", "same-seed"),
                TransactionId.deterministic("economy", "same-seed"));
    }

    @Test
    void createsProfileSafeClaimMarker() {
        TransactionId id = TransactionId.deterministic("challenge", "player-id:daily-cycle");
        assertTrue(id.profileClaimKey().matches("[a-z0-9][a-z0-9._-]*"));
    }

    @Test
    void rejectsMalformedIdsAndUnstableEmptySeeds() {
        assertThrows(IllegalArgumentException.class, () -> new TransactionId("../bad", "value"));
        assertThrows(IllegalArgumentException.class, () -> new TransactionId("quest", "bad value"));
        assertThrows(IllegalArgumentException.class, () -> TransactionId.parse("missing-separator"));
        assertThrows(IllegalArgumentException.class, () -> TransactionId.deterministic("quest", " "));
    }
}
