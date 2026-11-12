package com.platinum.core.shop;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ShopLedgerPersistenceTest {

    @TempDir
    Path temporaryDirectory;

    private ShopLedgerPersistence store(String name) {
        return new ShopLedgerPersistence(temporaryDirectory.resolve(name + ".yml"), name);
    }

    private static YamlConfiguration yaml(String state) {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("state", state);
        return yaml;
    }

    @Test
    void missingPrimaryLoadsBackup() throws Exception {
        Files.writeString(temporaryDirectory.resolve("orders.yml.bak"), yaml("known-good").saveToString());
        assertEquals("known-good", store("orders").load().getString("state"));
    }

    @Test
    void malformedPrimaryRecoversAndKeepsOriginalUntilSave() throws Exception {
        Path primary = temporaryDirectory.resolve("sales.yml");
        Path backup = temporaryDirectory.resolve("sales.yml.bak");
        Files.writeString(primary, "state: [broken");
        String damaged = Files.readString(primary);
        Files.writeString(backup, yaml("known-good").saveToString());

        assertEquals("known-good", store("sales").load().getString("state"));
        assertEquals(damaged, Files.readString(primary));
    }

    @Test
    void recoveredSaveArchivesCorruptPrimaryAndPreservesGoodBackup() throws Exception {
        Path primary = temporaryDirectory.resolve("sales.yml");
        Path backup = temporaryDirectory.resolve("sales.yml.bak");
        Files.writeString(primary, "state: [broken");
        Files.writeString(backup, yaml("known-good").saveToString());

        ShopLedgerPersistence store = store("sales");
        store.load();
        store.save(yaml("updated"));

        assertEquals("updated", YamlConfiguration.loadConfiguration(primary.toFile()).getString("state"));
        assertEquals("known-good", YamlConfiguration.loadConfiguration(backup.toFile()).getString("state"));
        try (var files = Files.list(temporaryDirectory)) {
            assertTrue(files.anyMatch(path -> path.getFileName().toString().startsWith("sales.yml.corrupt-")));
        }
    }

    @Test
    void malformedPrimaryWithoutBackupFailsClosed() throws Exception {
        Path primary = temporaryDirectory.resolve("orders.yml");
        Files.writeString(primary, "state: [broken");
        assertThrows(java.io.IOException.class, () -> store("orders").load());
        assertEquals("state: [broken", Files.readString(primary));
    }
}
