package com.example.platinumbridgeaddon;

import com.platinum.api.PlatinumApi;
import com.platinum.api.event.PlatinumAbilityActivatedEvent;
import com.platinum.api.event.PlatinumAbilityPreActivateEvent;
import com.platinum.api.event.PlatinumQuestCompletedEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Minimal third-party extension example. It uses only the documented public
 * API and Bukkit's event system; it does not reach into Platinum internals.
 */
public final class ExampleAddon extends JavaPlugin implements Listener {

    private PlatinumApi platinum;

    @Override
    public void onEnable() {
        RegisteredServiceProvider<PlatinumApi> registration =
                getServer().getServicesManager().getRegistration(PlatinumApi.class);
        if (registration == null) {
            getLogger().warning("PlatinumBridge API is unavailable; this example needs Platinum enabled.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        platinum = registration.getProvider();
        if (platinum.version().major() != 1) {
            getLogger().warning("Unsupported PlatinumBridge API major version: "
                    + platinum.version().major());
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        getServer().getPluginManager().registerEvents(this, this);
        platinum.module("profiles").ifPresent(module ->
                getLogger().info("Connected to PlatinumBridge API " + platinum.version()
                        + "; profiles module is " + module.state() + "."));
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void beforeAbility(PlatinumAbilityPreActivateEvent event) {
        if ("movement.double_jump".equals(event.getAbilityId())
                && event.getPlayer().hasPermission("exampleaddon.block-double-jump")) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void afterAbility(PlatinumAbilityActivatedEvent event) {
        getLogger().fine(event.getPlayer().getName() + " activated " + event.getAbilityId()
                + " (cooldown " + event.getCooldownMillis() + " ms).");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void afterQuest(PlatinumQuestCompletedEvent event) {
        getLogger().info(event.getPlayer().getName() + " completed quest "
                + event.getQuestId() + " and earned " + event.getRewardExperience() + " Platinum XP.");
    }
}
