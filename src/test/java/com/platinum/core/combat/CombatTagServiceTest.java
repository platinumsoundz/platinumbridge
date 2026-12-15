package com.platinum.core.combat;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CombatTagServiceTest {
    @Test
    void restoresTagAcrossReconnectUntilExpiry() {
        CombatTagService service = new CombatTagService(15_000L);
        UUID player = UUID.randomUUID();

        assertEquals(12_000L, service.restore(player, 12_000L, 10_000L));
        assertTrue(service.isTagged(player, 11_999L));
        assertFalse(service.isTagged(player, 12_000L));
    }

    @Test
    void restoredTimestampCannotExtendBeyondConfiguredDuration() {
        CombatTagService service = new CombatTagService(15_000L);
        UUID player = UUID.randomUUID();
        assertEquals(25_000L, service.restore(player, Long.MAX_VALUE, 10_000L));
        assertTrue(service.isTagged(player, 24_999L));
        assertFalse(service.isTagged(player, 25_000L));
    }

    @Test
    void expiredOrZeroProfileTimestampDoesNotCreateTag() {
        CombatTagService service = new CombatTagService(15_000L);
        UUID player = UUID.randomUUID();
        assertEquals(0L, service.restore(player, 9_999L, 10_000L));
        assertFalse(service.isTagged(player, 10_000L));
    }
}
