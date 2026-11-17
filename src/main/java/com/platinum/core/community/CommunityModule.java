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
    private CommunityDiplomacyService diplomacy;
    private Platinum plugin;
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
                        "community.party-travel", "core.community.party-travel.enabled",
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
        this.plugin = plugin;
        if(context.storageScope().isTest()) {
            context.markBlocked("Community remains disabled in Test Mode until guilds, parties, mail, moderation, faction/town state, treasury, property links and all player/economy effects are isolated.");
            return;
        }
        service=new CommunityService(context);
        storage=new GuildStorageService(plugin.getDataFolder(),service);
        factions=new FactionService(plugin);
        settlements=new TownNationService(plugin);
        diplomacy=new CommunityDiplomacyService(plugin,factions,settlements,plugin.getEconomyModule().service());
        if(context.isFeatureEnabled("community.core")){
            context.registerListener(service);
            context.runTaskTimer(()->{
                try { diplomacy.settleMonthlyPolicies(); }
                catch(RuntimeException failure){plugin.getLogger().severe("Monthly town/nation settlement could not complete safely: "+failure.getMessage());}
            },20L*60L,20L*60L*60L);
        }
    }
    public CommunityService service(){if(service==null)throw new IllegalStateException("Community module unavailable.");return service;}
    public GuildStorageService storage(){if(storage==null)throw new IllegalStateException("Guild storage service unavailable.");return storage;}
    public FactionService factions(){if(factions==null)throw new IllegalStateException("Faction service unavailable.");return factions;}
    public TownNationService settlements(){if(settlements==null)throw new IllegalStateException("Town/nation service unavailable.");return settlements;}
    public CommunityDiplomacyService diplomacy(){if(diplomacy==null)throw new IllegalStateException("Diplomacy service unavailable.");return diplomacy;}
    /** Publishes an owner-approved community/tournament announcement through shared cooldown policy. */
    public boolean announceCommunityEvent(String eventKey, String message,
            com.platinum.core.announcement.WorldAnnouncementService.Importance importance) {
        if (plugin == null || service == null || !plugin.getModuleRegistry().isFeatureEnabled("community.core")) {
            return false;
        }
        return plugin.getAnnouncementService().announceGlobal(
                "community", eventKey, importance, message);
    }
}
