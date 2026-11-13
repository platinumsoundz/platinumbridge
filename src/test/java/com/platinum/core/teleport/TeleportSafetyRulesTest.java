package com.platinum.core.teleport;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TeleportSafetyRulesTest {
    @Test
    void destinationGuardRequiresAnExplicitSuccessfulCheck() {
        assertTrue(TeleportSafetyRules.destinationIsSafe(() -> true));
        assertFalse(TeleportSafetyRules.destinationIsSafe(() -> false));
        assertFalse(TeleportSafetyRules.destinationIsSafe(null));
    }

    @Test
    void destinationGuardFailsClosedWhenTheProviderThrows() {
        assertFalse(TeleportSafetyRules.destinationIsSafe(() -> {
            throw new IllegalStateException("world unavailable");
        }));
    }
}
