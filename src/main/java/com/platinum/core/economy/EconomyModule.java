package com.platinum.core.economy;

import com.platinum.Platinum;
import com.platinum.core.audit.AuditModule;
import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.plugin.RegisteredServiceProvider;

/**
 * Transaction gateway. No provider is selected automatically in this phase.
 */
public final class EconomyModule implements PlatinumModule {

    private EconomyService service;

    @Override
    public String id() {
        return "economy";
    }

    @Override
    public String displayName() {
        return "Economy Transactions";
    }

    @Override
    public void enable(ModuleContext context) {
        Platinum plugin = (Platinum) context.plugin();
        AuditModule auditModule = plugin.getAuditModule();
        if (auditModule == null) {
            throw new IllegalStateException("Audit module must be registered before economy.");
        }
        service = new EconomyService(auditModule.audit());

        if (plugin.getServer().getPluginManager().getPlugin("Vault") != null) {
            RegisteredServiceProvider<Economy> registration =
                    plugin.getServer().getServicesManager().getRegistration(Economy.class);
            if (registration != null && registration.getProvider() != null) {
                service.registerProvider(new VaultEconomyProvider(registration.getProvider()));
                service.selectProvider("vault");
                plugin.getLogger().info("[Economy] Vault provider registered for core transactions.");
            } else {
                plugin.getLogger().warning("[Economy] Vault is installed but no economy provider is registered.");
            }
        }
    }

    public EconomyService service() {
        if (service == null) {
            throw new IllegalStateException("Economy module is not enabled.");
        }
        return service;
    }
}
