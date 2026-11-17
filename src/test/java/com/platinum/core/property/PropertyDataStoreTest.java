package com.platinum.core.property;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assumptions;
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
    void recoversFromSymlinkedPrimaryWithoutFollowingItAndRejectsSymlinkedBackup() throws Exception {
        Path primary = temporaryDirectory.resolve("properties.yml");
        Path backup = temporaryDirectory.resolve("properties.yml.bak");
        Path outside = temporaryDirectory.resolve("outside.yml");
        Files.writeString(backup, data("known-good").saveToString());
        Files.writeString(outside, "outside data must remain unchanged");

        try {
            Files.createSymbolicLink(primary, outside);
        } catch (UnsupportedOperationException | SecurityException | java.io.IOException unsupported) {
            Assumptions.assumeTrue(false, "Symbolic links are not supported in this test environment.");
            return;
        }

        PropertyDataStore recovered = store();
        assertEquals("known-good", recovered.load().getString("claims.example.owner"));
        recovered.save(data("updated"));
        assertEquals("outside data must remain unchanged", Files.readString(outside));
        assertEquals("updated", YamlConfiguration.loadConfiguration(primary.toFile())
                .getString("claims.example.owner"));
        assertEquals("known-good", YamlConfiguration.loadConfiguration(backup.toFile())
                .getString("claims.example.owner"));

        Files.delete(backup);
        Files.createSymbolicLink(backup, outside);
        assertThrows(java.io.IOException.class, () -> store().save(data("blocked")));
    }

    @Test
    void rejectsPropertyStoreInsideSymlinkedParentDirectory() throws Exception {
        Path real = temporaryDirectory.resolve("real-properties");
        Files.createDirectory(real);
        Path linked = temporaryDirectory.resolve("linked-properties");
        try {
            Files.createSymbolicLink(linked, real.getFileName());
        } catch (UnsupportedOperationException | SecurityException | java.io.IOException unsupported) {
            Assumptions.assumeTrue(false, "Symbolic links are not supported in this test environment.");
            return;
        }
        PropertyDataStore unsafe = new PropertyDataStore(linked.resolve("properties.yml"),
                Logger.getLogger("property-store-test"));
        assertThrows(IllegalStateException.class, unsafe::load);
        assertFalse(Files.exists(real.resolve("properties.yml")));
    }

    @Test
    void oversizedPropertyPrimaryRecoversFromBoundedBackup() throws Exception {
        Path primary = temporaryDirectory.resolve("properties.yml");
        Path backup = temporaryDirectory.resolve("properties.yml.bak");
        Files.writeString(primary, "x".repeat(16 * 1024 * 1024 + 1));
        Files.writeString(backup, data("known-good").saveToString());

        assertEquals("known-good", store().load().getString("claims.example.owner"));
        assertTrue(Files.size(primary) > 16L * 1024L * 1024L);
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
            Path archive = files.filter(path -> path.getFileName().toString()
                    .startsWith("properties.yml.corrupt-")).findFirst().orElseThrow();
            assertEquals("claims: [broken", Files.readString(archive));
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
    void refusesSymlinkedBackupTemporaryPath() throws Exception {
        Path primary = temporaryDirectory.resolve("properties.yml");
        Path backupTemporary = temporaryDirectory.resolve("properties.yml.bak.tmp");
        Path outside = temporaryDirectory.resolve("outside.yml");
        Files.writeString(primary, data("valid-primary").saveToString());
        Files.writeString(outside, "outside data must remain unchanged");
        try {
            Files.createSymbolicLink(backupTemporary, outside);
        } catch (UnsupportedOperationException | SecurityException | java.io.IOException unsupported) {
            Assumptions.assumeTrue(false, "Symbolic links are not supported in this test environment.");
            return;
        }

        PropertyDataStore safeRead = store();
        assertEquals("valid-primary", safeRead.load().getString("claims.example.owner"));
        assertThrows(java.io.IOException.class, () -> safeRead.save(data("blocked")));
        assertEquals("outside data must remain unchanged", Files.readString(outside));
        assertEquals("valid-primary", YamlConfiguration.loadConfiguration(primary.toFile())
                .getString("claims.example.owner"));
    }


    @Test
    void refusesToSaveOverBackupOnlyPropertyHistoryBeforeLoading() throws Exception {
        Path primary = temporaryDirectory.resolve("properties.yml");
        Path backup = temporaryDirectory.resolve("properties.yml.bak");
        Files.writeString(backup, data("known-good").saveToString());
        String originalBackup = Files.readString(backup);

        assertThrows(java.io.IOException.class, () -> store().save(data("replacement")));
        assertFalse(Files.exists(primary));
        assertEquals(originalBackup, Files.readString(backup));
    }

    @Test
    void cachedSnapshotReflectsTheExactValidatedYamlWrittenToDisk() throws Exception {
        PropertyDataStore store = store();
        YamlConfiguration submitted = data("persisted-owner");
        submitted.set("claims.example.members", java.util.List.of("member-one"));
        store.save(submitted);
        submitted.set("claims.example.members", java.util.List.of("member-two"));
        assertEquals(java.util.List.of("member-one"),
                store.load().getStringList("claims.example.members"));
    }

    @Test
    void savedCacheIsDetachedFromTheCallersMutableConfiguration() throws Exception {
        Path primary = temporaryDirectory.resolve("properties.yml");
        PropertyDataStore store = store();
        YamlConfiguration submitted = data("persisted-owner");

        store.save(submitted);
        submitted.set("claims.example.owner", "mutated-after-save");

        assertEquals("persisted-owner", store.load().getString("claims.example.owner"));
        assertEquals("persisted-owner", YamlConfiguration.loadConfiguration(primary.toFile())
                .getString("claims.example.owner"));
    }

    @Test
    void saveRechecksAllStoragePathsAfterCreatingParentDirectories() throws Exception {
        Path nested = temporaryDirectory.resolve("nested");
        Path primary = nested.resolve("properties.yml");
        PropertyDataStore store = new PropertyDataStore(primary, Logger.getLogger("property-store-test"));
        store.save(data("nested-owner"));
        assertEquals("nested-owner", store.load().getString("claims.example.owner"));
        assertTrue(Files.isRegularFile(primary));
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

    @Test
    void testScopeKeepsPropertyClaimsSeparateFromLiveAndOtherSessions() throws Exception {
        java.util.UUID sessionId = java.util.UUID.randomUUID();
        Path testPath = com.platinum.core.setup.TestModeStoragePaths.resolve(
                temporaryDirectory, com.platinum.core.setup.TestModeStorageScope.test(sessionId),
                "properties/properties.yml");
        Path livePath = com.platinum.core.setup.TestModeStoragePaths.resolve(
                temporaryDirectory, com.platinum.core.setup.TestModeStorageScope.live(),
                "properties/properties.yml");
        Path otherPath = com.platinum.core.setup.TestModeStoragePaths.resolve(
                temporaryDirectory, com.platinum.core.setup.TestModeStorageScope.test(java.util.UUID.randomUUID()),
                "properties/properties.yml");
        PropertyDataStore test = new PropertyDataStore(testPath, Logger.getLogger("property-test-scope"));
        PropertyDataStore live = new PropertyDataStore(livePath, Logger.getLogger("property-test-scope"));
        PropertyDataStore other = new PropertyDataStore(otherPath, Logger.getLogger("property-test-scope"));

        test.save(data("test-owner"));

        assertEquals("test-owner", test.load().getString("claims.example.owner"));
        assertNull(live.load().getString("claims.example.owner"));
        assertNull(other.load().getString("claims.example.owner"));
        assertTrue(Files.exists(temporaryDirectory.resolve("test-" + sessionId)
                .resolve("properties").resolve("properties.yml")));
    }
}
