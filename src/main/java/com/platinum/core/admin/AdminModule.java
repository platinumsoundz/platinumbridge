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
    public java.util.List<String> dependencies() {
        return java.util.List.of("audit");
    }

    @Override
    public String displayName() {
        return "Admin and Developer Tools";
    }

    @Override
    public void enable(ModuleContext context) {
        Platinum plugin = (Platinum) context.plugin();
        if (context.storageScope().isTest()) {
            developerSettings = null;
            plugin.getLogger().warning("[Admin] Developer settings are disabled in Test Mode because they write the shared LIVE config.yml.");
            return;
        }
        AuditModule audit = plugin.getAuditModule();
        if (audit == null) {
            throw new IllegalStateException("Audit module must be registered before admin tools.");
        }
        developerSettings = new DeveloperSettingsService(audit.audit(), plugin.getDiagnosticService(), plugin.getCapabilityService());

        registerDoubleSetting(plugin, "movement.double-jump.base-height",
                "mechanics.double-jump.base-height", 0.1D, 3.0D,
                "Double-jump vertical strength (0.1–3.0).", true);
        registerDoubleSetting(plugin, "movement.air-dash.multiplier",
                "mechanics.air-dash.multiplier", 0.1D, 5.0D,
                "Air-dash horizontal multiplier (0.1–5.0).", true);
        registerDoubleSetting(plugin, "movement.combat-roll.multiplier",
                "mechanics.combat-roll.multiplier", 0.1D, 5.0D,
                "Combat-roll horizontal multiplier (0.1–5.0).", true);
    }

    private void registerDoubleSetting(Platinum plugin, String id, String path,
                                       double minimum, double maximum, String description,
                                       boolean confirmationRequired) {
        double configured = plugin.getConfig().getDouble(path);
        double current = Double.isFinite(configured)
                ? Math.max(minimum, Math.min(maximum, configured)) : minimum;
        developerSettings.register(new SettingDefinition<>(id, Double.class, current,
                value -> Double.isFinite(value) && value >= minimum && value <= maximum,
                confirmationRequired, description), value -> {
            double previous = plugin.getConfig().getDouble(path);
            plugin.getConfig().set(path, value);
            try {
                plugin.saveConfig();
            } catch (RuntimeException failure) {
                plugin.getConfig().set(path, previous);
                throw failure;
            }
        });
    }

    public DeveloperSettingsService developerSettings() {
        if (developerSettings == null) {
            throw new IllegalStateException("Admin module is not enabled.");
        }
        return developerSettings;
    }
}
