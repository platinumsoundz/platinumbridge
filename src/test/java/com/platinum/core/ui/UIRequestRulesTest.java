package com.platinum.core.ui;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class UIRequestRulesTest {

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
}
