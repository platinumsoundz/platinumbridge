package com.platinum.core.quest;

import com.platinum.api.event.PlatinumBossDefeatedEvent;
import com.platinum.core.setup.TestModeStorageScope;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Optional, non-rewarding Wither progression adapter.
 * Vanilla skull drops, Nether Star, beacon crafting and world changes remain vanilla-owned.
 */
public final class WitherEndgameService implements Listener, AutoCloseable {
    private final JavaPlugin plugin;
    private final WitherStewardshipLedger ledger;

    public WitherEndgameService(JavaPlugin plugin) {
        this(plugin, TestModeStorageScope.live());
    }

    public WitherEndgameService(JavaPlugin plugin, TestModeStorageScope storageScope) {
        this.plugin = java.util.Objects.requireNonNull(plugin, "plugin");
        this.ledger = new WitherStewardshipLedger(plugin, storageScope);
    }

    public boolean available() { return ledger.available(); }

    public BossStewardshipLedger.WorldSnapshot world(java.util.UUID worldId) {
        return ledger.world(worldId);
    }

    @Override public void close() { }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onBossDefeated(PlatinumBossDefeatedEvent event) {
        if (!"wither".equals(event.getBossType())) return;
        BossStewardshipLedger.Outcome outcome = ledger.recordDefeat(
                event.getWorldId(), event.getEntityId(), System.currentTimeMillis(), event.getContributions());
        if (outcome == BossStewardshipLedger.Outcome.UNAVAILABLE) {
            plugin.getLogger().warning("[Wither] Stewardship record was not committed; no Platinum reward was issued.");
        }
    }
}
