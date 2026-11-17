package com.platinum.core.spawn;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.Assumptions;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class SpawnVillageBlueprintStorageTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void missingPrimaryAndBackupReturnAnEmptyBlueprint() throws Exception {
        Path primary = temporaryDirectory.resolve("blueprints.yml");
        Path backup = temporaryDirectory.resolve("blueprints.yml.bak");

        YamlConfiguration loaded = SpawnVillageBlueprintStorage.load(primary, backup);

        assertEquals(0, loaded.getInt("latest-version"));
        assertFalse(Files.exists(primary));
    }

    @Test
    void savesAndLoadsAValidatedBlueprintAtomically() throws Exception {
        Path primary = temporaryDirectory.resolve("blueprints.yml");
        Path backup = temporaryDirectory.resolve("blueprints.yml.bak");

        SpawnVillageBlueprintStorage.save(primary, backup, blueprint(1, "minecraft:stone"));

        assertEquals(1, SpawnVillageBlueprintStorage.load(primary, backup).getInt("latest-version"));
        assertTrue(Files.isRegularFile(primary));
    }

    @Test
    void restoresVerifiedBackupWhenPrimaryYamlIsCorruptAndPreservesDamagedFile() throws Exception {
        Path primary = temporaryDirectory.resolve("blueprints.yml");
        Path backup = temporaryDirectory.resolve("blueprints.yml.bak");
        SpawnVillageBlueprintStorage.save(primary, backup, blueprint(1, "minecraft:stone"));
        SpawnVillageBlueprintStorage.backup(primary, backup);
        SpawnVillageBlueprintStorage.save(primary, backup, blueprint(2, "minecraft:dirt"));
        Files.writeString(primary, "latest-version: [broken");

        YamlConfiguration recovered = SpawnVillageBlueprintStorage.load(primary, backup);

        assertEquals(1, recovered.getInt("latest-version"));
        assertEquals("minecraft:stone", recovered.getMapList("versions.1.blocks").getFirst().get("data"));
        assertEquals(1, SpawnVillageBlueprintStorage.load(primary, backup).getInt("latest-version"));
        try (var files = Files.list(temporaryDirectory)) {
            assertTrue(files.anyMatch(path -> path.getFileName().toString().startsWith("blueprints.yml.corrupt-")));
        }
    }

    @Test
    void refusesToOverwriteGoodBackupFromCorruptPrimary() throws Exception {
        Path primary = temporaryDirectory.resolve("blueprints.yml");
        Path backup = temporaryDirectory.resolve("blueprints.yml.bak");
        SpawnVillageBlueprintStorage.save(primary, backup, blueprint(1, "minecraft:stone"));
        SpawnVillageBlueprintStorage.backup(primary, backup);
        SpawnVillageBlueprintStorage.save(primary, backup, blueprint(2, "minecraft:dirt"));
        byte[] knownGoodBackup = Files.readAllBytes(backup);
        Files.writeString(primary, "latest-version: [broken");

        assertThrows(IOException.class, () -> SpawnVillageBlueprintStorage.backup(primary, backup));
        assertArrayEquals(knownGoodBackup, Files.readAllBytes(backup));
    }

    @Test
    void failsClosedWhenBothPrimaryAndBackupAreInvalidWithoutDeletingEither() throws Exception {
        Path primary = temporaryDirectory.resolve("blueprints.yml");
        Path backup = temporaryDirectory.resolve("blueprints.yml.bak");
        byte[] primaryBytes = "latest-version: [bad-primary".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        byte[] backupBytes = "latest-version: [bad-backup".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        Files.write(primary, primaryBytes);
        Files.write(backup, backupBytes);

        assertThrows(IOException.class, () -> SpawnVillageBlueprintStorage.load(primary, backup));

        assertArrayEquals(primaryBytes, Files.readAllBytes(primary));
        assertArrayEquals(backupBytes, Files.readAllBytes(backup));
    }

    @Test
    void explicitRestorePreservesCurrentPrimaryAndRestoresBackup() throws Exception {
        Path primary = temporaryDirectory.resolve("blueprints.yml");
        Path backup = temporaryDirectory.resolve("blueprints.yml.bak");
        SpawnVillageBlueprintStorage.save(primary, backup, blueprint(1, "minecraft:stone"));
        SpawnVillageBlueprintStorage.backup(primary, backup);
        SpawnVillageBlueprintStorage.save(primary, backup, blueprint(2, "minecraft:dirt"));

        SpawnVillageBlueprintStorage.restore(backup, primary);

        assertEquals(1, SpawnVillageBlueprintStorage.load(primary, backup).getInt("latest-version"));
        try (var files = Files.list(temporaryDirectory)) {
            assertTrue(files.anyMatch(path -> path.getFileName().toString().startsWith("blueprints.yml.pre-restore-")));
        }
    }

    @Test
    void rejectsSymlinkedStorageAncestorBeforeCreatingDirectory() throws Exception {
        Path real = temporaryDirectory.resolve("real-data");
        Files.createDirectory(real);
        Path linked = temporaryDirectory.resolve("linked-data");
        try {
            Files.createSymbolicLink(linked, real.getFileName());
        } catch (UnsupportedOperationException | SecurityException | IOException unsupported) {
            Assumptions.assumeTrue(false, "Symbolic links are not supported in this test environment.");
            return;
        }

        Path primary = linked.resolve("spawn-village").resolve("blueprints.yml");
        Path backup = linked.resolve("spawn-village").resolve("blueprints.yml.bak");
        assertThrows(IOException.class, () -> SpawnVillageBlueprintStorage.save(primary, backup,
                blueprint(1, "minecraft:stone")));
        assertFalse(Files.exists(real.resolve("spawn-village"), java.nio.file.LinkOption.NOFOLLOW_LINKS));
    }


    @Test
    void rejectsNonIntegerLatestVersionInsteadOfTreatingItAsEmpty() throws Exception {
        Path primary = temporaryDirectory.resolve("blueprints.yml");
        Path backup = temporaryDirectory.resolve("blueprints.yml.bak");
        Files.writeString(primary, "latest-version: not-a-number\n");

        assertThrows(IOException.class, () -> SpawnVillageBlueprintStorage.load(primary, backup));
        assertTrue(Files.exists(primary));
    }

    @Test
    void rejectsVersionHistoryWithoutAValidLatestVersion() throws Exception {
        Path primary = temporaryDirectory.resolve("blueprints.yml");
        Path backup = temporaryDirectory.resolve("blueprints.yml.bak");
        Files.writeString(primary, "versions:\n  1:\n    blocks: []\n");

        assertThrows(IOException.class, () -> SpawnVillageBlueprintStorage.load(primary, backup));
        assertTrue(Files.exists(primary));
    }


    @Test
    void rejectsNonDirectoryAncestorBeforeCreatingBlueprintStorage() throws Exception {
        Path fileAncestor = temporaryDirectory.resolve("not-a-directory");
        Files.writeString(fileAncestor, "not a directory");
        Path primary = fileAncestor.resolve("spawn-village").resolve("blueprints.yml");
        Path backup = fileAncestor.resolve("spawn-village").resolve("blueprints.yml.bak");

        assertThrows(IOException.class, () -> SpawnVillageBlueprintStorage.save(primary, backup,
                blueprint(1, "minecraft:stone")));
        assertFalse(Files.exists(temporaryDirectory.resolve("not-a-directory").resolve("spawn-village"),
                java.nio.file.LinkOption.NOFOLLOW_LINKS));
    }


    @Test
    void rejectsSymlinkedBlueprintBackupTemporaryBeforeCreatingPrimary() throws Exception {
        Path primary = temporaryDirectory.resolve("blueprints.yml");
        Path backup = temporaryDirectory.resolve("blueprints.yml.bak");
        Path backupTemporary = temporaryDirectory.resolve("blueprints.yml.bak.tmp");
        Path outside = temporaryDirectory.resolve("outside-target");
        Files.writeString(outside, "external target remains untouched");
        try {
            Files.createSymbolicLink(backupTemporary, outside.getFileName());
        } catch (UnsupportedOperationException | SecurityException | IOException unsupported) {
            Assumptions.assumeTrue(false, "Symbolic links are not supported in this test environment.");
            return;
        }

        assertThrows(IOException.class, () -> SpawnVillageBlueprintStorage.save(primary, backup,
                blueprint(1, "minecraft:stone")));
        assertFalse(Files.exists(primary));
        assertEquals("external target remains untouched", Files.readString(outside));
    }

    private static YamlConfiguration blueprint(int version, String blockData) {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("latest-version", version);
        yaml.set("versions." + version + ".blocks",
                List.of(Map.of("x", 0, "y", 0, "z", 0, "data", blockData)));
        return yaml;
    }
}
