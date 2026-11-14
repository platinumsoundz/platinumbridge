package com.platinum.core.world;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class ManagedWorldPathRulesTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void resolvesOnlySingleSafeChildNamesInsideManagedRoot() throws IOException {
        Path root = Files.createDirectory(temporaryDirectory.resolve("worlds"));

        var missing = ManagedWorldPathRules.resolve(root, "Resource");
        assertTrue(missing.permitted());
        assertEquals("resource", missing.worldName());
        assertEquals(root.resolve("resource"), missing.path());
        assertFalse(missing.targetExists());

        Files.createDirectory(root.resolve("resource"));
        var existing = ManagedWorldPathRules.resolve(root, "resource");
        assertTrue(existing.permitted());
        assertTrue(existing.targetExists());

        assertFalse(ManagedWorldPathRules.resolve(root, "../outside").permitted());
        assertFalse(ManagedWorldPathRules.resolve(root, "nested/world").permitted());
        assertFalse(ManagedWorldPathRules.resolve(root, "").permitted());
    }

    @Test
    void rejectsMissingUnreadableOrNonDirectoryManagedRoots() throws IOException {
        Path missing = temporaryDirectory.resolve("missing");
        assertFalse(ManagedWorldPathRules.resolve(missing, "resource").permitted());

        Path regularFile = Files.createFile(temporaryDirectory.resolve("not-a-directory"));
        assertFalse(ManagedWorldPathRules.resolve(regularFile, "resource").permitted());
        assertFalse(ManagedWorldPathRules.resolve(null, "resource").permitted());
    }

    @Test
    void rejectsSymbolicLinkRootsAndWorldTargets() throws IOException {
        Path root = Files.createDirectory(temporaryDirectory.resolve("worlds"));
        Path actual = Files.createDirectory(temporaryDirectory.resolve("actual-world"));
        Path linkedTarget = root.resolve("linked");
        try {
            Files.createSymbolicLink(linkedTarget, actual);
        } catch (UnsupportedOperationException | IOException | SecurityException unavailable) {
            assumeTrue(false, "Symbolic links are not available in this test environment.");
        }
        assertFalse(ManagedWorldPathRules.resolve(root, "linked").permitted());

        Path linkedRoot = temporaryDirectory.resolve("world-root-link");
        try {
            Files.createSymbolicLink(linkedRoot, root);
        } catch (UnsupportedOperationException | IOException | SecurityException unavailable) {
            assumeTrue(false, "Symbolic links are not available in this test environment.");
        }
        assertFalse(ManagedWorldPathRules.resolve(linkedRoot, "resource").permitted());
    }

    @Test
    void rejectsExistingNonDirectoryWorldTargets() throws IOException {
        Path root = Files.createDirectory(temporaryDirectory.resolve("worlds"));
        Files.createFile(root.resolve("resource"));
        assertFalse(ManagedWorldPathRules.resolve(root, "resource").permitted());
    }
}
