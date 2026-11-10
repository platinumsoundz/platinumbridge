package com.platinum.core.shop;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AutoSellSaleIdentityTest {
    @Test
    void sameChestSequenceAndContentsProduceSameTransactionId() {
        String first = AutoSellSaleIdentity.transactionId("world:1:64:2", 4, "0:IRON:12;");
        String retry = AutoSellSaleIdentity.transactionId("world:1:64:2", 4, "0:IRON:12;");
        assertEquals(first, retry);
    }

    @Test
    void differentContentsOrSequenceProduceDifferentTransactionIds() {
        String original = AutoSellSaleIdentity.transactionId("world:1:64:2", 4, "0:IRON:12;");
        assertNotEquals(original, AutoSellSaleIdentity.transactionId("world:1:64:2", 4, "0:IRON:11;"));
        assertNotEquals(original, AutoSellSaleIdentity.transactionId("world:1:64:2", 5, "0:IRON:12;"));
    }

    @Test
    void invalidIdentityIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> AutoSellSaleIdentity.transactionId("", 0, "0:IRON:1;"));
        assertThrows(IllegalArgumentException.class,
                () -> AutoSellSaleIdentity.transactionId("world:0:0:0", -1, "0:IRON:1;"));
    }
}
