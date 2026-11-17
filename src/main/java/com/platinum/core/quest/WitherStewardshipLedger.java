package com.platinum.core.quest;

import org.bukkit.plugin.java.JavaPlugin;
import com.platinum.core.setup.TestModeStorageScope;

import java.nio.file.Path;
import java.util.logging.Logger;

/** World-scoped, non-rewarding stewardship for Wither defeats. */
public final class WitherStewardshipLedger extends BossStewardshipLedger {
    public WitherStewardshipLedger(JavaPlugin plugin) {
        this(plugin, TestModeStorageScope.live());
    }

    public WitherStewardshipLedger(JavaPlugin plugin, TestModeStorageScope storageScope) {
        super(plugin, "wither", storageScope);
    }

    WitherStewardshipLedger(Path file, Logger logger) {
        super(file, logger, "wither");
    }
}
