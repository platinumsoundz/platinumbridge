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
    @Override public void enable(ModuleContext context) {
        Platinum plugin=(Platinum)context.plugin();
        service=new SpawnVillageService(plugin);
        if(plugin.getConfig().getBoolean("core.spawn-village.enabled",true)) {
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
