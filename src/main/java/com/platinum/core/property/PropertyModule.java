package com.platinum.core.property;

import com.platinum.Platinum;
import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;

/** Owns chunk-claim protection and player property homes. */
public final class PropertyModule implements PlatinumModule {
    private PropertyService service;
    @Override public String id(){return "properties";}
    @Override public String displayName(){return "Player Properties";}
    @Override public java.util.List<String> dependencies(){return java.util.List.of("profiles","audit","community");}
    @Override public java.util.List<com.platinum.core.module.FeatureRegistry.Definition> features(){
        return java.util.List.of(new com.platinum.core.module.FeatureRegistry.Definition(
                "properties.core", "core.properties.enabled", java.util.List.of(), true));
    }
    @Override public void enable(ModuleContext context){
        Platinum plugin=(Platinum)context.plugin();
        if(context.storageScope().isTest()) {
            plugin.getLogger().warning("[Properties] Disabled in Test Mode until claims, world protection, homes, furniture entities and siege state are fully isolated.");
            return;
        }
        service=new PropertyService(plugin, context.storageScope());
        if(context.isFeatureEnabled("properties.core"))context.registerListener(service);
    }
    public PropertyService service(){if(service==null)throw new IllegalStateException("Property module unavailable.");return service;}
}
