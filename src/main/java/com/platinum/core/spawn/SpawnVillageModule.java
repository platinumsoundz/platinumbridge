package com.platinum.core.spawn;

import com.platinum.Platinum;
import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;

/** Owns protected spawn-village editing and versioned blueprint persistence. */
public final class SpawnVillageModule implements PlatinumModule {
    private SpawnVillageService service;
    @Override public String id() { return "spawn-village"; }
    @Override public String displayName() { return "Spawn Village Builder"; }
    @Override public java.util.List<String> dependencies() { return java.util.List.of("profiles", "audit"); }
    @Override public java.util.List<com.platinum.core.module.FeatureRegistry.Definition> features() {
        return java.util.List.of(new com.platinum.core.module.FeatureRegistry.Definition(
                "spawn-village.core", "core.spawn-village.enabled", java.util.List.of(), true));
    }
    @Override public void enable(ModuleContext context) {
        Platinum plugin=(Platinum)context.plugin();
        if (context.storageScope().isTest()) {
            plugin.getLogger().warning("[Spawn Village] Disabled in Test Mode until blueprint edits, world blocks, entities and rollback state are fully isolated.");
            return;
        }
        service=new SpawnVillageService(context);
        if(context.isFeatureEnabled("spawn-village.core")) {
            context.registerListener(service);
            context.runTaskTimer(service::expireIdleSessions,20L,20L);
        }
    }
    @Override public void disable() { if(service!=null)service.shutdown(); }
    public SpawnVillageService service() {
        if(service==null) throw new IllegalStateException("Spawn village module is not enabled.");
        return service;
    }
}
