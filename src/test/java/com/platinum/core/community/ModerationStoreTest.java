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
        String verifiedBackup = Files.readString(backup.toPath());

        YamlConfiguration loaded = ModerationStore.load(primary);

        assertEquals("MUTE", loaded.getString("actions.0.action"));
        assertEquals(verifiedBackup, Files.readString(primary.toPath()));
        assertEquals(verifiedBackup, Files.readString(backup.toPath()));
        try (var files = Files.list(directory)) {
            assertTrue(files.anyMatch(path -> path.getFileName().toString()
                    .startsWith("moderation.yml.corrupt-")));
        }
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

    @Test
    void savesNewStateAndRotatesPreviousValidPrimary() throws Exception {
        File primary = file("moderation.yml");
        writeYaml(primary, "actions.0.action", "WARN");
        YamlConfiguration next = new YamlConfiguration();
        next.set("actions.0.action", "MUTE");

        ModerationStore.save(primary, next);

        assertEquals("MUTE", ModerationStore.load(primary).getString("actions.0.action"));
        assertEquals("WARN", ModerationStore.load(file("moderation.yml.bak")).getString("actions.0.action"));
        assertFalse(file("moderation.yml.tmp").exists());
    }

    @Test
    void failedSaveCannotRotateCorruptPrimaryOverKnownGoodBackup() throws Exception {
        File primary = file("moderation.yml");
        File backup = file("moderation.yml.bak");
        Files.writeString(primary.toPath(), "bad: [primary\n");
        writeYaml(backup, "actions.0.action", "WARN");
        YamlConfiguration next = new YamlConfiguration();
        next.set("actions.0.action", "MUTE");

        assertThrows(IOException.class, () -> ModerationStore.save(primary, next));

        assertEquals("WARN", ModerationStore.load(backup).getString("actions.0.action"));
        assertEquals("bad: [primary", Files.readString(primary.toPath()).trim());
    }

    @Test
    void rejectsSymlinkedPrimaryAndTemporaryPaths() throws Exception {
        File target = file("target.yml");
        writeYaml(target, "safe", "yes");
        Path primaryLink = directory.resolve("primary-link.yml");
        Files.createSymbolicLink(primaryLink, target.toPath().getFileName());
        assertThrows(IOException.class, () -> ModerationStore.load(primaryLink.toFile()));

        File primary = file("temporary-link.yml");
        Path temporaryLink = directory.resolve("temporary-link.yml.tmp");
        Files.createSymbolicLink(temporaryLink, target.toPath().getFileName());
        YamlConfiguration next = new YamlConfiguration();
        next.set("safe", true);
        assertThrows(IOException.class, () -> ModerationStore.save(primary, next));
    }

    @Test
    void rejectsSymlinkedParentDirectories() throws Exception {
        Path real = directory.resolve("real");
        Files.createDirectory(real);
        Path linked = directory.resolve("linked");
        Files.createSymbolicLink(linked, real.getFileName());

        assertFalse(ModerationStore.isSafePath(linked.resolve("moderation.yml")));
        assertThrows(IOException.class, () -> ModerationStore.load(linked.resolve("moderation.yml").toFile()));
    }

    @Test
    void rejectsOversizedModerationFilesBeforeYamlParsing() throws Exception {
        File primary = file("oversized.yml");
        try (var output = Files.newOutputStream(primary.toPath())) {
            output.write(new byte[8 * 1024 * 1024 + 1]);
        }

        assertThrows(IOException.class, () -> ModerationStore.load(primary));
    }


    @Test
    void rejectsSymlinkedBackupTemporaryPath() throws Exception {
        File primary = file("backup-temp.yml");
        File target = file("outside.yml");
        writeYaml(primary, "safe", "yes");
        writeYaml(target, "external", "unchanged");
        Path backupTemporary = directory.resolve("backup-temp.yml.bak.tmp");
        Files.createSymbolicLink(backupTemporary, target.toPath().getFileName());

        YamlConfiguration next = new YamlConfiguration();
        next.set("safe", "updated");
        assertThrows(IOException.class, () -> ModerationStore.save(primary, next));
        assertEquals("unchanged", YamlConfiguration.loadConfiguration(target).getString("external"));
    }


    @Test
    void recoversFromSymlinkedPrimaryByArchivingTheLinkWithoutTouchingItsTarget() throws Exception {
        File primary = file("symlink-recovery.yml");
        File backup = file("symlink-recovery.yml.bak");
        File outside = file("outside-target.yml");
        writeYaml(backup, "actions.0.action", "MUTE");
        Files.writeString(outside.toPath(), "external target remains untouched");
        Files.createSymbolicLink(primary.toPath(), outside.toPath().getFileName());

        YamlConfiguration recovered = ModerationStore.load(primary);

        assertEquals("MUTE", recovered.getString("actions.0.action"));
        assertEquals("external target remains untouched", Files.readString(outside.toPath()));
        assertFalse(Files.isSymbolicLink(primary.toPath()));
        try (var files = Files.list(directory)) {
            assertTrue(files.anyMatch(path -> path.getFileName().toString()
                    .startsWith("symlink-recovery.yml.corrupt-")));
        }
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
