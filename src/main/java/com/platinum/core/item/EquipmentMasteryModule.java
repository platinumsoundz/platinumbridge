package com.platinum.core.item;

import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;

/** Lifecycle owner for per-item equipment experience, perks and enchantment unlocks. */
public final class EquipmentMasteryModule implements PlatinumModule {
    private EquipmentMasteryService service;

    @Override public String id() { return "equipment-mastery"; }
    @Override public String displayName() { return "Equipment Mastery"; }
    @Override public java.util.List<String> dependencies() { return java.util.List.of("profiles", "items"); }

    @Override
    public java.util.List<com.platinum.core.module.FeatureRegistry.Definition> features() {
        return java.util.List.of(
                new com.platinum.core.module.FeatureRegistry.Definition(
                        "equipment.mastery", "core.equipment.mastery.enabled", java.util.List.of(), true),
                new com.platinum.core.module.FeatureRegistry.Definition(
                        "equipment.armor-set-bonuses", "core.equipment.armor-set-bonuses.enabled",
                        java.util.List.of(), false));
    }

    @Override
    public void enable(ModuleContext context) {
        if (context.storageScope().isTest()) {
            context.markBlocked("Equipment mastery remains disabled in Test Mode until profile XP, item PDC, inventory ownership and equipment unlocks are isolated.");
            return;
        }
        service = new EquipmentMasteryService(context.plugin());
        if (context.isFeatureEnabled("equipment.mastery")) context.registerListener(service);
    }

    public EquipmentMasteryService service() {
        if (service == null) throw new IllegalStateException("Equipment mastery module is not enabled.");
        return service;
    }
}
