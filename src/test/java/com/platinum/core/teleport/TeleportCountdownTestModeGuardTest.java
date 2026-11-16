package com.platinum.core.teleport;

import com.platinum.core.setup.TestModeStorageScope;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class TeleportCountdownTestModeGuardTest {
    @Test
    void liveScopeAllowsSharedTeleportCountdowns() {
        assertTrue(TeleportCountdownService.allowsTeleport(TestModeStorageScope.live()));
    }

    @Test
    void testScopeBlocksWorldAndPlayerTeleportOperations() {
        assertFalse(TeleportCountdownService.allowsTeleport(
                TestModeStorageScope.test(UUID.randomUUID())));
    }
}
