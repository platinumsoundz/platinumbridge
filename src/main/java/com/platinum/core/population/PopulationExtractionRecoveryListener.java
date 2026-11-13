package com.platinum.core.population;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Objects;

/** Runs pending extraction reconciliation as soon as its world chunk is loaded. */
public final class PopulationExtractionRecoveryListener implements Listener {
    private final JavaPlugin plugin;
    private final PopulationResourceExtractionService extraction;

    public PopulationExtractionRecoveryListener(JavaPlugin plugin,
                                                 PopulationResourceExtractionService extraction) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.extraction = Objects.requireNonNull(extraction, "extraction");
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChunkLoad(ChunkLoadEvent event) {
        try {
            int count = extraction.reconcileChunk(event.getChunk(), System.currentTimeMillis());
            if (count > 0) {
                plugin.getLogger().info("Reconciled " + count + " NPC resource extraction transaction(s) in "
                        + event.getWorld().getName() + " chunk " + event.getChunk().getX()
                        + "," + event.getChunk().getZ() + ".");
            }
        } catch (RuntimeException failure) {
            plugin.getLogger().warning("NPC resource extraction recovery remains pending: " + failure.getMessage());
        }
    }
}
