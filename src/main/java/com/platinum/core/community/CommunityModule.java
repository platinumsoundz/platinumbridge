package com.platinum.core.community;

import com.platinum.Platinum;
import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;

/** Owns persistent social relationships and mail. */
public final class CommunityModule implements PlatinumModule {
    private CommunityService service;
    @Override public String id(){return "community";}
    @Override public String displayName(){return "Community, Guilds, Property Links and Moderation";}
    @Override public java.util.List<String> dependencies(){return java.util.List.of("profiles","audit","economy");}
    @Override public void enable(ModuleContext context){
        Platinum plugin=(Platinum)context.plugin();
        service=new CommunityService(plugin);
        if(plugin.getConfig().getBoolean("core.community.enabled",true))context.registerListener(service);
    }
    public CommunityService service(){if(service==null)throw new IllegalStateException("Community module unavailable.");return service;}
}
