package com.platinum.core.setup;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class TestModeStoragePathsTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void liveScopePreservesHistoricalPluginDataPath() {
        Path path = TestModeStoragePaths.resolve(temporaryDirectory,
                TestModeStorageScope.live(), "atlas/discoveries.yml");

        assertEquals(temporaryDirectory.toAbsolutePath().normalize()
                .resolve("atlas").resolve("discoveries.yml"), path);
    }

    @Test
    void testScopeUsesItsOwnSessionDirectory() {
        UUID firstId = UUID.randomUUID();
        UUID secondId = UUID.randomUUID();
        Path first = TestModeStoragePaths.resolve(temporaryDirectory,
                TestModeStorageScope.test(firstId), "atlas/discoveries.yml");
        Path second = TestModeStoragePaths.resolve(temporaryDirectory,
                TestModeStorageScope.test(secondId), "atlas/discoveries.yml");
        Path live = TestModeStoragePaths.resolve(temporaryDirectory,
                TestModeStorageScope.live(), "atlas/discoveries.yml");

        assertNotEquals(first, second);
        assertNotEquals(first, live);
        assertTrue(first.startsWith(temporaryDirectory.resolve("test-" + firstId)));
        assertTrue(second.startsWith(temporaryDirectory.resolve("test-" + secondId)));
    }

    @Test
    void contentDefinitionsAndPacksUseSeparateTestSessionDirectories() {
        UUID sessionId = UUID.fromString("a3e0c22d-0f75-4f13-9a10-4a2d5c8f9e10");
        TestModeStorageScope testScope = TestModeStorageScope.test(sessionId);

        Path liveContent = TestModeStoragePaths.resolve(
                temporaryDirectory, TestModeStorageScope.live(), "content");
        Path livePacks = TestModeStoragePaths.resolve(
                temporaryDirectory, TestModeStorageScope.live(), "content-packs");
        Path testContent = TestModeStoragePaths.resolve(
                temporaryDirectory, testScope, "content");
        Path testPacks = TestModeStoragePaths.resolve(
                temporaryDirectory, testScope, "content-packs");

        assertEquals(temporaryDirectory.resolve("content"), liveContent);
        assertEquals(temporaryDirectory.resolve("content-packs"), livePacks);
        assertEquals(temporaryDirectory.resolve("test-" + sessionId).resolve("content"), testContent);
        assertEquals(temporaryDirectory.resolve("test-" + sessionId).resolve("content-packs"), testPacks);
        assertNotEquals(liveContent, testContent);
        assertNotEquals(livePacks, testPacks);
    }

    @Test
    void rejectsAbsoluteAndTraversalPaths() {
        assertThrows(IllegalArgumentException.class, () ->
                TestModeStoragePaths.resolve(temporaryDirectory,
                        TestModeStorageScope.live(), "../outside.yml"));
        assertThrows(IllegalArgumentException.class, () ->
                TestModeStoragePaths.resolve(temporaryDirectory,
                        TestModeStorageScope.test(UUID.randomUUID()), "atlas/../../outside.yml"));
        assertThrows(IllegalArgumentException.class, () ->
                TestModeStoragePaths.resolve(temporaryDirectory,
                        TestModeStorageScope.live(), temporaryDirectory.resolve("outside.yml").toString()));
        assertThrows(IllegalArgumentException.class, () ->
                TestModeStoragePaths.resolve(temporaryDirectory,
                        TestModeStorageScope.live(), " "));
    }

    @Test
    void rejectsTestScopeRootSymlinkThatEscapesPluginDataFolder() throws IOException {
        Path outside = Files.createDirectory(temporaryDirectory.resolveSibling(
                temporaryDirectory.getFileName() + "-outside"));
        Path sessionLink = temporaryDirectory.resolve("test-" + UUID.randomUUID());
        try {
            Files.createSymbolicLink(sessionLink, outside);
        } catch (UnsupportedOperationException | SecurityException | IOException unsupported) {
            assumeTrue(false, "Symbolic links are not supported in this test environment.");
        }

        assertThrows(IllegalArgumentException.class, () ->
                TestModeStoragePaths.resolve(temporaryDirectory,
                        TestModeStorageScope.test(UUID.fromString(
                                sessionLink.getFileName().toString().substring("test-".length()))),
                        "atlas/data.yml"));
    }

    @Test
    void rejectsNestedSymlinkThatEscapesTestSessionEvenForMissingTarget() throws IOException {
        UUID sessionId = UUID.randomUUID();
        Path sessionRoot = Files.createDirectory(
                temporaryDirectory.resolve("test-" + sessionId));
        Path outside = Files.createDirectory(temporaryDirectory.resolve("outside"));
        Path link = sessionRoot.resolve("redirect");
        try {
            Files.createSymbolicLink(link, outside);
        } catch (UnsupportedOperationException | SecurityException | IOException unsupported) {
            assumeTrue(false, "Symbolic links are not supported in this test environment.");
        }

        assertThrows(IllegalArgumentException.class, () ->
                TestModeStoragePaths.resolve(temporaryDirectory,
                        TestModeStorageScope.test(sessionId), "redirect/new/deep/data.yml"));
    }

    @Test
    void permitsSymlinkThatRemainsInsideSelectedTestSession() throws IOException {
        UUID sessionId = UUID.randomUUID();
        Path sessionRoot = Files.createDirectory(
                temporaryDirectory.resolve("test-" + sessionId));
        Path internal = Files.createDirectory(sessionRoot.resolve("internal"));
        Path link = sessionRoot.resolve("alias");
        try {
            Files.createSymbolicLink(link, internal);
        } catch (UnsupportedOperationException | SecurityException | IOException unsupported) {
            assumeTrue(false, "Symbolic links are not supported in this test environment.");
        }

        Path resolved = TestModeStoragePaths.resolve(temporaryDirectory,
                TestModeStorageScope.test(sessionId), "alias/new/data.yml");
        assertEquals(sessionRoot.resolve("alias/new/data.yml"), resolved);
    }

    @Test
    void pathResolutionDoesNotCreateFilesOrDirectories() {
        Path path = TestModeStoragePaths.resolve(temporaryDirectory,
                TestModeStorageScope.test(UUID.randomUUID()), "atlas/discoveries.yml");

        assertFalse(Files.exists(path));
        assertFalse(Files.exists(path.getParent()));
    }
}
