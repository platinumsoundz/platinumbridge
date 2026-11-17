package com.platinum.core.setup;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ServerSetupTransactionExecutorScopeTest {

    @Test
    void protectedSetupTransactionsRemainAvailableOnlyInLiveScope() {
        assertDoesNotThrow(() ->
                ServerSetupTransactionExecutor.requireLiveScope(TestModeStorageScope.live()));

        IllegalStateException blocked = assertThrows(IllegalStateException.class,
                () -> ServerSetupTransactionExecutor.requireLiveScope(
                        TestModeStorageScope.test(UUID.fromString(
                                "a3e0c22d-0f75-4f13-9a10-4a2d5c8f9e10"))));

        assertTrue(blocked.getMessage().contains("config.yml"));
        assertTrue(blocked.getMessage().contains("server-wide"));
    }
}
