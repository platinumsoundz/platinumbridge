package com.platinum.core.setup;

import org.bukkit.configuration.ConfigurationSection;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Paper/Bukkit adapter that captures only the setup snapshot allowlist.
 * It performs read operations only; it never sets values or saves a config.
 */
public final class ServerSetupSnapshotReader {
    private ServerSetupSnapshotReader() {
    }

    public static ServerSetupSnapshot capture(ConfigurationSection configuration) {
        Objects.requireNonNull(configuration, "configuration");
        Map<String, String> captured = new LinkedHashMap<>();
        for (String path : ServerSetupSnapshot.supportedPaths()) {
            if (!configuration.contains(path)) {
                continue;
            }
            Object value = configuration.get(path);
            if (value == null) {
                throw new IllegalStateException("Setup configuration contains a null value at " + path);
            }
            if (value instanceof ConfigurationSection) {
                throw new IllegalStateException("Setup configuration path is not a scalar value: " + path);
            }
            captured.put(path, String.valueOf(value));
        }
        return new ServerSetupSnapshot(captured);
    }
}
