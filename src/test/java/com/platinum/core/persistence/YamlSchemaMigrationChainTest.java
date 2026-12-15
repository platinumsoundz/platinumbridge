package com.platinum.core.persistence;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class YamlSchemaMigrationChainTest {

    @Test
    void appliesContiguousMigrationsInOrderAndWritesVersionAfterEachStep() {
        YamlSchemaMigrationChain chain = new YamlSchemaMigrationChain("profiles", "schema-version", 2, 0, List.of(
                migration(0, 1, yaml -> yaml.set("player.name", "unknown")),
                migration(1, 2, yaml -> yaml.set("player.display-name", yaml.getString("player.name")))));

        YamlConfiguration yaml = new YamlConfiguration();
        var result = chain.migrate(yaml);

        assertEquals(0, result.originalVersion());
        assertEquals(2, result.currentVersion());
        assertEquals(List.of(0, 1), result.appliedFromVersions());
        assertEquals(2, yaml.getInt("schema-version"));
        assertEquals("unknown", yaml.getString("player.display-name"));
        assertTrue(result.changed());
    }

    @Test
    void currentSchemaIsANoOp() {
        YamlSchemaMigrationChain chain = new YamlSchemaMigrationChain("atlas", "schema-version", 1, 0,
                List.of(migration(0, 1, yaml -> yaml.set("migrated", true))));
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("schema-version", 1);

        var result = chain.migrate(yaml);

        assertFalse(result.changed());
        assertTrue(result.appliedFromVersions().isEmpty());
        assertEquals(1, yaml.getInt("schema-version"));
    }

    @Test
    void rejectsFutureNegativeAndMalformedSchemaVersions() {
        YamlSchemaMigrationChain chain = new YamlSchemaMigrationChain("profiles", "schema-version", 1, 0,
                List.of(migration(0, 1, yaml -> { })));
        YamlConfiguration future = new YamlConfiguration();
        future.set("schema-version", 2);
        assertThrows(YamlSchemaMigrationChain.MigrationException.class, () -> chain.migrate(future));
        YamlConfiguration negative = new YamlConfiguration();
        negative.set("schema-version", -1);
        assertThrows(YamlSchemaMigrationChain.MigrationException.class, () -> chain.migrate(negative));
        YamlConfiguration malformed = new YamlConfiguration();
        malformed.set("schema-version", "v1");
        assertThrows(YamlSchemaMigrationChain.MigrationException.class, () -> chain.migrate(malformed));
    }

    @Test
    void rejectsMissingDuplicateAndNonSequentialMigrationSteps() {
        assertThrows(IllegalArgumentException.class, () -> new YamlSchemaMigrationChain(
                "profiles", "schema-version", 2, 0, List.of(migration(0, 1, yaml -> { }))));
        assertThrows(IllegalArgumentException.class, () -> new YamlSchemaMigrationChain(
                "profiles", "schema-version", 1, 0,
                List.of(migration(0, 1, yaml -> { }), migration(0, 1, yaml -> { }))));
        assertThrows(IllegalArgumentException.class, () -> new YamlSchemaMigrationChain(
                "profiles", "schema-version", 2, 0, List.of(migration(0, 2, yaml -> { }))));
    }

    @Test
    void failedMigrationDoesNotAdvanceTheSchemaMarker() {
        YamlSchemaMigrationChain chain = new YamlSchemaMigrationChain("profiles", "schema-version", 1, 0,
                List.of(migration(0, 1, yaml -> { throw new IllegalStateException("injected"); })));
        YamlConfiguration yaml = new YamlConfiguration();
        assertThrows(YamlSchemaMigrationChain.MigrationException.class, () -> chain.migrate(yaml));
        assertEquals(0, yaml.getInt("schema-version", 0));
    }

    private static SchemaMigration migration(int from, int to,
                                               java.util.function.Consumer<YamlConfiguration> action) {
        return new SchemaMigration() {
            @Override public int fromVersion() { return from; }
            @Override public int toVersion() { return to; }
            @Override public void migrate(YamlConfiguration document) { action.accept(document); }
        };
    }
}
