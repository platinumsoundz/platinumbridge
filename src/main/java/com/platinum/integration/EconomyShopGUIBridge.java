package com.platinum.integration;

import com.platinum.Platinum;
import com.platinum.api.RewardProvider;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.plugin.RegisteredServiceProvider;

import java.util.Map;

public class EconomyShopGUIBridge implements ServerBridge, Listener, RewardProvider {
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
        plugin.getRewardsManager().registerProvider(this);
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    @Override
    public boolean shouldReward(Player player, String triggerType) {
        return economy != null && "MOB_KILL".equalsIgnoreCase(triggerType);
    }

    @Override
    public void grantRewards(Player player, Map<String, Object> context) {
        if (economy == null) {
            throw new IllegalStateException("Vault economy service is unavailable.");
        }

        Object rawValue = context.get("calculated_value");
        if (!(rawValue instanceof Number number)) {
            throw new IllegalArgumentException("Reward transaction has no numeric calculated_value.");
        }

        double reward = number.doubleValue();
        if (!Double.isFinite(reward) || reward <= 0.0D) {
            throw new IllegalArgumentException("Mob-kill reward must be a positive finite amount.");
        }

        var response = economy.depositPlayer(player, reward);
        if (response == null || !response.transactionSuccess()) {
            throw new IllegalStateException("Vault rejected the mob-kill reward transaction.");
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onMobKill(EntityDeathEvent event) {
        Player killer = event.getEntity().getKiller();
        if (killer == null || economy == null) {
            return;
        }

        String transactionId = "mob-kill:" + event.getEntity().getUniqueId();
        Map<String, Object> context = Map.of("entity_type", event.getEntityType().name());
        plugin.getRewardsManager().distributeRewards(killer, "MOB_KILL", transactionId, context);
    }

    @Override
    public void disable() {
        this.economy = null;
    }
}
