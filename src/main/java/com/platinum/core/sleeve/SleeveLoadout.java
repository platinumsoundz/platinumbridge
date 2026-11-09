package com.platinum.core.sleeve;

import com.platinum.core.content.ContentId;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * A player's single dedicated Sleeve equipment slot.
 *
 * Players may collect all five Sleeves, while this first equipment model
 * allows one active/equipped Sleeve at a time. The rule is centralised here
 * so a future multi-slot design can be introduced without changing item IDs.
 */
public final class SleeveLoadout {

    private final UUID playerId;
    private ContentId equippedSleeve;

    public SleeveLoadout(UUID playerId) {
        this.playerId = Objects.requireNonNull(playerId, "playerId");
    }

    public UUID playerId() {
        return playerId;
    }

    public Optional<ContentId> equippedSleeve() {
        return Optional.ofNullable(equippedSleeve);
    }

    public void equip(ContentId sleeveId, SleeveRegistry registry) {
        Objects.requireNonNull(sleeveId, "sleeveId");
        Objects.requireNonNull(registry, "registry");
        if (!registry.isRegistered(sleeveId)) {
            throw new IllegalArgumentException("Sleeve is not registered: " + sleeveId);
        }
        equippedSleeve = sleeveId;
    }

    public Optional<ContentId> unequip() {
        ContentId previous = equippedSleeve;
        equippedSleeve = null;
        return Optional.ofNullable(previous);
    }

    public boolean hasEquipped(ContentId sleeveId) {
        return sleeveId != null && sleeveId.equals(equippedSleeve);
    }
}
