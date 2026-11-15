package com.platinum.core.explorer;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class AtlasYamlPersistenceTest {

    @TempDir
    Path temporaryDirectory;

    private AtlasYamlPersistence store(String name) {
        return new AtlasYamlPersistence(temporaryDirectory.resolve(name + ".yml"),
                1024 * 1024, name, Logger.getLogger("atlas-yaml-test"));
    }

    private static YamlConfiguration yaml(String value) {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("value", value);
        return yaml;
    }

 
    @Test
    void recoversFromSymlinkedPrimaryAndRejectsSymlinkedBackup() throws Exception {
        Path primary = temporaryDirectory.resolve("waypoints.yml");
        Path backup = temporaryDirectory.resolve("waypoints.yml.bak");
        Path outside = temporaryDirectory.resolve("outside.yml");
        Files.writeString(backup, yaml("known-good").saveToString());
        Files.writeString(outside, "external target remains untouched");
        AtlasYamlPersistence persistence = store("waypoints");
        try {
            Files.createSymbolicLink(primary, outside);
        } catch (UnsupportedOperationException | SecurityException | java.io.IOException unsupported) {
            Assumptions.assumeTrue(false, "Symbolic links are not supported in this test environment.");
            return;
        }
        assertEquals("known-good", persistence.load().getString("value"));
        persistence.save(yaml("updated"));
        assertEquals("external target remains untouched", Files.readString(outside));
        assertEquals("updated", YamlConfiguration.loadConfiguration(primary.toFile()).getString("value"));
        assertEquals("known-good", YamlConfiguration.loadConfiguration(backup.toFile()).getString("value"));

        Files.delete(backup);
        Files.createSymbolicLink(backup, outside);
        assertThrows(java.io.IOException.class, () -> store("waypoints").save(yaml("blocked")));
    }

    @Test
    void rejectsAtlasStoreInsideSymlinkedParentDirectory() throws Exception {
        Path real = temporaryDirectory.resolve("real-atlas");
        Files.createDirectory(real);
        Path linked = temporaryDirectory.resolve("linked-atlas");
        try {
            Files.createSymbolicLink(linked, real.getFileName());
        } catch (UnsupportedOperationException | SecurityException | java.io.IOException unsupported) {
            Assumptions.assumeTrue(false, "Symbolic links are not supported in this test environment.");
            return;
        }
        AtlasYamlPersistence persistence = new AtlasYamlPersistence(linked.resolve("waypoints.yml"),
                1024, "waypoints", Logger.getLogger("atlas-yaml-test"));
        assertThrows(java.io.IOException.class, persistence::load);
        assertFalse(Files.exists(real.resolve("waypoints.yml")));
    }

    @Test
    void missingPrimaryLoadsTheKnownGoodBackup() throws Exception {
        Path backup = temporaryDirectory.resolve("waypoints.yml.bak");
        Files.writeString(backup, yaml("good").saveToString());

        assertEquals("good", store("waypoints").load().getString("value"));
    }

    @Test
    void malformedPrimaryRecoversWithoutOverwritingEitherFileDuringLoad() throws Exception {
        Path primary = temporaryDirectory.resolve("discoveries.yml");
        Path backup = temporaryDirectory.resolve("discoveries.yml.bak");
        Files.writeString(primary, "value: [broken");
        String damaged = Files.readString(primary);
        Files.writeString(backup, yaml("good").saveToString());

        assertEquals("good", store("discoveries").load().getString("value"));
        assertEquals(damaged, Files.readString(primary));
        assertEquals("good", YamlConfiguration.loadConfiguration(backup.toFile()).getString("value"));
    }

    @Test
    void saveAfterRecoveryKeepsGoodBackupAndArchivesDamagedPrimary() throws Exception {
        Path primary = temporaryDirectory.resolve("rewards.yml");
        Path backup = temporaryDirectory.resolve("rewards.yml.bak");
        Files.writeString(primary, "value: [broken");
        Files.writeString(backup, yaml("good").saveToString());

        AtlasYamlPersistence store = store("rewards");
        assertEquals("good", store.load().getString("value"));
        store.save(yaml("updated"));

        assertEquals("updated", YamlConfiguration.loadConfiguration(primary.toFile()).getString("value"));
        assertEquals("good", YamlConfiguration.loadConfiguration(backup.toFile()).getString("value"));
        try (var files = Files.list(temporaryDirectory)) {
            assertTrue(files.anyMatch(path -> path.getFileName().toString().startsWith("rewards.yml.corrupt-")));
        }
    }

    @Test
    void invalidPrimaryWithoutBackupFailsClosed() throws Exception {
        Path primary = temporaryDirectory.resolve("atlas.yml");
        Files.writeString(primary, "value: [broken");

        assertThrows(java.io.IOException.class, () -> store("atlas").load());
        assertEquals("value: [broken", Files.readString(primary));
    }

    @Test
    void normalSaveRotatesThePreviouslyValidPrimaryIntoBackup() throws Exception {
        Path primary = temporaryDirectory.resolve("waypoints.yml");
        Path backup = temporaryDirectory.resolve("waypoints.yml.bak");
        Files.writeString(primary, yaml("old").saveToString());

        AtlasYamlPersistence store = store("waypoints");
        assertEquals("old", store.load().getString("value"));
        store.save(yaml("new"));

        assertEquals("old", YamlConfiguration.loadConfiguration(backup.toFile()).getString("value"));
        assertEquals("new", YamlConfiguration.loadConfiguration(primary.toFile()).getString("value"));
    }

    @Test
    void rejectsSymlinkedAtlasParentDirectory() throws Exception {
        Path real = temporaryDirectory.resolve("real");
        Files.createDirectory(real);
        Path linked = temporaryDirectory.resolve("linked");
        try {
            Files.createSymbolicLink(linked, real.getFileName());
        } catch (UnsupportedOperationException | SecurityException | java.io.IOException unsupported) {
            Assumptions.assumeTrue(false, "Symbolic links are not supported in this test environment.");
            return;
        }
        AtlasYamlPersistence persistence = new AtlasYamlPersistence(linked.resolve("waypoints.yml"),
                1024, "waypoints", Logger.getLogger("atlas-yaml-test"));

        assertThrows(java.io.IOException.class, persistence::load);
        assertThrows(java.io.IOException.class, () -> persistence.save(yaml("blocked")));
    }

    @Test
    void oversizedPrimaryCanRecoverFromAValidBackup() throws Exception {
        Path primary = temporaryDirectory.resolve("discoveries.yml");
        Path backup = temporaryDirectory.resolve("discoveries.yml.bak");
        Files.writeString(primary, "x".repeat(128));
        Files.writeString(backup, yaml("good").saveToString());

        AtlasYamlPersistence bounded = new AtlasYamlPersistence(primary, 64, "discoveries",
                Logger.getLogger("atlas-yaml-test"));
        assertEquals("good", bounded.load().getString("value"));
    }

    @Test
    void rejectsMalformedUtf8PrimaryAndPreservesItsOriginalBytes() throws Exception {
        Path primary = temporaryDirectory.resolve("malformed-atlas.yml");
        byte[] malformed = new byte[] { 'v', 'a', 'l', 'u', 'e', ':', ' ', 'o', 'k', (byte) 0xC3 };
        Files.write(primary, malformed);

        AtlasYamlPersistence persistence = new AtlasYamlPersistence(primary, 1024, "waypoints",
                Logger.getLogger("atlas-yaml-test"));
        assertThrows(java.io.IOException.class, persistence::load);
        assertArrayEquals(malformed, Files.readAllBytes(primary));
    }


}
