package com.platinum.core.persistence;

import org.bukkit.configuration.file.YamlConfiguration;

/** One explicit, single-version transformation for a YAML-backed store. */
public interface SchemaMigration {
    int fromVersion();
    int toVersion();

    /**
     * Transforms the in-memory YAML document only. The caller must persist the
     * completed chain through its store's atomic write/backup procedure.
     */
    void migrate(YamlConfiguration document) throws Exception;
}
