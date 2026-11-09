package com.platinum.core.economy;

import com.platinum.integration.VaultBridge;
import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Vault adapter. It delegates to the currently registered Vault economy
 * provider and never creates or owns a separate balance store.
 */
public final class VaultEconomyProvider implements EconomyProvider {

    private Economy economy() {
        Economy economy = VaultBridge.getEconomy();
        if (economy == null) {
            throw new IllegalStateException("Vault economy provider is unavailable.");
        }
        return economy;
    }

    private OfflinePlayer player(UUID accountId) {
        OfflinePlayer player = Bukkit.getOfflinePlayer(accountId);
        if (player == null) {
            throw new IllegalArgumentException("Unknown account: " + accountId);
        }
        return player;
    }

    @Override
    public String id() {
        return "vault";
    }

    @Override
    public BigDecimal balance(UUID accountId) {
        return BigDecimal.valueOf(economy().getBalance(player(accountId))).setScale(2,
                java.math.RoundingMode.HALF_UP);
    }

    @Override
    public boolean deposit(UUID accountId, BigDecimal amount, String reason) {
        EconomyResponse response = economy().depositPlayer(player(accountId), amount.doubleValue());
        return response != null && response.transactionSuccess();
    }

    @Override
    public boolean withdraw(UUID accountId, BigDecimal amount, String reason) {
        EconomyResponse response = economy().withdrawPlayer(player(accountId), amount.doubleValue());
        return response != null && response.transactionSuccess();
    }
}
