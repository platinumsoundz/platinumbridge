package com.platinum.core.setup;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ServerSetupTransactionPreflightTest {
    @Test
    void readyResultRequiresNoBlockers() {
        var result = new ServerSetupTransactionPreflight.Result(
                true, List.of(), "a".repeat(64), "b".repeat(64),
                "setup-config.backup", "c".repeat(64));
        assertTrue(result.ready());
        assertTrue(result.blockers().isEmpty());
    }

    @Test
    void blockedResultRequiresAtLeastOneBlocker() {
        var result = new ServerSetupTransactionPreflight.Result(
                false, List.of("approval missing"), "a".repeat(64),
                "b".repeat(64), "", "");
        assertFalse(result.ready());
        assertEquals(1, result.blockers().size());
    }

    @Test
    void rejectsContradictoryReadyState() {
        assertThrows(IllegalArgumentException.class, () ->
                new ServerSetupTransactionPreflight.Result(
                        true, List.of("backup missing"), "a".repeat(64),
                        "b".repeat(64), "", ""));
    }

    @Test
    void resultDefensivelyCopiesBlockers() {
        var blockers = new java.util.ArrayList<>(List.of("owner approval missing"));
        var result = new ServerSetupTransactionPreflight.Result(
                false, blockers, "a".repeat(64), "b".repeat(64), "", "");
        blockers.clear();
        assertEquals(List.of("owner approval missing"), result.blockers());
    }
}
