package com.platinum.core.population;

import java.util.Objects;
import java.util.UUID;

/** Player-originated context for a registered NPC action; console actors are impossible. */
public record PopulationActionContext(
        UUID actorId,
        PopulationNpcIdentity npc,
        UUID runtimeEntityId,
        UUID ownerId,
        boolean inSafeZone,
        boolean targetProtected
) {
    public PopulationActionContext {
        Objects.requireNonNull(actorId, "actorId");
        Objects.requireNonNull(npc, "npc");
    }

    /** Compatibility constructor for trusted non-entity unit contexts. */
    public PopulationActionContext(UUID actorId, PopulationNpcIdentity npc, UUID ownerId,
                                   boolean inSafeZone, boolean targetProtected) {
        this(actorId, npc, null, ownerId, inSafeZone, targetProtected);
    }
}
