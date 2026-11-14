package com.platinum.core.quest;

import org.bukkit.plugin.java.JavaPlugin;

import java.nio.file.Path;
import java.util.logging.Logger;

/** World-scoped, non-rewarding stewardship for Wither defeats. */
public final class WitherStewardshipLedger extends BossStewardshipLedger {
    public WitherStewardshipLedger(JavaPlugin plugin) {
        super(plugin, "wither");
    }

    WitherStewardshipLedger(Path file, Logger logger) {
        super(file, logger, "wither");
    }
}
