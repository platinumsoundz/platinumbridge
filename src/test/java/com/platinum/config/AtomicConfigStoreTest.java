package com.platinum.config;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class AtomicConfigStoreTest {
    @TempDir Path directory;

    @Test
    void savesValidatedConfigAndRotatesPreviousVersion() throws Exception {
        File target = file("config.yml");
        YamlConfiguration first = new YamlConfiguration();
        first.set("core.example.enabled", false);
        AtomicConfigStore.save(target, first);

        YamlConfiguration second = new YamlConfiguration();
        second.set("core.example.enabled", true);
        AtomicConfigStore.save(target, second);

        assertTrue(YamlConfiguration.loadConfiguration(target).getBoolean("core.example.enabled"));
        assertFalse(YamlConfiguration.loadConfiguration(file("config.yml.bak")).getBoolean("core.example.enabled"));
        assertFalse(file("config.yml.tmp").exists());
    }

    @Test
    void refusesToOverwriteInvalidExistingConfig() throws Exception {
        File target = file("config.yml");
        Files.writeString(target.toPath(), "core: [broken\n");
        YamlConfiguration replacement = new YamlConfiguration();
        replacement.set("core.example.enabled", true);

        assertThrows(IOException.class, () -> AtomicConfigStore.save(target, replacement));
        assertEquals("core: [broken", Files.readString(target.toPath()).trim());
        assertFalse(file("config.yml.bak").exists());
    }

    @Test
    void createsNewConfigWhenNoPreviousFileExists() throws Exception {
        File target = file("config.yml");
        YamlConfiguration configuration = new YamlConfiguration();
        configuration.set("core.example.value", 42);

        AtomicConfigStore.save(target, configuration);

        assertEquals(42, YamlConfiguration.loadConfiguration(target).getInt("core.example.value"));
        assertFalse(file("config.yml.bak").exists());
    }

    private File file(String name) { return directory.resolve(name).toFile(); }
}
