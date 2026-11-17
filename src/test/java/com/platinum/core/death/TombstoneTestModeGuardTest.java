package com.platinum.core.death;

import com.platinum.core.setup.TestModeStorageScope;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class TombstoneTestModeGuardTest {
    @Test
    void liveScopeRemainsAvailable() {
        assertDoesNotThrow(() -> TombstoneService.requireLiveScope(TestModeStorageScope.live()));
    }

    @Test
    void testScopeCannotStartBootstrapOwnedTombstoneGameplay() {
        var scope = TestModeStorageScope.test(UUID.randomUUID());
        IllegalStateException failure = assertThrows(IllegalStateException.class,
                () -> TombstoneService.requireLiveScope(scope));
        assertTrue(failure.getMessage().contains("player inventories"));
        assertTrue(failure.getMessage().contains("world markers"));
        assertTrue(failure.getMessage().contains("claim recovery"));
    }
}
