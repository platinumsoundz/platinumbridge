package com.platinum.core.marketplace;

import com.platinum.Platinum;
import com.platinum.core.community.GuildBankService;
import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;

/** Owns player listings, offers, mailbox delivery and guild treasury access. */
public final class MarketplaceModule implements PlatinumModule {
    private MarketplaceService service;
    private GuildBankService guildBank;

    @Override public String id() { return "marketplace"; }
    @Override public String displayName() { return "Player Marketplace and Guild Bank"; }
    @Override public java.util.List<String> dependencies() { return java.util.List.of("economy", "community"); }
    @Override public java.util.List<com.platinum.core.module.FeatureRegistry.Definition> features() {
        return java.util.List.of(new com.platinum.core.module.FeatureRegistry.Definition(
                "marketplace.core", "core.marketplace.enabled", java.util.List.of(), true));
    }

    @Override
    public void enable(ModuleContext context) {
        if (context.storageScope().isTest()) {
            context.markBlocked("Marketplace and Guild Bank remain disabled in Test Mode until listing escrow, mail/parcels, economy settlement, guild treasury and recovery are isolated.");
            return;
        }
        Platinum plugin = (Platinum) context.plugin();
        service = new MarketplaceService(context, plugin.getEconomyModule().service());
        guildBank = new GuildBankService(plugin, plugin.getEconomyModule().service(),
                plugin.getCommunityModule().service(), context.storageScope());
        if (!context.isFeatureEnabled("marketplace.core")) return;
        context.registerListener(service);
        context.runTaskTimer(service::tick, 1_200L, 1_200L);
    }

    public MarketplaceService service() {
        if (service == null) throw new IllegalStateException("Marketplace module is not enabled.");
        return service;
    }
    public GuildBankService guildBank() {
        if (guildBank == null) throw new IllegalStateException("Guild bank service is not enabled.");
        return guildBank;
    }
}
