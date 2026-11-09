package com.platinum.core.economy;

import com.platinum.Platinum;
import com.platinum.core.audit.AuditModule;
import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;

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
    }

    public EconomyService service() {
        if (service == null) {
            throw new IllegalStateException("Economy module is not enabled.");
        }
        return service;
    }
}
