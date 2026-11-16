package com.platinum.core.economy;

import com.platinum.Platinum;
import com.platinum.core.audit.AuditModule;
import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;

import java.io.IOException;

/**
 * Owns the native Platinum economy. No Vault or third-party economy provider
 * is required; balances live in this plugin's data directory.
 */
public final class EconomyModule implements PlatinumModule {

    private EconomyService service;

    @Override
    public String id() {
        return "economy";
    }

    @Override
    public java.util.List<String> dependencies() {
        return java.util.List.of("audit");
    }

    @Override
    public String displayName() {
        return "Platinum Economy";
    }

    @Override
    public void enable(ModuleContext context) {
        Platinum plugin = (Platinum) context.plugin();
        if (context.storageScope().isTest()) {
            plugin.getLogger().warning("[Economy] Disabled in Test Mode until native balances, transaction receipts, audit trails, external providers and all profile-linked transfers are fully isolated.");
            return;
        }
        AuditModule auditModule = plugin.getAuditModule();
        if (auditModule == null) {
            throw new IllegalStateException("Audit module must be registered before economy.");
        }
        try {
            service = new EconomyService(auditModule.audit(), new EconomyRiskMonitor(
                    new java.math.BigDecimal(plugin.getConfig().getString(
                            "core.economy.monitor.large-transaction-threshold", "10000.00")),
                    plugin.getConfig().getInt("core.economy.monitor.rapid-transaction-limit", 8),
                    plugin.getConfig().getLong("core.economy.monitor.window-seconds", 60L)));
            service.registerProvider(new NativeEconomyProvider(plugin, context.storageScope()));
            service.selectProvider("platinum");
            plugin.getLogger().info("[Economy] Native Platinum balance store is ready.");
        } catch (IOException failure) {
            throw new IllegalStateException("Could not initialise the native Platinum economy.", failure);
        }
    }

    public EconomyService service() {
        if (service == null) {
            throw new IllegalStateException("Economy module is not enabled.");
        }
        return service;
    }
}
