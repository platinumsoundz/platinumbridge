package com.platinum.core.quest;

import org.bukkit.plugin.java.JavaPlugin;

import java.nio.file.Path;
import java.util.logging.Logger;

/** Backwards-compatible Ender Dragon facade over the shared boss stewardship ledger. */
public final class DragonStewardshipLedger extends BossStewardshipLedger {
    public DragonStewardshipLedger(JavaPlugin plugin) {
        super(plugin, "dragon");
    }

    DragonStewardshipLedger(Path file, Logger logger) {
        super(file, logger, "dragon");
    }
}
