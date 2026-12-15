package com.platinum.core.world;

import java.util.Objects;
import java.util.UUID;

/**
 * Creates a new context from the player's current world on every request.
 * It deliberately keeps no player/session cache, so teleports, respawns and
 * reconnects cannot reuse a context from a previous world.
 */
public final class WorldProfileContextResolver {

    private final WorldProfileRegistry profiles;
    private final FeatureOwnershipRegistry ownership;

    public WorldProfileContextResolver(WorldProfileRegistry profiles,
                                       FeatureOwnershipRegistry ownership) {
        this.profiles = Objects.requireNonNull(profiles, "profiles");
        this.ownership = Objects.requireNonNull(ownership, "ownership");
    }

    public WorldProfileContext resolve(UUID playerId, String currentWorldName) {
        String worldName = WorldProfileRegistry.normalizeWorldId(currentWorldName);
        WorldProfile profile = profiles.profileForWorld(worldName);
        return new WorldProfileContext(playerId, worldName, profile, ownership);
    }
}
