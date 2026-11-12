package com.platinum.core.property;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class PropertyDataStoreTest {

    @TempDir
    Path temporaryDirectory;

    private PropertyDataStore store() {
        return new PropertyDataStore(temporaryDirectory.resolve("properties.yml"),
                Logger.getLogger("property-store-test"));
    }

    private static YamlConfiguration data(String owner) {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("claims.example.owner", owner);
        return yaml;
    }

    @Test
    void missingPrimaryRecoversFromKnownGoodBackup() throws Exception {
        Path backup = temporaryDirectory.resolve("properties.yml.bak");
        Files.writeString(backup, data("known-good").saveToString());

        assertEquals("known-good", store().load().getString("claims.example.owner"));
    }

    @Test
    void malformedPrimaryRecoversFromBackupWithoutChangingEitherFileDuringLoad() throws Exception {
        Path primary = temporaryDirectory.resolve("properties.yml");
        Path backup = temporaryDirectory.resolve("properties.yml.bak");
        Files.writeString(primary, "claims: [broken");
        String damaged = Files.readString(primary);
        Files.writeString(backup, data("known-good").saveToString());

        assertEquals("known-good", store().load().getString("claims.example.owner"));
        assertEquals(damaged, Files.readString(primary));
        assertEquals("known-good", YamlConfiguration.loadConfiguration(backup.toFile())
                .getString("claims.example.owner"));
    }

    @Test
    void savingAfterRecoveryPreservesKnownGoodBackupAndArchivesDamagedPrimary() throws Exception {
        Path primary = temporaryDirectory.resolve("properties.yml");
        Path backup = temporaryDirectory.resolve("properties.yml.bak");
        Files.writeString(primary, "claims: [broken");
        Files.writeString(backup, data("known-good").saveToString());

        PropertyDataStore store = store();
        assertEquals("known-good", store.load().getString("claims.example.owner"));
        store.save(data("updated"));

        assertEquals("updated", YamlConfiguration.loadConfiguration(primary.toFile())
                .getString("claims.example.owner"));
        assertEquals("known-good", YamlConfiguration.loadConfiguration(backup.toFile())
                .getString("claims.example.owner"));
        try (var files = Files.list(temporaryDirectory)) {
            assertTrue(files.anyMatch(path -> path.getFileName().toString()
                    .startsWith("properties.yml.corrupt-")));
        }
    }

    @Test
    void malformedPrimaryWithoutBackupFailsClosedInsteadOfReturningEmptyData() throws Exception {
        Path primary = temporaryDirectory.resolve("properties.yml");
        Files.writeString(primary, "claims: [broken");

        assertThrows(IllegalStateException.class, () -> store().load());
        assertEquals("claims: [broken", Files.readString(primary));
    }

    @Test
    void backupRotationOccursOnlyAfterAValidPrimaryHasBeenLoaded() throws Exception {
        Path primary = temporaryDirectory.resolve("properties.yml");
        Path backup = temporaryDirectory.resolve("properties.yml.bak");
        Files.writeString(primary, data("first").saveToString());

        PropertyDataStore store = store();
        assertEquals("first", store.load().getString("claims.example.owner"));
        store.save(data("second"));

        assertEquals("first", YamlConfiguration.loadConfiguration(backup.toFile())
                .getString("claims.example.owner"));
        assertEquals("second", YamlConfiguration.loadConfiguration(primary.toFile())
                .getString("claims.example.owner"));
    }
}
