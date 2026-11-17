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
        assertFalse(file("config.yml.bak.tmp").exists());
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

    @Test
    void rejectsSymlinkedConfigAndTemporaryPaths() throws Exception {
        File target = file("target.yml");
        YamlConfiguration valid = new YamlConfiguration();
        valid.set("safe", true);
        valid.save(target);

        Path primaryLink = directory.resolve("primary-link.yml");
        Files.createSymbolicLink(primaryLink, target.toPath().getFileName());
        assertThrows(IOException.class, () -> AtomicConfigStore.save(primaryLink.toFile(), valid));

        File primary = file("temporary-link.yml");
        Path temporaryLink = directory.resolve("temporary-link.yml.tmp");
        Files.createSymbolicLink(temporaryLink, target.toPath().getFileName());
        assertThrows(IOException.class, () -> AtomicConfigStore.save(primary, valid));
    }

    @Test
    void rejectsSymlinkedBackupAndParentPaths() throws Exception {
        File target = file("target.yml");
        YamlConfiguration valid = new YamlConfiguration();
        valid.set("safe", true);
        valid.save(target);
        Path backupLink = directory.resolve("config.yml.bak");
        Files.createSymbolicLink(backupLink, target.toPath().getFileName());
        assertThrows(IOException.class, () -> AtomicConfigStore.save(file("config.yml"), valid));

        Path real = directory.resolve("real");
        Files.createDirectory(real);
        Path linked = directory.resolve("linked");
        Files.createSymbolicLink(linked, real.getFileName());
        assertFalse(AtomicConfigStore.isSafePath(linked.resolve("config.yml")));
    }


    @Test
    void rejectsSymlinkedBackupTemporaryPathWithoutChangingPreviousConfig() throws Exception {
        File target = file("backup-temp-link.yml");
        YamlConfiguration original = new YamlConfiguration();
        original.set("version", 1);
        original.save(target);
        Path outside = file("outside.yml").toPath();
        Files.writeString(outside, "outside remains untouched");
        Files.createSymbolicLink(directory.resolve("backup-temp-link.yml.bak.tmp"), outside.getFileName());
        YamlConfiguration replacement = new YamlConfiguration();
        replacement.set("version", 2);

        assertThrows(IOException.class, () -> AtomicConfigStore.save(target, replacement));
        assertEquals(1, YamlConfiguration.loadConfiguration(target).getInt("version"));
        assertEquals("outside remains untouched", Files.readString(outside));
    }

    @Test
    void rejectsOversizedExistingConfigBeforeParsing() throws Exception {
        File target = file("oversized.yml");
        try (var output = Files.newOutputStream(target.toPath())) {
            output.write(new byte[8 * 1024 * 1024 + 1]);
        }
        YamlConfiguration replacement = new YamlConfiguration();
        replacement.set("safe", true);

        assertThrows(IOException.class, () -> AtomicConfigStore.save(target, replacement));
    }

    private File file(String name) { return directory.resolve(name).toFile(); }
}
