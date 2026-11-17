package com.platinum.core.forge;

import com.platinum.core.transaction.TransactionId;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ForgeTransactionIdentityTest {
    @Test
    void refundIdentityIsDeterministicAndNamespacedFromOriginalOperation() {
        TransactionId original = TransactionId.deterministic("forge", "player:upgrade:one");
        TransactionId first = ForgeTransactionService.refundTransactionId(original);
        TransactionId retry = ForgeTransactionService.refundTransactionId(original);

        assertEquals(first, retry);
        assertEquals("forge-refund", first.namespace());
        assertNotEquals(original, first);
    }

    @Test
    void differentForgeOperationsCannotShareRefundIdentity() {
        TransactionId first = TransactionId.deterministic("forge", "player:upgrade:first");
        TransactionId second = TransactionId.deterministic("forge", "player:upgrade:second");

        assertNotEquals(ForgeTransactionService.refundTransactionId(first),
                ForgeTransactionService.refundTransactionId(second));
    }
}
