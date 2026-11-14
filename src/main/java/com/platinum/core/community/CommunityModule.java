package com.platinum.core.community;

import com.platinum.Platinum;
import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;

/** Owns persistent social relationships and mail. */
public final class CommunityModule implements PlatinumModule {
    private CommunityService service;
    private GuildStorageService storage;
    private FactionService factions;
    private TownNationService settlements;
    @Override public String id(){return "community";}
    @Override public String displayName(){return "Community, Guilds, Property Links and Moderation";}
    @Override public java.util.List<String> dependencies(){return java.util.List.of("profiles","audit","economy");}

    @Override
    public java.util.List<com.platinum.core.module.FeatureRegistry.Definition> features() {
        return java.util.List.of(
                new com.platinum.core.module.FeatureRegistry.Definition(
                        "community.core", "core.community.enabled", java.util.List.of(), true),
                new com.platinum.core.module.FeatureRegistry.Definition(
                        "community.teleport-requests", "core.community.teleport-requests.enabled",
                        java.util.List.of("community.core"), true),
                new com.platinum.core.module.FeatureRegistry.Definition(
                        "community.reports", "core.community.reports.enabled",
                        java.util.List.of("community.core"), true),
                new com.platinum.core.module.FeatureRegistry.Definition(
                        "community.moderation", "core.community.moderation.enabled",
                        java.util.List.of("community.core"), true)
        );
    }
    @Override public void enable(ModuleContext context){
        Platinum plugin=(Platinum)context.plugin();
        service=new CommunityService(plugin);
        storage=new GuildStorageService(plugin.getDataFolder(),service);
        factions=new FactionService(plugin);
        settlements=new TownNationService(plugin);
        if(context.isFeatureEnabled("community.core"))context.registerListener(service);
    }
    public CommunityService service(){if(service==null)throw new IllegalStateException("Community module unavailable.");return service;}
    public GuildStorageService storage(){if(storage==null)throw new IllegalStateException("Guild storage service unavailable.");return storage;}
    public FactionService factions(){if(factions==null)throw new IllegalStateException("Faction service unavailable.");return factions;}
    public TownNationService settlements(){if(settlements==null)throw new IllegalStateException("Town/nation service unavailable.");return settlements;}
}
