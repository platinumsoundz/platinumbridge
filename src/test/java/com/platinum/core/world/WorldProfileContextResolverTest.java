package com.platinum.core.world;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class WorldProfileContextResolverTest {

    @Test
    void resolvesFreshContextAfterWorldTravelAndReturn() {
        UUID playerId = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
        WorldProfileRegistry profiles = new WorldProfileRegistry(
                List.of(
                        new WorldProfile("legacy", WorldProfile.Kind.LEGACY),
                        new WorldProfile("platinum", WorldProfile.Kind.PLATINUM)),
                Map.of("old_world", "legacy", "new_world", "platinum"),
                "legacy");
        WorldProfileContextResolver resolver = new WorldProfileContextResolver(
                profiles, new FeatureOwnershipRegistry(List.of()));

        WorldProfileContext beforeTravel = resolver.resolve(playerId, "old_world");
        WorldProfileContext afterTravel = resolver.resolve(playerId, "new_world");
        WorldProfileContext afterReturn = resolver.resolve(playerId, "old_world");

        assertEquals(playerId, beforeTravel.playerId());
        assertEquals(WorldProfile.Kind.LEGACY, beforeTravel.profile().kind());
        assertEquals(WorldProfile.Kind.PLATINUM, afterTravel.profile().kind());
        assertEquals(WorldProfile.Kind.LEGACY, afterReturn.profile().kind());
        assertNotSame(beforeTravel, afterTravel);
        assertNotSame(afterTravel, afterReturn);
    }

    @Test
    void reconnectAndRespawnResolutionUsesCurrentWorldNotPreviousSessionState() {
        UUID playerId = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
        WorldProfileRegistry profiles = new WorldProfileRegistry(
                List.of(
                        new WorldProfile("legacy", WorldProfile.Kind.LEGACY),
                        new WorldProfile("platinum", WorldProfile.Kind.PLATINUM)),
                Map.of("old_world", "legacy", "new_world", "platinum"),
                "legacy");
        WorldProfileContextResolver resolver = new WorldProfileContextResolver(
                profiles, new FeatureOwnershipRegistry(List.of()));

        WorldProfileContext beforeDisconnect = resolver.resolve(playerId, "new_world");
        WorldProfileContext afterReconnect = resolver.resolve(playerId, "new_world");
        WorldProfileContext afterRespawnInLegacyWorld = resolver.resolve(playerId, "old_world");

        assertEquals(beforeDisconnect.playerId(), afterReconnect.playerId());
        assertEquals(beforeDisconnect.profile(), afterReconnect.profile());
        assertEquals(WorldProfile.Kind.LEGACY, afterRespawnInLegacyWorld.profile().kind());
        assertNotSame(beforeDisconnect, afterReconnect);
    }

    @Test
    void unknownWorldUsesConfiguredSafeFallback() {
        WorldProfileRegistry profiles = new WorldProfileRegistry(
                List.of(
                        new WorldProfile("legacy", WorldProfile.Kind.LEGACY),
                        new WorldProfile("platinum", WorldProfile.Kind.PLATINUM)),
                Map.of("new_world", "platinum"),
                "legacy");
        WorldProfileContextResolver resolver = new WorldProfileContextResolver(
                profiles, new FeatureOwnershipRegistry(List.of()));

        assertEquals(WorldProfile.Kind.LEGACY,
                resolver.resolve(UUID.randomUUID(), "unlisted_world").profile().kind());
    }
}
