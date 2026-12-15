package com.platinum.core.setup;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ServerSetupFinalExecutionGateTest {
    @Test
    void readyResultRequiresNoBlockers() {
        var result = new ServerSetupFinalExecutionGate.Result(
                true, List.of(), "owner", "a".repeat(64), "b".repeat(64),
                "c".repeat(64), "config.backup", "c".repeat(64));
        assertTrue(result.ready());
        assertTrue(result.blockers().isEmpty());
    }

    @Test
    void blockedResultRetainsExplicitReasons() {
        var result = new ServerSetupFinalExecutionGate.Result(
                false, List.of("source changed", "backup mismatch"), "owner",
                "a".repeat(64), "b".repeat(64), "c".repeat(64), "", "");
        assertFalse(result.ready());
        assertEquals(2, result.blockers().size());
    }

    @Test
    void rejectsContradictoryReadyState() {
        assertThrows(IllegalArgumentException.class, () ->
                new ServerSetupFinalExecutionGate.Result(
                        true, List.of("backup mismatch"), "owner",
                        "a".repeat(64), "b".repeat(64), "c".repeat(64), "", ""));
    }

    @Test
    void defensivelyCopiesBlockers() {
        var blockers = new ArrayList<>(List.of("approval expired"));
        var result = new ServerSetupFinalExecutionGate.Result(
                false, blockers, "owner", "a".repeat(64), "b".repeat(64),
                "c".repeat(64), "", "");
        blockers.clear();
        assertEquals(List.of("approval expired"), result.blockers());
    }
}
