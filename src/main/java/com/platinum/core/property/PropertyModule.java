package com.platinum.core.property;

import com.platinum.Platinum;
import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;

/** Owns chunk-claim protection and player property homes. */
public final class PropertyModule implements PlatinumModule {
    private PropertyService service;
    @Override public String id(){return "properties";}
    @Override public String displayName(){return "Player Properties";}
    @Override public java.util.List<String> dependencies(){return java.util.List.of("profiles","audit","spawn-village","community","quests");}
    @Override public void enable(ModuleContext context){
        Platinum plugin=(Platinum)context.plugin();service=new PropertyService(plugin);
        if(plugin.getConfig().getBoolean("core.properties.enabled",true))context.registerListener(service);
    }
    public PropertyService service(){if(service==null)throw new IllegalStateException("Property module unavailable.");return service;}
}
