package com.platinum.api.event;

import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import com.platinum.test.MockBukkitExtension;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockBukkitExtension.class)
class PlatinumDomainEventTest {

    private PlayerMock player;

    @BeforeEach
    void setUp() {
        player = MockBukkit.getMock().addPlayer();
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
    void bossDefeatEventCarriesImmutableEncounterSnapshot() {
        java.util.UUID entity = java.util.UUID.randomUUID();
        java.util.UUID world = java.util.UUID.randomUUID();
        java.util.UUID contributor = java.util.UUID.randomUUID();
        java.util.Map<java.util.UUID, Double> source = new java.util.LinkedHashMap<>();
        source.put(contributor, 12.5D);

        PlatinumBossDefeatedEvent event =
                new PlatinumBossDefeatedEvent("ENDER_DRAGON", entity, world, source);
        source.clear();

        assertEquals("ender_dragon", event.getBossType());
        assertEquals(entity, event.getEntityId());
        assertEquals(world, event.getWorldId());
        assertEquals(12.5D, event.getContributions().get(contributor), 0.0001D);
        assertThrows(UnsupportedOperationException.class,
                () -> event.getContributions().clear());
        assertSame(PlatinumBossDefeatedEvent.getHandlerList(), event.getHandlers());
    }

    @Test
    void bossDefeatEventRejectsInvalidContributionSnapshots() {
        java.util.UUID entity = java.util.UUID.randomUUID();
        java.util.UUID world = java.util.UUID.randomUUID();
        java.util.UUID contributor = java.util.UUID.randomUUID();
        assertThrows(IllegalArgumentException.class,
                () -> new PlatinumBossDefeatedEvent("dragon", entity, world,
                        java.util.Map.of(contributor, Double.NaN)));
        assertThrows(IllegalArgumentException.class,
                () -> new PlatinumBossDefeatedEvent("../dragon", entity, world, java.util.Map.of()));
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
