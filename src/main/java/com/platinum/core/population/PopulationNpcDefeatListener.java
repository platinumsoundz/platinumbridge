package com.platinum.core.population;

import org.bukkit.entity.Entity;
import org.bukkit.entity.Mannequin;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.util.Objects;
import java.util.UUID;
import java.util.logging.Level;

/** Captures NPC defeat without XP rewards; hostile drops are suppressed only after durable receipt transfer. */
public final class PopulationNpcDefeatListener implements Listener {
    private static final long DEFAULT_RESPAWN_DELAY_SECONDS = 60L;
    private static final long MAX_RESPAWN_DELAY_SECONDS = 7L * 24L * 60L * 60L;

    private final JavaPlugin plugin;
    private final MannequinPopulationEntityAdapter entities;
    private final PopulationNpcLifeDirectory lifeStates;
    private final PopulationHostileLootService hostileLoot;

    public PopulationNpcDefeatListener(JavaPlugin plugin,
                                       MannequinPopulationEntityAdapter entities,
                                       PopulationNpcLifeDirectory lifeStates,
                                       PopulationNpcInventoryDirectory inventories) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.entities = Objects.requireNonNull(entities, "entities");
        this.lifeStates = Objects.requireNonNull(lifeStates, "lifeStates");
        this.hostileLoot = new PopulationHostileLootService(
                Objects.requireNonNull(inventories, "inventories"));
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPopulationNpcDeath(EntityDeathEvent event) {
        Entity entity = event.getEntity();
        if (!(entity instanceof Mannequin) || !entities.isPopulationNpc(entity)) return;

        // Population deaths never mint vanilla XP. Hostile loot is moved to
        // the NPC's durable inventory first; world drops are suppressed only
        // after the same defeat receipt confirms that the full transfer stuck.
        event.setDroppedExp(0);
        UUID npcId = entities.identityId(entity).orElse(null);
        if (npcId == null) {
            plugin.getLogger().severe("A tagged population mannequin died with a malformed stable NPC UUID; automatic respawn is blocked.");
            return;
        }

        String cause = entity.getLastDamageCause() == null
                ? "Unknown" : entity.getLastDamageCause().getCause().name();
        long now = System.currentTimeMillis();
        PopulationNpcLifeState lifeState;
        try {
            PopulationNpcLifeState current = lifeStates.find(npcId).orElse(null);
            if (current == null || current.status() == PopulationNpcLifeState.Status.ACTIVE) {
                long delaySeconds = configuredDelaySeconds();
                long delayMillis = Math.multiplyExact(delaySeconds, 1_000L);
                lifeState = lifeStates.markDefeated(npcId, now, delayMillis,
                        entity.getWorld().getKey().toString(),
                        entity.getLocation().getBlockX(),
                        entity.getLocation().getBlockY(),
                        entity.getLocation().getBlockZ(), cause);
            } else if (current.status() == PopulationNpcLifeState.Status.RESPAWN_PENDING) {
                // A repeated callback for the same defeat reuses the original receipt key.
                lifeState = current;
            } else {
                plugin.getLogger().warning("Population NPC " + npcId
                        + " died while its prior respawn state required manual review; loot was not transferred.");
                return;
            }
        } catch (IOException | RuntimeException failure) {
            plugin.getLogger().log(Level.SEVERE,
                    "Could not persist the defeat state for population NPC " + npcId
                            + "; automatic respawn is blocked to avoid duplicate inhabitants.", failure);
            return;
        }

        if (entities.role(entity).filter(role -> role == PopulationNpcIdentity.Role.HOSTILE).isPresent()) {
            PopulationHostileLootService.Result loot = hostileLoot.capture(
                    npcId, lifeState.changedAtEpochMillis(), event.getDrops());
            if (loot.suppressWorldDrops()) {
                event.getDrops().clear();
            } else {
                plugin.getLogger().warning("Hostile population loot for " + npcId
                        + " could not be safely transferred (" + loot.status()
                        + "); original world drops were preserved.");
            }
        } else {
            event.getDrops().clear();
        }
    }

    private long configuredDelaySeconds() {
        long configured = plugin.getConfig().getLong(
                "core.population.respawn-delay-seconds", DEFAULT_RESPAWN_DELAY_SECONDS);
        if (configured < 0L || configured > MAX_RESPAWN_DELAY_SECONDS) {
            plugin.getLogger().warning("Invalid core.population.respawn-delay-seconds; using 60 seconds.");
            return DEFAULT_RESPAWN_DELAY_SECONDS;
        }
        return configured;
    }
}
