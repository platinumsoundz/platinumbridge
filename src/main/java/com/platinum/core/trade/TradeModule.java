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
        // The legacy session inventory is memory-only. Fail closed even if
        // someone accidentally flips the module config on; public trading
        // must not start until durable escrow and restart recovery replace it.
        throw new IllegalStateException(
                "Player trading is intentionally unavailable until persistent two-player escrow is implemented and verified.");
    }

    public PlayerTradeService service() {
        if (service == null) throw new IllegalStateException("Player trading is not enabled.");
        return service;
    }
}
