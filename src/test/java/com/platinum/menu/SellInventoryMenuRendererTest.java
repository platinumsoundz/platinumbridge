package com.platinum.menu;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class SellInventoryMenuRendererTest {
    @Test
    void acceptsExpectedSellBasketSlots() {
        var snapshot = new SellInventoryMenuRenderer.Snapshot(9, 44, 4, 45, 49, 53);
        assertEquals(9, snapshot.firstItemSlot());
        assertEquals(44, snapshot.lastItemSlot());
    }

    @Test
    void rejectsInvalidSlotsAndNegativeQuotes() {
        assertThrows(IllegalArgumentException.class,
                () -> new SellInventoryMenuRenderer.Snapshot(44, 9, 4, 45, 49, 53));
        assertThrows(IllegalArgumentException.class,
                () -> new SellInventoryMenuRenderer.Snapshot(9, 54, 4, 45, 49, 53));
        assertThrows(IllegalArgumentException.class,
                () -> new SellInventoryMenuRenderer.Quote(new BigDecimal("-1"), 0, 0, false));
        assertThrows(IllegalArgumentException.class,
                () -> new SellInventoryMenuRenderer.Quote(BigDecimal.ZERO, -1, 0, false));
    }

    @Test
    void quoteSnapshotPreservesCalculatedValues() {
        var quote = new SellInventoryMenuRenderer.Quote(new BigDecimal("12.50"), 4, 2, false);
        assertEquals("12.50", quote.total().toPlainString());
        assertEquals(4, quote.eligibleItems());
        assertEquals(2, quote.unsellableItems());
    }
}
