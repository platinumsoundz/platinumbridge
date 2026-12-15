package com.platinum.core.module;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TaskFailureGateTest {
    @Test
    void firstFailurePermanentlyStopsFurtherTaskInvocations() {
        TaskFailureGate gate = new TaskFailureGate();
        assertTrue(gate.mayRun());
        assertTrue(gate.failOnce());
        assertFalse(gate.mayRun());
        assertFalse(gate.failOnce());
    }
}
