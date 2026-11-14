package com.platinum.core.sleep;

import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;
import org.bukkit.Bukkit;
import org.bukkit.GameRule;
import org.bukkit.World;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.WorldLoadEvent;

/**
 * Applies Minecraft's native sleep-percentage rule to every Overworld.
 *
 * The server performs the actual bed counting and night skip; this module only
 * configures the native gamerule, avoiding a parallel custom sleep system.
 */
public final class MajoritySleepModule implements PlatinumModule, Listener {
    private static final int DEFAULT_PERCENTAGE = 40;

    @Override
    public String id() {
        return "majority-sleep";
    }

    @Override
    public String displayName() {
        return "Majority Sleep";
    }

    @Override
    public void enable(ModuleContext context) {
        var plugin = context.plugin();
        if (!plugin.getConfig().getBoolean("core.majority-sleep.enabled", true)) {
            return;
        }

        int configured = plugin.getConfig().getInt(
                "core.majority-sleep.percentage", DEFAULT_PERCENTAGE);
        int percentage = Math.max(0, Math.min(100, configured));
        if (percentage != configured) {
            plugin.getLogger().warning("[Majority Sleep] Percentage "
                    + configured + " is outside 0-100; using " + percentage + ".");
        }

        context.registerListener(this);
        for (World world : Bukkit.getWorlds()) {
            apply(world, percentage, plugin);
        }
        plugin.getLogger().info("[Majority Sleep] Enabled at "
                + percentage + "% for all Overworlds.");
    }

    @EventHandler
    public void onWorldLoad(WorldLoadEvent event) {
        var plugin = org.bukkit.plugin.java.JavaPlugin.getProvidingPlugin(getClass());
        if (!plugin.getConfig().getBoolean("core.majority-sleep.enabled", true)) {
            return;
        }
        int configured = plugin.getConfig().getInt(
                "core.majority-sleep.percentage", DEFAULT_PERCENTAGE);
        int percentage = Math.max(0, Math.min(100, configured));
        apply(event.getWorld(), percentage, plugin);
    }

    private void apply(World world, int percentage, org.bukkit.plugin.java.JavaPlugin plugin) {
        if (world.getEnvironment() != World.Environment.NORMAL) {
            return;
        }
        if (!world.setGameRule(GameRule.PLAYERS_SLEEPING_PERCENTAGE, percentage)) {
            plugin.getLogger().warning("[Majority Sleep] Could not apply sleep percentage to world "
                    + world.getName() + ".");
        }
    }
}
