package com.platinum.core.quest;

import org.bukkit.plugin.java.JavaPlugin;
import com.platinum.core.setup.TestModeStorageScope;

import java.nio.file.Path;
import java.util.logging.Logger;

/** Backwards-compatible Ender Dragon facade over the shared boss stewardship ledger. */
public final class DragonStewardshipLedger extends BossStewardshipLedger {
    public DragonStewardshipLedger(JavaPlugin plugin) {
        this(plugin, TestModeStorageScope.live());
    }

    public DragonStewardshipLedger(JavaPlugin plugin, TestModeStorageScope storageScope) {
        super(plugin, "dragon", storageScope);
    }

    DragonStewardshipLedger(Path file, Logger logger) {
        super(file, logger, "dragon");
    }
}
