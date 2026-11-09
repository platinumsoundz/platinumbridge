package com.platinum.integration;

import com.platinum.Platinum;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.plugin.RegisteredServiceProvider;

public class EconomyShopGUIBridge implements ServerBridge, Listener {
    private final Platinum plugin;
    private Economy economy;

    public EconomyShopGUIBridge(Platinum plugin) {
        this.plugin = plugin;
    }

    @Override
    public void init() {
        RegisteredServiceProvider<Economy> registration =
                Bukkit.getServer().getServicesManager().getRegistration(Economy.class);

        if (registration == null || registration.getProvider() == null) {
            plugin.getLogger().info("[Platinum] Vault economy service unavailable; mob-kill economy rewards skipped.");
            return;
        }

        this.economy = registration.getProvider();
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    @EventHandler(ignoreCancelled = true)
    public void onMobKill(EntityDeathEvent event) {
        Player killer = event.getEntity().getKiller();
        if (killer == null || economy == null) {
            return;
        }

        double reward = plugin.getRewardsManager().calculateReward(killer);
        if (!Double.isFinite(reward) || reward <= 0.0D) {
            return;
        }

        economy.depositPlayer(killer, reward);
    }

    @Override
    public void disable() {
        this.economy = null;
    }
}
