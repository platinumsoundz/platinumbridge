package com.platinum.api.event;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PlatinumBossDefeatedEventTest {
    @Test void snapshotsAndNormalizesBossContributionPayload() {
        UUID player = UUID.randomUUID();
        Map<UUID, Double> source = new LinkedHashMap<>();
        source.put(player, 12.5D);

        PlatinumBossDefeatedEvent event = new PlatinumBossDefeatedEvent(
                "  ENDER_DRAGON ", UUID.randomUUID(), UUID.randomUUID(), source);
        source.put(UUID.randomUUID(), 1.0D);

        assertEquals("ender_dragon", event.getBossType());
        assertEquals(Map.of(player, 12.5D), event.getContributions());
        assertThrows(UnsupportedOperationException.class,
                () -> event.getContributions().put(UUID.randomUUID(), 2.0D));
    }

    @Test void rejectsInvalidContributorAmountsAndOversizedPayloads() {
        UUID entity = UUID.randomUUID();
        UUID world = UUID.randomUUID();
        UUID player = UUID.randomUUID();
        assertThrows(IllegalArgumentException.class, () ->
                new PlatinumBossDefeatedEvent("dragon", entity, world, Map.of(player, 0.0D)));
        assertThrows(IllegalArgumentException.class, () ->
                new PlatinumBossDefeatedEvent("dragon", entity, world, Map.of(player, Double.NaN)));
        Map<UUID, Double> tooMany = new LinkedHashMap<>();
        for (int index = 0; index < 129; index++) tooMany.put(UUID.randomUUID(), 1.0D);
        assertThrows(IllegalArgumentException.class, () ->
                new PlatinumBossDefeatedEvent("dragon", entity, world, tooMany));
    }
}
