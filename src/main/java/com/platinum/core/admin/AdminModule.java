package com.platinum.core.admin;

import com.platinum.Platinum;
import com.platinum.core.audit.AuditModule;
import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;

/**
 * Owns validated administrative and developer setting operations.
 */
public final class AdminModule implements PlatinumModule {

    private DeveloperSettingsService developerSettings;

    @Override
    public String id() {
        return "admin";
    }

    @Override
    public String displayName() {
        return "Admin and Developer Tools";
    }

    @Override
    public void enable(ModuleContext context) {
        Platinum plugin = (Platinum) context.plugin();
        AuditModule audit = plugin.getAuditModule();
        if (audit == null) {
            throw new IllegalStateException("Audit module must be registered before admin tools.");
        }
        developerSettings = new DeveloperSettingsService(audit.audit());
    }

    public DeveloperSettingsService developerSettings() {
        if (developerSettings == null) {
            throw new IllegalStateException("Admin module is not enabled.");
        }
        return developerSettings;
    }
}
