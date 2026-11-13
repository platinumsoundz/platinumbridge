package com.platinum.core.adventure;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CompanionRescueEncounterServiceTest {
    @Test
    void encounterIsOwnerBoundAndOneUse() {
        CompanionRescueEncounterService service = new CompanionRescueEncounterService();
        UUID owner = UUID.randomUUID();
        UUID other = UUID.randomUUID();
        var encounter = service.begin(owner, "wolf-den-01", "wolf", 1_000L, 60_000L).orElseThrow();

        assertTrue(service.find(owner, encounter.token(), 2_000L).isPresent());
        assertTrue(service.find(other, encounter.token(), 2_000L).isEmpty());
        assertFalse(service.complete(other, encounter.token(), 2_000L));
        assertTrue(service.complete(owner, encounter.token(), 2_000L));
        assertFalse(service.complete(owner, encounter.token(), 2_000L));
    }

    @Test
    void expiryAndUnsupportedFamiliesFailClosed() {
        CompanionRescueEncounterService service = new CompanionRescueEncounterService();
        UUID owner = UUID.randomUUID();
        var encounter = service.begin(owner, "parrot-rescue", "parrot", 1_000L, 5_000L).orElseThrow();

        assertTrue(service.find(owner, encounter.token(), 6_000L).isEmpty());
        assertTrue(service.begin(owner, "bad-id", "not-a-companion", 10_000L, 5_000L).isEmpty());
        assertTrue(service.begin(owner, "cat-rescue", "cat", 10_000L,
                CompanionRescueEncounterService.MAX_LIFETIME_MILLIS + 1L).isEmpty());
    }

    @Test
    void encounterCanBeFoundOnlyByItsOriginalOwnerAndExactRescueIdentity() {
        CompanionRescueEncounterService service = new CompanionRescueEncounterService();
        UUID owner = UUID.randomUUID();
        UUID other = UUID.randomUUID();
        service.begin(owner, "npc-rescue:123:wolf", "wolf", 1_000L, 60_000L).orElseThrow();

        assertTrue(service.find(owner, "npc-rescue:123:wolf", "wolf", 2_000L).isPresent());
        assertTrue(service.find(other, "npc-rescue:123:wolf", "wolf", 2_000L).isEmpty());
        assertTrue(service.find(owner, "npc-rescue:123:cat", "cat", 2_000L).isEmpty());
    }

    @Test
    void duplicateActiveEncounterCannotMintAnotherToken() {
        CompanionRescueEncounterService service = new CompanionRescueEncounterService();
        UUID owner = UUID.randomUUID();
        assertTrue(service.begin(owner, "cave-rescue", "cat", 1_000L, 30_000L).isPresent());
        assertTrue(service.begin(owner, "cave-rescue", "cat", 2_000L, 30_000L).isEmpty());
    }
}
