package com.platinum.core.ui;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class UIRequestRulesTest {

    @Test
    void replacingAnOwnerUpdatesOnlyThatOwnersRequest() {
        var registry = new UIRequestRules.Registry();
        assertTrue(registry.put(new UIRequestRules.Request("movement", "old", "", 10, 500, 1), 2));
        assertTrue(registry.put(new UIRequestRules.Request("survival", "warning", "", 20, 500, 2), 2));
        assertTrue(registry.put(new UIRequestRules.Request("movement", "new", "", 30, 600, 3), 2));
        assertEquals(2, registry.size());
        assertEquals("new", registry.selected(100).orElseThrow().text());
        assertEquals("warning", registry.snapshot().stream()
                .filter(request -> request.ownerId().equals("survival"))
                .findFirst().orElseThrow().text());
    }

    @Test
    void ownerCleanupDoesNotRemoveAnotherOwnersRequest() {
        var registry = new UIRequestRules.Registry();
        registry.put(new UIRequestRules.Request("movement", "dash", "", 10, 500, 1), 4);
        registry.put(new UIRequestRules.Request("survival", "thirst", "", 20, 500, 2), 4);
        assertTrue(registry.remove("movement"));
        assertFalse(registry.remove("movement"));
        assertEquals("survival", registry.selected(100).orElseThrow().ownerId());
    }

    @Test
    void capacityIsBoundedButExistingOwnersCanUpdate() {
        var registry = new UIRequestRules.Registry();
        assertTrue(registry.put(new UIRequestRules.Request("a", "one", "", 1, 500, 1), 1));
        assertFalse(registry.put(new UIRequestRules.Request("b", "two", "", 1, 500, 2), 1));
        assertTrue(registry.put(new UIRequestRules.Request("a", "updated", "", 1, 500, 3), 1));
        assertEquals(1, registry.size());
    }

    @Test
    void expiryRemovesOnlyExpiredRequestsAndRestoresNextLiveOwner() {
        var registry = new UIRequestRules.Registry();
        registry.put(new UIRequestRules.Request("short", "short", "", 50, 100, 1), 4);
        registry.put(new UIRequestRules.Request("long", "long", "", 20, 500, 2), 4);
        assertEquals(1, registry.removeExpired(101));
        assertEquals("long", registry.selected(101).orElseThrow().ownerId());
    }

    @Test
    void highestPriorityLiveRequestWins() {
        var low = new UIRequestRules.Request("low", "low", "", 10, 500, 1);
        var high = new UIRequestRules.Request("high", "high", "", 50, 500, 2);
        assertEquals("high", UIRequestRules.select(List.of(low, high), 100).orElseThrow().ownerId());
    }

    @Test
    void newerRequestWinsWhenPrioritiesMatch() {
        var older = new UIRequestRules.Request("older", "old", "", 20, 500, 1);
        var newer = new UIRequestRules.Request("newer", "new", "", 20, 500, 2);
        assertEquals("newer", UIRequestRules.select(List.of(older, newer), 100).orElseThrow().ownerId());
    }

    @Test
    void expiredRequestsAreIgnoredAndNoLiveRequestReturnsEmpty() {
        var expired = new UIRequestRules.Request("expired", "old", "", 100, 99, 1);
        var live = new UIRequestRules.Request("live", "new", "", 1, 101, 2);
        assertEquals("live", UIRequestRules.select(List.of(expired, live), 100).orElseThrow().ownerId());
        assertTrue(UIRequestRules.select(List.of(expired), 100).isEmpty());
    }

    @Test
    void ownerIdBreaksExactPriorityAndTimestampTiesDeterministically() {
        var alpha = new UIRequestRules.Request("alpha", "a", "", 20, 500, 2);
        var beta = new UIRequestRules.Request("beta", "b", "", 20, 500, 2);
        assertEquals("beta", UIRequestRules.select(List.of(alpha, beta), 100).orElseThrow().ownerId());
    }

    @Test
    void expiredOwnersReleaseCapacityForNewRequests() {
        var registry = new UIRequestRules.Registry();
        assertTrue(registry.put(new UIRequestRules.Request("short", "old", "", 10, 100, 1), 1));
        assertFalse(registry.put(new UIRequestRules.Request("new", "blocked", "", 10, 500, 2), 1));
        assertEquals(1, registry.removeExpired(100));
        assertTrue(registry.put(new UIRequestRules.Request("new", "accepted", "", 10, 500, 3), 1));
        assertEquals("new", registry.selected(101).orElseThrow().ownerId());
    }
}
