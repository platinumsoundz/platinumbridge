package com.platinum.core.trade;

import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;

/** Lifecycle owner for secure native player-to-player item trading. */
public final class TradeModule implements PlatinumModule {

    private PlayerTradeService service;

    @Override
    public String id() {
        return "trade";
    }

    @Override
    public String displayName() {
        return "Player Trading";
    }
    @Override
    public java.util.List<com.platinum.core.module.FeatureRegistry.Definition> features() {
        return java.util.List.of(new com.platinum.core.module.FeatureRegistry.Definition(
                "trade.escrow", "core.trade.escrow-verified", java.util.List.of(), false));
    }


    @Override
    public void enable(ModuleContext context) {
        if (context.storageScope().isTest()) {
            context.markBlocked("Player trading remains disabled in Test Mode until inventory, item metadata, escrow recovery and player-data mutations are isolated.");
            return;
        }
        if (!context.isFeatureEnabled("trade.escrow")) {
            context.markBlocked(
                    "Persistent escrow has not yet passed staging restart and duplication acceptance.");
            return;
        }
        service = new PlayerTradeService(context);
        context.registerListener(service);
        context.runTaskTimer(service::expireInvitations, 20L, 20L);
        context.runTaskTimer(service::recoverOnlinePlayers, 1_200L, 1_200L);
        context.track(service);
    }

    public PlayerTradeService service() {
        if (service == null) throw new IllegalStateException("Player trading is not enabled.");
        return service;
    }
}
