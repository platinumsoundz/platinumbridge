package com.platinum.api.event;

import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PlatinumDomainEventTest {

    private ServerMock server;
    private PlayerMock player;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        player = server.addPlayer();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void preActivateEventIsCancellableAndUsesBukkitHandlerList() {
        PlatinumAbilityPreActivateEvent event =
                new PlatinumAbilityPreActivateEvent(player, "movement.double_jump");
        assertFalse(event.isCancelled());
        event.setCancelled(true);
        assertTrue(event.isCancelled());
        assertSame(PlatinumAbilityPreActivateEvent.getHandlerList(), event.getHandlers());
    }

    @Test
    void activatedEventExposesImmutableActionDetails() {
        PlatinumAbilityActivatedEvent event =
                new PlatinumAbilityActivatedEvent(player, "movement.double_jump", 750L);
        assertSame(player, event.getPlayer());
        assertEquals("movement.double_jump", event.getAbilityId());
        assertEquals(750L, event.getCooldownMillis());
        assertSame(PlatinumAbilityActivatedEvent.getHandlerList(), event.getHandlers());
    }

    @Test
    void questAndChallengeEventsExposeCommittedRewardDetails() {
        PlatinumQuestCompletedEvent quest =
                new PlatinumQuestCompletedEvent(player, "explore_biome", "Biome Explorer", 150);
        PlatinumChallengeCompletedEvent challenge =
                new PlatinumChallengeCompletedEvent(player, "daily_miner", "Daily Miner", "daily", 50L);
        assertEquals(150, quest.getRewardExperience());
        assertEquals("explore_biome", quest.getQuestId());
        assertEquals("daily", challenge.getPeriod());
        assertEquals(50L, challenge.getRewardExperience());
        assertSame(PlatinumQuestCompletedEvent.getHandlerList(), quest.getHandlers());
        assertSame(PlatinumChallengeCompletedEvent.getHandlerList(), challenge.getHandlers());
    }

    @Test
    void rejectsInvalidRewardAndCooldownValues() {
        assertThrows(IllegalArgumentException.class,
                () -> new PlatinumAbilityActivatedEvent(player, "movement.jump", -1L));
        assertThrows(IllegalArgumentException.class,
                () -> new PlatinumQuestCompletedEvent(player, "quest", "Quest", -1));
        assertThrows(IllegalArgumentException.class,
                () -> new PlatinumChallengeCompletedEvent(player, "challenge", "Challenge", "daily", -1L));
    }
}
