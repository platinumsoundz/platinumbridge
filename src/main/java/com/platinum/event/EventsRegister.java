package com.platinum.events;

import com.platinum.Platinum;
import com.platinum.event.RewardListener; // Added missing import
import com.platinum.menu.PlatinumMenu;
import org.bukkit.Bukkit;

public class EventsRegister {

    private final Platinum plugin;

    public EventsRegister(Platinum plugin) {
        this.plugin = plugin;
    }

    public void registerAll() {
        // Register UI components
        Bukkit.getPluginManager().registerEvents(new PlatinumMenu(), plugin);

        // Register the new RewardListener
        Bukkit.getPluginManager().registerEvents(new RewardListener(plugin), plugin);


        plugin.getLogger().info("[Platinum 3.0] Legacy event listeners registered.");
    }
}