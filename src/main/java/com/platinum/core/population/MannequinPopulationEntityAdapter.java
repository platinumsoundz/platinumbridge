package com.platinum.core.population;

import io.papermc.paper.datacomponent.item.ResolvableProfile;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Mob;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import com.destroystokyo.paper.profile.PlayerProfile;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Public-Paper-API representation adapter for Living Population inhabitants.
 *
 * <p>Mannequins are real damageable LivingEntities, not Players and not
 * packet-only illusions. They can carry a player profile skin, equipment and
 * visible identity markers. They do not provide general-purpose Mob AI;
 * movement and behaviour remain owned by the Population runtime.</p>
 */
public final class MannequinPopulationEntityAdapter {
    private final NamespacedKey npcIdKey;
    private final NamespacedKey roleKey;
    private final NamespacedKey factionKey;

    public MannequinPopulationEntityAdapter(JavaPlugin plugin) {
        Objects.requireNonNull(plugin, "plugin");
        npcIdKey = com.platinum.core.persistence.PersistentDataKeys.key("population_npc_id");
        roleKey = com.platinum.core.persistence.PersistentDataKeys.key("population_npc_role");
        factionKey = com.platinum.core.persistence.PersistentDataKeys.key("population_npc_faction");
    }

    /**
     * Spawns one server-side mannequin at the supplied already-loaded location.
     * A supplied player profile contributes its skin; null uses Paper's default
     * mannequin profile. This method never loads a chunk.
     */
    public Mannequin spawn(PopulationNpcIdentity identity, Location location,
                           PlayerProfile skinProfile) {
        Objects.requireNonNull(identity, "identity");
        Objects.requireNonNull(location, "location");
        World world = location.getWorld();
        if (world == null || !world.isChunkLoaded(
                location.getBlockX() >> 4, location.getBlockZ() >> 4)) {
            throw new IllegalArgumentException("NPC spawn location must be in an already-loaded world chunk.");
        }

        return world.spawn(location, Mannequin.class, mannequin -> {
            mannequin.setProfile(skinProfile == null
                    ? Mannequin.defaultProfile()
                    : ResolvableProfile.resolvableProfile(skinProfile));
            mannequin.customName(Component.text(identity.displayName(), colour(identity.role())));
            mannequin.setCustomNameVisible(true);
            mannequin.setDescription(Component.text(description(identity), colour(identity.role())));
            mannequin.setImmovable(false);
            mannequin.setInvulnerable(false);

            var data = mannequin.getPersistentDataContainer();
            data.set(npcIdKey, PersistentDataType.STRING, identity.npcId().toString());
            data.set(roleKey, PersistentDataType.STRING,
                    identity.role().name().toLowerCase(java.util.Locale.ROOT));
            data.set(factionKey, PersistentDataType.STRING, identity.factionId());
        });
    }

    public boolean isPopulationNpc(Entity entity) {
        return entity instanceof Mannequin mannequin
                && mannequin.getPersistentDataContainer().has(npcIdKey, PersistentDataType.STRING);
    }

    public Optional<UUID> identityId(Entity entity) {
        if (!(entity instanceof Mannequin mannequin)) return Optional.empty();
        String raw = mannequin.getPersistentDataContainer().get(npcIdKey, PersistentDataType.STRING);
        if (raw == null) return Optional.empty();
        try {
            return Optional.of(UUID.fromString(raw));
        } catch (IllegalArgumentException malformed) {
            return Optional.empty();
        }
    }

    public Optional<PopulationNpcIdentity.Role> role(Entity entity) {
        if (!(entity instanceof Mannequin mannequin)) return Optional.empty();
        String raw = mannequin.getPersistentDataContainer().get(roleKey, PersistentDataType.STRING);
        if (raw == null) return Optional.empty();
        try {
            return Optional.of(PopulationNpcIdentity.Role.valueOf(
                    raw.toUpperCase(java.util.Locale.ROOT)));
        } catch (IllegalArgumentException malformed) {
            return Optional.empty();
        }
    }


    public Optional<String> factionId(Entity entity) {
        if (!(entity instanceof Mannequin mannequin)) return Optional.empty();
        String faction = mannequin.getPersistentDataContainer().get(factionKey, PersistentDataType.STRING);
        return faction == null || faction.isBlank() ? Optional.empty() : Optional.of(faction);
    }

    /** Directs a vanilla mob at this living NPC using the public Mob API. */
    public boolean assignTarget(Mob attacker, Entity target) {
        if (attacker == null || !attacker.isValid() || !isPopulationNpc(target)
                || !(target instanceof LivingEntity living) || !living.isValid()) {
            return false;
        }
        attacker.setTarget(living);
        return true;
    }

    private static NamedTextColor colour(PopulationNpcIdentity.Role role) {
        return switch (role) {
            case FRIENDLY -> NamedTextColor.GREEN;
            case NEUTRAL -> NamedTextColor.YELLOW;
            case HOSTILE -> NamedTextColor.RED;
        };
    }

    private static String description(PopulationNpcIdentity identity) {
        String role = switch (identity.role()) {
            case FRIENDLY -> "Friendly";
            case NEUTRAL -> "Neutral";
            case HOSTILE -> "Hostile";
        };
        return role + " • " + identity.factionId();
    }
}
