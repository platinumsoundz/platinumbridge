package com.platinum.core.integration;

import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;

import java.util.Objects;
import java.util.Optional;

/** Bukkit metadata bridge. Exposes no third-party API types to adapter code. */
public final class BukkitPluginLookup implements PluginLookup {
    private final PluginManager pluginManager;

    public BukkitPluginLookup(PluginManager pluginManager) {
        this.pluginManager = Objects.requireNonNull(pluginManager, "pluginManager");
    }

    @Override
    public Optional<PluginMetadata> find(String pluginName) {
        Plugin plugin = pluginManager.getPlugin(Objects.requireNonNull(pluginName, "pluginName"));
        if (plugin == null) {
            return Optional.empty();
        }
        return Optional.of(new PluginMetadata(
                plugin.getPluginMeta().getVersion(), plugin.isEnabled()));
    }
}
