package com.platinum.core.community;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ModerationStoreTest {
    @TempDir Path directory;

    @Test
    void loadsValidPrimary() throws Exception {
        File primary = file("moderation.yml");
        writeYaml(primary, "actions.0.action", "WARN");

        YamlConfiguration loaded = ModerationStore.load(primary);

        assertEquals("WARN", loaded.getString("actions.0.action"));
    }

    @Test
    void recoversCorruptPrimaryFromValidBackupAndRestoresPrimary() throws Exception {
        File primary = file("moderation.yml");
        File backup = file("moderation.yml.bak");
        Files.writeString(primary.toPath(), "actions: [broken\n");
        writeYaml(backup, "actions.0.action", "MUTE");

        YamlConfiguration loaded = ModerationStore.load(primary);

        assertEquals("MUTE", loaded.getString("actions.0.action"));
        assertEquals("MUTE", ModerationStore.load(primary).getString("actions.0.action"));
    }

    @Test
    void restoresMissingPrimaryFromValidBackup() throws Exception {
        File primary = file("moderation.yml");
        File backup = file("moderation.yml.bak");
        writeYaml(backup, "actions.0.action", "KICK");

        YamlConfiguration loaded = ModerationStore.load(primary);

        assertTrue(primary.isFile());
        assertEquals("KICK", loaded.getString("actions.0.action"));
    }

    @Test
    void corruptPrimaryCannotOverwriteKnownGoodBackup() throws Exception {
        File primary = file("moderation.yml");
        File backup = file("moderation.yml.bak");
        Files.writeString(primary.toPath(), "not: [valid\n");
        writeYaml(backup, "actions.0.action", "TEMPBAN");

        assertThrows(IOException.class, () -> ModerationStore.rotateBackup(primary));
        assertEquals("TEMPBAN", ModerationStore.load(backup).getString("actions.0.action"));
    }

    @Test
    void refusesRecoveryWhenBothPrimaryAndBackupAreInvalid() throws Exception {
        File primary = file("moderation.yml");
        File backup = file("moderation.yml.bak");
        Files.writeString(primary.toPath(), "bad: [primary\n");
        Files.writeString(backup.toPath(), "bad: [backup\n");

        assertThrows(IOException.class, () -> ModerationStore.load(primary));
        assertEquals("bad: [backup", Files.readString(backup.toPath()).trim());
    }

    @Test
    void missingPrimaryAndBackupProduceAnEmptyStore() throws Exception {
        File primary = file("moderation.yml");

        assertTrue(ModerationStore.load(primary).getKeys(false).isEmpty());
    }

    private File file(String name) {
        return directory.resolve(name).toFile();
    }

    private void writeYaml(File file, String path, String value) throws IOException {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set(path, value);
        yaml.save(file);
    }
}
