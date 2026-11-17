package com.platinum.core.audit;

import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;

/**
 * Owns the append-only audit writer used by admin, developer and economy tools.
 */
public final class AuditModule implements PlatinumModule {

    private AuditLogService audit;

    @Override
    public String id() {
        return "audit";
    }

    @Override
    public String displayName() {
        return "Audit Log";
    }

    @Override
    public void enable(ModuleContext context) {
        audit = context.track(new AuditLogService(context.plugin(), context.diagnostics(), context.storageScope()));
    }

    public AuditLogService audit() {
        if (audit == null) {
            throw new IllegalStateException("Audit module is not enabled.");
        }
        return audit;
    }
}
