package com.platinum.core.quest;

import com.platinum.api.event.PlatinumBossDefeatedEvent;
import com.platinum.core.setup.TestModeStorageScope;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Optional, non-rewarding Ender Dragon progression adapter.
 * Vanilla drops, resummoning and End terrain remain entirely vanilla-owned.
 */
public final class DragonEndgameService implements Listener, AutoCloseable {
    private final JavaPlugin plugin;
    private final DragonStewardshipLedger ledger;

    public DragonEndgameService(JavaPlugin plugin) {
        this(plugin, TestModeStorageScope.live());
    }

    public DragonEndgameService(JavaPlugin plugin, TestModeStorageScope storageScope) {
        this.plugin = java.util.Objects.requireNonNull(plugin, "plugin");
        this.ledger = new DragonStewardshipLedger(plugin, storageScope);
    }

    public boolean available() { return ledger.available(); }

    public DragonStewardshipLedger.WorldSnapshot world(java.util.UUID worldId) {
        return ledger.world(worldId);
    }

    @Override public void close() { }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onBossDefeated(PlatinumBossDefeatedEvent event) {
        if (!"ender_dragon".equals(event.getBossType())) return;
        DragonStewardshipLedger.Outcome outcome = ledger.recordDefeat(
                event.getWorldId(), event.getEntityId(), System.currentTimeMillis(), event.getContributions());
        if (outcome == DragonStewardshipLedger.Outcome.UNAVAILABLE) {
            plugin.getLogger().warning("[Dragon] First-kill stewardship record was not committed; no Platinum reward was issued.");
        }
    }
}
