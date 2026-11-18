package com.platinum.menu;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TradeRequestsMenuRendererTest {
    @Test
    void snapshotsCopyEntriesAndPreserveDirection() {
        var entries = new java.util.ArrayList<>(List.of(
                new TradeRequestsMenuRenderer.RequestEntry("Alex", 12)));
        var snapshot = new TradeRequestsMenuRenderer.Snapshot(true, 0, 1, entries);
        entries.clear();
        assertEquals(1, snapshot.entries().size());
        assertTrue(snapshot.incoming());
        assertEquals("Alex", snapshot.entries().get(0).playerName());
    }

    @Test
    void rejectsInvalidPagesAndEntries() {
        assertThrows(IllegalArgumentException.class,
                () -> new TradeRequestsMenuRenderer.Snapshot(false, -1, 0, List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> new TradeRequestsMenuRenderer.Snapshot(false, 1, 36,
                        List.of(new TradeRequestsMenuRenderer.RequestEntry("Alex", 1))));
        assertThrows(IllegalArgumentException.class,
                () -> new TradeRequestsMenuRenderer.RequestEntry(" ", 1));
        assertThrows(IllegalArgumentException.class,
                () -> new TradeRequestsMenuRenderer.RequestEntry("Alex", -1));
    }

    @Test
    void rejectsMoreThanOnePageOfEntries() {
        var entries = java.util.stream.IntStream.range(0, 37)
                .mapToObj(index -> new TradeRequestsMenuRenderer.RequestEntry("Player" + index, 0))
                .toList();
        assertThrows(IllegalArgumentException.class,
                () -> new TradeRequestsMenuRenderer.Snapshot(true, 0, 37, entries));
    }
}
