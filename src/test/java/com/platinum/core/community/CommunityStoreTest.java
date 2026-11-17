package com.platinum.core.community;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class CommunityStoreTest {
    @TempDir Path directory;


    @Test
    void refusesSymlinkedTemporaryAndBackupWriteTargets() throws Exception {
        File primary = file("community.yml");
        writeYaml(primary, "guilds.example.name", "Existing");
        Path outside = directory.resolve("outside.yml");
        Files.writeString(outside, "external data remains untouched");
        Path temporary = directory.resolve("community.yml.tmp");
        Path backup = directory.resolve("community.yml.bak");
        try {
            Files.createSymbolicLink(temporary, outside);
        } catch (UnsupportedOperationException | SecurityException | IOException unsupported) {
            Assumptions.assumeTrue(false, "Symbolic links are not supported in this test environment.");
            return;
        }

        YamlConfiguration replacement = new YamlConfiguration();
        replacement.set("guilds.example.name", "Updated");
        assertThrows(IOException.class, () -> CommunityStore.save(primary, replacement));
        assertEquals("external data remains untouched", Files.readString(outside));

        Files.delete(temporary);
        Files.createSymbolicLink(backup, outside);
        assertThrows(IOException.class, () -> CommunityStore.save(primary, replacement));
        assertEquals("external data remains untouched", Files.readString(outside));
    }

    @Test
    void loadsValidPrimaryAndRecoversCorruptPrimaryFromBackup() throws Exception {
        File primary = file("community.yml");
        File backup = file("community.yml.bak");
        writeYaml(primary, "guilds.example.name", "Newer");
        writeYaml(backup, "guilds.example.name", "Recovered");
        String verifiedBackup = Files.readString(backup.toPath());
        Files.writeString(primary.toPath(), "guilds: [broken\n");

        YamlConfiguration loaded = CommunityStore.load(primary);

        assertEquals("Recovered", loaded.getString("guilds.example.name"));
        assertEquals(verifiedBackup, Files.readString(primary.toPath()));
        assertEquals(verifiedBackup, Files.readString(backup.toPath()));
        try (var files = Files.list(directory)) {
            assertTrue(files.anyMatch(path -> path.getFileName().toString()
                    .startsWith("community.yml.corrupt-")));
        }
        assertEquals("Recovered", CommunityStore.load(primary).getString("guilds.example.name"));
    }

    @Test
    void restoresMissingPrimaryFromBackup() throws Exception {
        File primary = file("community.yml");
        File backup = file("community.yml.bak");
        writeYaml(backup, "mail.example.0.subject", "Saved message");

        assertEquals("Saved message", CommunityStore.load(primary).getString("mail.example.0.subject"));
        assertTrue(primary.isFile());
    }

    @Test
    void corruptPrimaryCannotReplaceKnownGoodBackup() throws Exception {
        File primary = file("community.yml");
        File backup = file("community.yml.bak");
        Files.writeString(primary.toPath(), "broken: [yaml\n");
        writeYaml(backup, "guilds.example.name", "Known good");

        assertThrows(IOException.class, () -> CommunityStore.rotateBackup(primary));
        assertEquals("Known good", CommunityStore.load(backup).getString("guilds.example.name"));
    }


    @Test
    void rotatesOnlyValidatedPrimaryThroughForcedTemporaryBackup() throws Exception {
        File primary = file("community.yml");
        File backup = file("community.yml.bak");
        writeYaml(primary, "guilds.example.name", "Current");
        writeYaml(backup, "guilds.example.name", "Older");

        CommunityStore.rotateBackup(primary);

        assertEquals("Current", CommunityStore.load(backup).getString("guilds.example.name"));
        assertFalse(file("community.yml.bak.tmp").exists());
        assertEquals("Current", CommunityStore.load(primary).getString("guilds.example.name"));
    }

    @Test
    void refusesToOverwriteWhenBothCopiesAreInvalid() throws Exception {
        File primary = file("community.yml");
        File backup = file("community.yml.bak");
        Files.writeString(primary.toPath(), "broken: [primary\n");
        Files.writeString(backup.toPath(), "broken: [backup\n");

        assertThrows(IOException.class, () -> CommunityStore.load(primary));
        assertEquals("broken: [backup", Files.readString(backup.toPath()).trim());
    }

    @Test
    void savesNewStateAndKeepsTheLatestCommittedRecoveryCopy() throws Exception {
        File primary = file("community.yml");
        writeYaml(primary, "guilds.example.name", "Old");
        YamlConfiguration replacement = new YamlConfiguration();
        replacement.set("guilds.example.name", "New");

        CommunityStore.save(primary, replacement);

        assertEquals("New", CommunityStore.load(primary).getString("guilds.example.name"));
        assertEquals("New", CommunityStore.load(file("community.yml.bak")).getString("guilds.example.name"));
        assertFalse(file("community.yml.tmp").exists());
    }

    @Test
    void rejectsOversizedCommunityPrimaryAndRecoversFromValidBackup() throws Exception {
        File primary = file("community.yml");
        File backup = file("community.yml.bak");
        Files.writeString(primary.toPath(), "x".repeat(16 * 1024 * 1024 + 1));
        writeYaml(backup, "guilds.safe.name", "Preserved");

        YamlConfiguration recovered = CommunityStore.load(primary);

        assertEquals("Preserved", recovered.getString("guilds.safe.name"));
        assertTrue(Files.size(primary.toPath()) < 1024L);
    }

    @Test
    void recoversFromSymlinkedPrimaryWithoutTouchingItsTarget() throws Exception {
        File primary = file("symlink-primary.yml");
        File backup = file("symlink-primary.yml.bak");
        writeYaml(backup, "guilds.example.name", "Known good");
        Path outside = directory.resolve("outside.yml");
        Files.writeString(outside, "external data remains untouched");
        Files.createSymbolicLink(primary.toPath(), outside.getFileName());

        YamlConfiguration recovered = CommunityStore.load(primary);

        assertEquals("Known good", recovered.getString("guilds.example.name"));
        assertEquals("external data remains untouched", Files.readString(outside));
        assertFalse(Files.isSymbolicLink(primary.toPath()));
        assertEquals("Known good", CommunityStore.load(primary).getString("guilds.example.name"));
    }

    @Test
    void rejectsSymlinkedCommunityParentDirectory() throws Exception {
        Path real = directory.resolve("real");
        Files.createDirectory(real);
        Path linked = directory.resolve("linked");
        try {
            Files.createSymbolicLink(linked, real.getFileName());
        } catch (UnsupportedOperationException | SecurityException | IOException unsupported) {
            Assumptions.assumeTrue(false, "Symbolic links are not supported in this test environment.");
            return;
        }

        assertThrows(IOException.class,
                () -> CommunityStore.load(linked.resolve("community.yml").toFile()));
    }

    @Test
    void saveAndRestoreRecheckPathsAfterCreatingParentDirectories() throws Exception {
        Path parent = directory.resolve("nested-community");
        File primary = parent.resolve("community.yml").toFile();
        YamlConfiguration replacement = new YamlConfiguration();
        replacement.set("guilds.example.name", "New");
        CommunityStore.save(primary, replacement);
        assertEquals("New", CommunityStore.load(primary).getString("guilds.example.name"));

        Files.delete(primary.toPath());
        assertEquals("New", CommunityStore.load(primary).getString("guilds.example.name"));
        assertTrue(Files.isRegularFile(primary.toPath()));
    }

    @Test
    void emptyMissingStoreLoadsAsNewConfiguration() throws Exception {
        assertTrue(CommunityStore.load(file("community.yml")).getKeys(false).isEmpty());
    }

    private File file(String name) { return directory.resolve(name).toFile(); }

    private void writeYaml(File file, String path, String value) throws IOException {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set(path, value);
        yaml.save(file);
    }

    @Test
    void communityDocumentsAreSeparatedAcrossLiveAndTestScopes() throws Exception {
        java.util.UUID session = java.util.UUID.randomUUID();
        Path testPath = com.platinum.core.setup.TestModeStoragePaths.resolve(
                directory, com.platinum.core.setup.TestModeStorageScope.test(session),
                "community/community.yml");
        Path livePath = com.platinum.core.setup.TestModeStoragePaths.resolve(
                directory, com.platinum.core.setup.TestModeStorageScope.live(),
                "community/community.yml");
        Path otherPath = com.platinum.core.setup.TestModeStoragePaths.resolve(
                directory, com.platinum.core.setup.TestModeStorageScope.test(java.util.UUID.randomUUID()),
                "community/community.yml");
        YamlConfiguration testData = new YamlConfiguration();
        testData.set("guilds.example.name", "Test Guild");

        CommunityStore.save(testPath.toFile(), testData);

        assertEquals("Test Guild", CommunityStore.load(testPath.toFile()).getString("guilds.example.name"));
        assertNull(CommunityStore.load(livePath.toFile()).getString("guilds.example.name"));
        assertNull(CommunityStore.load(otherPath.toFile()).getString("guilds.example.name"));
        assertTrue(Files.exists(directory.resolve("test-" + session)
                .resolve("community").resolve("community.yml")));
    }
}
