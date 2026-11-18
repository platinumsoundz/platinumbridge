package com.platinum.menu;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TreasuryHistoryMenuRendererTest {

    @Test
    void snapshotPreservesOrderedHistoryAndReceiptEvidence() {
        var first = new TreasuryHistoryMenuRenderer.HistoryItem(
                "DEPOSIT", "25.00", "TOWN 12345678", "COMPLETED",
                "Receipt: FOUND", "txn-1");
        var second = new TreasuryHistoryMenuRenderer.HistoryItem(
                "WITHDRAWAL", "10.00", "NATION abcdef12", "COMPLETED",
                "Receipt: unsupported", "txn-2");
        var snapshot = new TreasuryHistoryMenuRenderer.Snapshot(List.of(first, second), 31);

        assertEquals(2, snapshot.entries().size());
        assertEquals("txn-1", snapshot.entries().get(0).transactionId());
        assertEquals("Receipt: unsupported", snapshot.entries().get(1).receiptLine());
        assertEquals(31, snapshot.backSlot());
    }

    @Test
    void snapshotDefensivelyCopiesEntriesAndLimitsDisplayCapacity() {
        var entries = new java.util.ArrayList<TreasuryHistoryMenuRenderer.HistoryItem>();
        entries.add(new TreasuryHistoryMenuRenderer.HistoryItem(
                "DEPOSIT", "1.00", "TOWN 12345678", "COMPLETED",
                "Receipt: not found", "txn"));
        var snapshot = new TreasuryHistoryMenuRenderer.Snapshot(entries, 31);
        entries.clear();

        assertEquals(1, snapshot.entries().size());
        assertThrows(UnsupportedOperationException.class, () -> snapshot.entries().clear());
        var tooMany = java.util.stream.IntStream.range(0, 18)
                .mapToObj(i -> new TreasuryHistoryMenuRenderer.HistoryItem(
                        "DEPOSIT", "1.00", "TOWN 12345678", "COMPLETED",
                        "Receipt: not found", "txn-" + i)).toList();
        assertThrows(IllegalArgumentException.class,
                () -> new TreasuryHistoryMenuRenderer.Snapshot(tooMany, 31));
    }

    @Test
    void historyItemsRequireCompleteDisplayEvidence() {
        assertThrows(IllegalArgumentException.class, () ->
                new TreasuryHistoryMenuRenderer.HistoryItem(
                        "DEPOSIT", "1.00", "", "COMPLETED", "Receipt: FOUND", "txn"));
        assertThrows(IllegalArgumentException.class, () ->
                new TreasuryHistoryMenuRenderer.HistoryItem(
                        "DEPOSIT", "1.00", "TOWN 12345678", "COMPLETED", "Receipt: FOUND", ""));
    }
}
