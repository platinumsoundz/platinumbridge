package com.platinum.core.sleeve;

import com.platinum.core.ability.AbilityResult;
import com.platinum.core.ability.AbilityService;
import com.platinum.core.content.ContentId;
import com.platinum.core.profile.PlayerProfile;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Applies Sleeve loadout rules to the durable player profile.
 *
 * Ownership and the equipped slot are stored by PlayerProfile/PlayerProfileStore;
 * this service is intentionally stateless so reconnects cannot lose a loadout.
 */
public final class SleeveLoadoutService {

    private final SleeveRegistry registry;

    public SleeveLoadoutService(SleeveRegistry registry) {
        this.registry = Objects.requireNonNull(registry, "registry");
    }

    public void grant(PlayerProfile profile, ContentId sleeveId) {
        Objects.requireNonNull(profile, "profile");
        requireRegistered(sleeveId);
        profile.unlockSleeve(sleeveId);
    }

    public void revoke(PlayerProfile profile, ContentId sleeveId) {
        Objects.requireNonNull(profile, "profile");
        requireRegistered(sleeveId);
        profile.lockSleeve(sleeveId);
    }

    public void equip(PlayerProfile profile, ContentId sleeveId) {
        Objects.requireNonNull(profile, "profile");
        requireRegistered(sleeveId);
        profile.equipSleeve(sleeveId);
    }

    public Optional<ContentId> unequip(PlayerProfile profile) {
        return Objects.requireNonNull(profile, "profile").unequipSleeve();
    }

    public Optional<SleeveDefinition> equippedDefinition(PlayerProfile profile) {
        return Objects.requireNonNull(profile, "profile").equippedSleeve().flatMap(registry::find);
    }

    public Map<String, Double> activePassiveModifiers(PlayerProfile profile) {
        return equippedDefinition(profile).map(SleeveDefinition::passiveModifiers).orElseGet(Map::of);
    }

    public boolean mayActivate(PlayerProfile profile, String abilityId) {
        if (abilityId == null || abilityId.isBlank()) {
            return false;
        }
        return equippedDefinition(profile)
                .map(definition -> definition.activeAbilityIds().contains(abilityId))
                .orElse(false);
    }

    /** Activates only an ability explicitly granted by the currently equipped Sleeve. */
    public AbilityResult activate(Player player, PlayerProfile profile,
                                  String abilityId, AbilityService abilities) {
        if (player == null || !player.isOnline() || player.isDead()) {
            return AbilityResult.PLAYER_UNAVAILABLE;
        }
        Objects.requireNonNull(abilities, "abilities");
        if (profile == null || !profile.playerId().equals(player.getUniqueId())
                || !mayActivate(profile, abilityId)) {
            return AbilityResult.REQUIREMENTS_NOT_MET;
        }
        return abilities.activate(player, abilityId);
    }

    private void requireRegistered(ContentId sleeveId) {
        Objects.requireNonNull(sleeveId, "sleeveId");
        if (!registry.isRegistered(sleeveId)) {
            throw new IllegalArgumentException("Sleeve is not registered: " + sleeveId);
        }
    }
}
