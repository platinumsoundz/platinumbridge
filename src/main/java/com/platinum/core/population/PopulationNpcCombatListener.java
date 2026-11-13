package com.platinum.core.population;

import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;

import java.util.Objects;
import java.util.function.Predicate;

/** Applies role and protection rules to player/mob combat involving population NPCs. */
public final class PopulationNpcCombatListener implements Listener {
    private final MannequinPopulationEntityAdapter entities;
    private final PopulationNpcDirectory npcs;
    private final Predicate<Location> regionAllows;

    public PopulationNpcCombatListener(MannequinPopulationEntityAdapter entities,
                                       PopulationNpcDirectory npcs,
                                       Predicate<Location> regionAllows) {
        this.entities = Objects.requireNonNull(entities, "entities");
        this.npcs = Objects.requireNonNull(npcs, "npcs");
        this.regionAllows = Objects.requireNonNull(regionAllows, "regionAllows");
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPopulationDamage(EntityDamageByEntityEvent event) {
        if (event.getEntity() instanceof Mannequin victim && entities.isPopulationNpc(victim)) {
            PopulationNpcIdentity identity = identity(victim);
            if (identity == null || !safeRegion(victim.getLocation())) {
                event.setCancelled(true);
                return;
            }
            boolean playerAttack = event.getDamager() instanceof Player
                    || (event.getDamager() instanceof org.bukkit.entity.Projectile projectile
                    && projectile.getShooter() instanceof Player);
            if (playerAttack && identity.role() != PopulationNpcIdentity.Role.HOSTILE) {
                event.setCancelled(true);
                return;
            }
        }

        if (event.getDamager() instanceof Mannequin attacker && entities.isPopulationNpc(attacker)) {
            PopulationNpcIdentity identity = identity(attacker);
            if (!(event.getEntity() instanceof Player player)
                    || identity == null
                    || PopulationNpcCombatPolicy.mayAttackPlayer(identity,
                    !safeRegion(attacker.getLocation()),
                    !safeRegion(player.getLocation())) != PopulationNpcCombatPolicy.Decision.ALLOW) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onMobTargetPopulationNpc(EntityTargetLivingEntityEvent event) {
        if (!(event.getTarget() instanceof Mannequin target) || !entities.isPopulationNpc(target)) return;
        boolean safeZone = !safeRegion(target.getLocation());
        if (PopulationNpcCombatPolicy.mayBeAttackedByMob(safeZone, false)
                != PopulationNpcCombatPolicy.Decision.ALLOW) {
            event.setCancelled(true);
        }
    }

    private boolean safeRegion(Location location) {
        try {
            return location != null && location.getWorld() != null && regionAllows.test(location.clone());
        } catch (RuntimeException unavailable) {
            return false;
        }
    }

    private PopulationNpcIdentity identity(Mannequin mannequin) {
        var id = entities.identityId(mannequin).orElse(null);
        if (id == null) return null;
        PopulationNpcIdentity identity = npcs.find(id).orElse(null);
        if (identity == null || entities.role(mannequin).filter(identity.role()::equals).isEmpty()
                || !identity.factionId().equals(entities.factionId(mannequin).orElse(""))) return null;
        return identity;
    }

    public static boolean mayBeTargetedByHostileNpc(Player player) {
        return player != null && player.isOnline() && !player.isDead()
                && !player.isInvulnerable()
                && (player.getGameMode() == GameMode.SURVIVAL
                || player.getGameMode() == GameMode.ADVENTURE);
    }
}
