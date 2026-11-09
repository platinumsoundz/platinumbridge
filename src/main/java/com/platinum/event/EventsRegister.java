package com.platinum.events;

import com.platinum.Platinum;
import com.platinum.event.RewardListener;
import org.bukkit.Bukkit;

public class EventsRegister {

    private final Platinum plugin;

    public EventsRegister(Platinum plugin) {
        this.plugin = plugin;
    }

    public void registerAll() {
        Bukkit.getPluginManager().registerEvents(new RewardListener(plugin), plugin);
        plugin.getLogger().info("[PlatinumBridge] Legacy gameplay event listeners registered.");
    }
}
