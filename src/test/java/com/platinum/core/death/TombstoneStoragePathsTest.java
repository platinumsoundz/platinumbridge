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
        byte[] expected = "schema-version: 1\n".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        Files.write(record, expected);

        assertArrayEquals(expected, TombstoneStoragePaths.readRegularFileNoFollow(record, 128L));
    }

    @Test
    void rejectsOversizedRecordBeforeReturningItsContents() throws Exception {
        Path record = temporaryDirectory.resolve("record.yml");
        Files.writeString(record, "schema-version: 1\n");

        assertThrows(IOException.class,
                () -> TombstoneStoragePaths.readRegularFileNoFollow(record, 4L));
    }

    @Test
    void noFollowReaderRejectsSymlinkWithoutChangingItsExternalTarget() throws Exception {
        Path outside = temporaryDirectory.resolve("outside.yml");
        Path linked = temporaryDirectory.resolve("record.yml");
        byte[] original = "schema-version: 1\n".getBytes(java.nio.charset.StandardCharsets.UTF_8);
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


    @Test
    void measuresRegularFileWithoutFollowingSymlink() throws Exception {
        Path record = temporaryDirectory.resolve("record.yml");
        Files.writeString(record, "safe-record");
        assertEquals(11L, TombstoneStoragePaths.sizeRegularFileNoFollow(record));

        Path outside = temporaryDirectory.resolve("outside.yml");
        Path linked = temporaryDirectory.resolve("linked.yml");
        Files.writeString(outside, "external");
        try {
            Files.createSymbolicLink(linked, outside.getFileName());
        } catch (UnsupportedOperationException | SecurityException | IOException unsupported) {
            Assumptions.assumeTrue(false, "Symbolic links are not supported in this test environment.");
            return;
        }
        assertThrows(IOException.class, () -> TombstoneStoragePaths.sizeRegularFileNoFollow(linked));
        assertEquals("external", Files.readString(outside));
    }

    @Test
    void copiesAndForcesRegularRecordWithoutFollowingDestinationSymlink() throws Exception {
        Path source = temporaryDirectory.resolve("source.yml");
        Path destination = temporaryDirectory.resolve("destination.yml");
        byte[] expected = "verified-record".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        Files.write(source, expected);

        TombstoneStoragePaths.copyRegularFileNoFollow(source, destination, 128L);
        assertArrayEquals(expected, Files.readAllBytes(destination));

        Path outside = temporaryDirectory.resolve("outside.yml");
        Path linked = temporaryDirectory.resolve("linked.yml");
        Files.writeString(outside, "external");
        try {
            Files.createSymbolicLink(linked, outside.getFileName());
        } catch (UnsupportedOperationException | SecurityException | IOException unsupported) {
            Assumptions.assumeTrue(false, "Symbolic links are not supported in this test environment.");
            return;
        }
        assertThrows(IOException.class,
                () -> TombstoneStoragePaths.copyRegularFileNoFollow(source, linked, 128L));
        assertEquals("external", Files.readString(outside));
    }

    @Test
    void refusesToCopyRecordAboveTheConfiguredLimit() throws Exception {
        Path source = temporaryDirectory.resolve("source.yml");
        Path destination = temporaryDirectory.resolve("destination.yml");
        Files.writeString(source, "larger-than-limit");

        assertThrows(IOException.class,
                () -> TombstoneStoragePaths.copyRegularFileNoFollow(source, destination, 4L));
        assertFalse(Files.exists(destination));
    }


    @Test
    void refusesToCopyAFileOntoItselfWithoutTruncatingIt() throws Exception {
        Path source = temporaryDirectory.resolve("same.yml");
        byte[] original = "preserve-this-record".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        Files.write(source, original);

        assertThrows(IOException.class,
                () -> TombstoneStoragePaths.copyRegularFileNoFollow(source, source, 128L));
        assertArrayEquals(original, Files.readAllBytes(source));
    }

    @Test
    void refusesToCopyAcrossHardLinkAliasesWithoutChangingEitherPath() throws Exception {
        Path source = temporaryDirectory.resolve("source-hardlink.yml");
        Path alias = temporaryDirectory.resolve("alias-hardlink.yml");
        byte[] original = "preserve-hard-linked-record".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        Files.write(source, original);
        try {
            Files.createLink(alias, source);
        } catch (UnsupportedOperationException | SecurityException | IOException unsupported) {
            Assumptions.assumeTrue(false, "Hard links are not supported in this test environment.");
            return;
        }

        assertThrows(IOException.class,
                () -> TombstoneStoragePaths.copyRegularFileNoFollow(source, alias, 128L));
        assertArrayEquals(original, Files.readAllBytes(source));
        assertArrayEquals(original, Files.readAllBytes(alias));
    }

    @Test
    void replacingHardLinkedCopyDestinationDoesNotMutateItsOtherName() throws Exception {
        Path source = temporaryDirectory.resolve("copy-source.yml");
        Path external = temporaryDirectory.resolve("unrelated-durable-file.bin");
        Path destination = temporaryDirectory.resolve("copy-destination.yml");
        byte[] replacement = "new validated snapshot".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        byte[] original = "unrelated original bytes".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        Files.write(source, replacement);
        Files.write(external, original);
        try {
            Files.createLink(destination, external);
        } catch (UnsupportedOperationException | SecurityException | IOException unsupported) {
            Assumptions.assumeTrue(false, "Hard links are not supported in this test environment.");
            return;
        }

        TombstoneStoragePaths.copyRegularFileNoFollow(source, destination, 128L);

        assertArrayEquals(replacement, Files.readAllBytes(destination));
        assertArrayEquals(original, Files.readAllBytes(external));
        assertFalse(Files.isSameFile(destination, external));
    }

    @Test
    void forcedWriteUnlinksHardLinkedTemporaryDestinationBeforeWriting() throws Exception {
        Path external = temporaryDirectory.resolve("unrelated-write-target.bin");
        Path destination = temporaryDirectory.resolve("snapshot.tmp");
        byte[] replacement = "new forced snapshot".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        byte[] original = "must remain untouched".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        Files.write(external, original);
        try {
            Files.createLink(destination, external);
        } catch (UnsupportedOperationException | SecurityException | IOException unsupported) {
            Assumptions.assumeTrue(false, "Hard links are not supported in this test environment.");
            return;
        }

        TombstoneStoragePaths.writeForcedFileNoFollow(destination, replacement);

        assertArrayEquals(replacement, Files.readAllBytes(destination));
        assertArrayEquals(original, Files.readAllBytes(external));
        assertFalse(Files.isSameFile(destination, external));
    }

}
