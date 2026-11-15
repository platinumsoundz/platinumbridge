package com.platinum.core.death;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.Assumptions;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class TombstoneStoragePathsTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void allowsMissingDirectoryTreeUnderSafeParent() {
        Path missing = temporaryDirectory.resolve("data").resolve("tombstones");
        assertDoesNotThrow(() -> TombstoneStoragePaths.requireSafeDirectory(missing));
        assertFalse(Files.exists(missing));
    }

    @Test
    void rejectsSymlinkedDirectoryAncestorBeforeCreatingAnything() throws Exception {
        Path real = temporaryDirectory.resolve("real-data");
        Files.createDirectory(real);
        Path linked = temporaryDirectory.resolve("linked-data");
        try {
            Files.createSymbolicLink(linked, real.getFileName());
        } catch (UnsupportedOperationException | SecurityException | IOException unsupported) {
            Assumptions.assumeTrue(false, "Symbolic links are not supported in this test environment.");
            return;
        }

        Path requested = linked.resolve("tombstones");
        assertThrows(IOException.class, () -> TombstoneStoragePaths.requireSafeDirectory(requested));
        assertFalse(Files.exists(real.resolve("tombstones"), java.nio.file.LinkOption.NOFOLLOW_LINKS));
    }

    @Test
    void rejectsRecordPathWithSymlinkedAncestor() throws Exception {
        Path real = temporaryDirectory.resolve("real-data");
        Files.createDirectory(real);
        Path linked = temporaryDirectory.resolve("linked-data");
        try {
            Files.createSymbolicLink(linked, real.getFileName());
        } catch (UnsupportedOperationException | SecurityException | IOException unsupported) {
            Assumptions.assumeTrue(false, "Symbolic links are not supported in this test environment.");
            return;
        }

        assertThrows(IOException.class, () ->
                TombstoneStoragePaths.requireSafeFile(linked.resolve("tombstones").resolve("record.yml")));
    }

    @Test
    void rejectsExistingDirectoryWhereARecordFileIsExpected() throws Exception {
        Path record = temporaryDirectory.resolve("record.yml");
        Files.createDirectory(record);

        assertThrows(IOException.class, () -> TombstoneStoragePaths.requireSafeFile(record));
    }

    @Test
    void rejectsSymlinkedRecordFile() throws Exception {
        Path outside = temporaryDirectory.resolve("outside.yml");
        Path linked = temporaryDirectory.resolve("record.yml");
        Files.writeString(outside, "schema-version: 1\n");
        try {
            Files.createSymbolicLink(linked, outside.getFileName());
        } catch (UnsupportedOperationException | SecurityException | IOException unsupported) {
            Assumptions.assumeTrue(false, "Symbolic links are not supported in this test environment.");
            return;
        }

        assertThrows(IOException.class, () -> TombstoneStoragePaths.requireSafeFile(linked));
    }

    @Test
    void rejectsNonDirectoryAncestor() throws Exception {
        Path fileAncestor = temporaryDirectory.resolve("not-a-directory");
        Files.writeString(fileAncestor, "not a directory");

        assertThrows(IOException.class, () ->
                TombstoneStoragePaths.requireSafeDirectory(fileAncestor.resolve("tombstones")));
    }


    @Test
    void readsRegularRecordThroughBoundedNoFollowChannel() throws Exception {
        Path record = temporaryDirectory.resolve("record.yml");
        byte[] expected = "schema-version: 1\\n".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        Files.write(record, expected);

        assertArrayEquals(expected, TombstoneStoragePaths.readRegularFileNoFollow(record, 128L));
    }

    @Test
    void rejectsOversizedRecordBeforeReturningItsContents() throws Exception {
        Path record = temporaryDirectory.resolve("record.yml");
        Files.writeString(record, "schema-version: 1\\n");

        assertThrows(IOException.class,
                () -> TombstoneStoragePaths.readRegularFileNoFollow(record, 4L));
    }

    @Test
    void noFollowReaderRejectsSymlinkWithoutChangingItsExternalTarget() throws Exception {
        Path outside = temporaryDirectory.resolve("outside.yml");
        Path linked = temporaryDirectory.resolve("record.yml");
        byte[] original = "schema-version: 1\\n".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        Files.write(outside, original);
        try {
            Files.createSymbolicLink(linked, outside.getFileName());
        } catch (UnsupportedOperationException | SecurityException | IOException unsupported) {
            Assumptions.assumeTrue(false, "Symbolic links are not supported in this test environment.");
            return;
        }

        assertThrows(IOException.class,
                () -> TombstoneStoragePaths.readRegularFileNoFollow(linked, 128L));
        assertArrayEquals(original, Files.readAllBytes(outside));
    }

}
