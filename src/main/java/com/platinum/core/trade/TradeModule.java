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
    public void enable(ModuleContext context) {
        if (!context.plugin().getConfig().getBoolean("core.trade.escrow-verified", false)) {
            context.markBlocked(
                    "Persistent escrow has not yet passed staging restart and duplication acceptance.");
            return;
        }
        service = new PlayerTradeService(context.plugin());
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
