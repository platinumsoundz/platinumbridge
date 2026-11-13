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

/** Captures population NPC defeat without awarding kill-farm XP or vanilla loot. */
public final class PopulationNpcDefeatListener implements Listener {
    private static final long DEFAULT_RESPAWN_DELAY_SECONDS = 60L;
    private static final long MAX_RESPAWN_DELAY_SECONDS = 7L * 24L * 60L * 60L;

    private final JavaPlugin plugin;
    private final MannequinPopulationEntityAdapter entities;
    private final PopulationNpcLifeDirectory lifeStates;

    public PopulationNpcDefeatListener(JavaPlugin plugin,
                                       MannequinPopulationEntityAdapter entities,
                                       PopulationNpcLifeDirectory lifeStates) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.entities = Objects.requireNonNull(entities, "entities");
        this.lifeStates = Objects.requireNonNull(lifeStates, "lifeStates");
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPopulationNpcDeath(EntityDeathEvent event) {
        Entity entity = event.getEntity();
        if (!(entity instanceof Mannequin) || !entities.isPopulationNpc(entity)) return;

        // Population deaths never mint vanilla XP or arbitrary drops. LP-05
        // will add an explicit inventory/loot transaction for eligible items.
        event.setDroppedExp(0);
        event.getDrops().clear();

        UUID npcId = entities.identityId(entity).orElse(null);
        if (npcId == null) {
            plugin.getLogger().severe("A tagged population mannequin died with a malformed stable NPC UUID; automatic respawn is blocked.");
            return;
        }

        String cause = entity.getLastDamageCause() == null
                ? "Unknown" : entity.getLastDamageCause().getCause().name();
        long delaySeconds = configuredDelaySeconds();
        long delayMillis = Math.multiplyExact(delaySeconds, 1_000L);
        try {
            lifeStates.markDefeated(npcId, System.currentTimeMillis(), delayMillis,
                    entity.getWorld().getKey().toString(),
                    entity.getLocation().getBlockX(),
                    entity.getLocation().getBlockY(),
                    entity.getLocation().getBlockZ(), cause);
        } catch (IOException | RuntimeException failure) {
            plugin.getLogger().log(Level.SEVERE,
                    "Could not persist the defeat state for population NPC " + npcId
                            + "; automatic respawn is blocked to avoid duplicate inhabitants.", failure);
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
