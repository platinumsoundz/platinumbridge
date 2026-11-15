package com.platinum.core.persistence;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class SafeFileIOTest {
    @TempDir Path directory;

    @Test
    void readsBoundedRegularFileWithoutChangingItsBytes() throws Exception {
        Path file = directory.resolve("source.yml");
        byte[] expected = "schema: 1\n".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        Files.write(file, expected);
        assertArrayEquals(expected, SafeFileIO.readRegularFileNoFollow(file, 64L));
        assertThrows(IOException.class, () -> SafeFileIO.readRegularFileNoFollow(file, 2L));
    }

    @Test
    void refusesSymlinkedReadSourceWithoutFollowingIt() throws Exception {
        Path outside = directory.resolve("outside.yml");
        Path link = directory.resolve("linked.yml");
        Files.writeString(outside, "external");
        try {
            Files.createSymbolicLink(link, outside.getFileName());
        } catch (UnsupportedOperationException | SecurityException | IOException unsupported) {
            Assumptions.assumeTrue(false, "Symbolic links are not supported in this test environment.");
            return;
        }
        assertThrows(IOException.class, () -> SafeFileIO.readRegularFileNoFollow(link, 64L));
        assertEquals("external", Files.readString(outside));
    }

    @Test
    void copiesAndForcesARegularFile() throws Exception {
        Path source = directory.resolve("source.yml");
        Path destination = directory.resolve("copy.yml");
        Files.writeString(source, "verified snapshot");
        SafeFileIO.copyRegularFileNoFollow(source, destination, 64L);
        assertEquals("verified snapshot", Files.readString(destination));
    }

    @Test
    void refusesSymlinkedCopyDestinationWithoutChangingExternalTarget() throws Exception {
        Path source = directory.resolve("source.yml");
        Path outside = directory.resolve("outside.yml");
        Path link = directory.resolve("linked.yml");
        Files.writeString(source, "safe source");
        Files.writeString(outside, "external target");
        try {
            Files.createSymbolicLink(link, outside.getFileName());
        } catch (UnsupportedOperationException | SecurityException | IOException unsupported) {
            Assumptions.assumeTrue(false, "Symbolic links are not supported in this test environment.");
            return;
        }
        assertThrows(IOException.class, () -> SafeFileIO.copyRegularFileNoFollow(source, link, 64L));
        assertEquals("external target", Files.readString(outside));
    }

    @Test
    void refusesOversizedAndSameFileCopies() throws Exception {
        Path source = directory.resolve("source.yml");
        Files.writeString(source, "more than four bytes");
        assertThrows(IOException.class,
                () -> SafeFileIO.copyRegularFileNoFollow(source, directory.resolve("copy.yml"), 4L));
        assertThrows(IOException.class, () -> SafeFileIO.copyRegularFileNoFollow(source, source, 64L));
        assertEquals("more than four bytes", Files.readString(source));
    }

    @Test
    void writesAndForcesBoundedSnapshotsWithoutFollowingDestinationLinks() throws Exception {
        Path destination = directory.resolve("snapshot.yml");
        SafeFileIO.writeRegularFileNoFollow(destination, "snapshot".getBytes(java.nio.charset.StandardCharsets.UTF_8), 32L);
        assertEquals("snapshot", Files.readString(destination));
        assertThrows(IOException.class, () -> SafeFileIO.writeRegularFileNoFollow(
                destination, "oversized".getBytes(java.nio.charset.StandardCharsets.UTF_8), 2L));

        Path outside = directory.resolve("outside.yml");
        Path link = directory.resolve("linked-target.yml");
        Files.writeString(outside, "external target");
        try {
            Files.createSymbolicLink(link, outside.getFileName());
        } catch (UnsupportedOperationException | SecurityException | IOException unsupported) {
            Assumptions.assumeTrue(false, "Symbolic links are not supported in this test environment.");
            return;
        }
        assertThrows(IOException.class, () -> SafeFileIO.writeRegularFileNoFollow(
                link, "unsafe".getBytes(java.nio.charset.StandardCharsets.UTF_8), 32L));
        assertEquals("external target", Files.readString(outside));
    }


    @Test
    void refusesCopyingBetweenHardLinksToTheSameFile() throws Exception {
        Path source = directory.resolve("source-hardlink.yml");
        Path alias = directory.resolve("alias-hardlink.yml");
        Files.writeString(source, "shared inode remains unchanged");
        try {
            Files.createLink(alias, source);
        } catch (UnsupportedOperationException | SecurityException | IOException unsupported) {
            Assumptions.assumeTrue(false, "Hard links are not supported in this test environment.");
            return;
        }
        assertThrows(IOException.class, () -> SafeFileIO.copyRegularFileNoFollow(source, alias, 128L));
        assertEquals("shared inode remains unchanged", Files.readString(source));
        assertEquals("shared inode remains unchanged", Files.readString(alias));
    }


    @Test
    void rejectsDirectoriesAsSnapshotSources() throws Exception {
        Path destination = directory.resolve("directory-copy.yml");
        assertThrows(IOException.class, () -> SafeFileIO.readRegularFileNoFollow(directory, 128L));
        assertThrows(IOException.class, () -> SafeFileIO.copyRegularFileNoFollow(directory, destination, 128L));
        assertFalse(Files.exists(destination));
    }


    @Test
    void refusesDirectoryAsSnapshotWriteDestination() {
        assertThrows(IOException.class, () -> SafeFileIO.writeRegularFileNoFollow(
                directory, "not-a-directory-file".getBytes(java.nio.charset.StandardCharsets.UTF_8), 64L));
    }


    @Test
    void strictUtf8DecoderRejectsMalformedAndUnmappableByteSequences() throws Exception {
        assertEquals("Platinum profile", SafeFileIO.decodeUtf8Strict(
                "Platinum profile".getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        assertThrows(IOException.class, () -> SafeFileIO.decodeUtf8Strict(
                new byte[] { 'p', 'r', 'o', 'f', 'i', 'l', 'e', (byte) 0xC3 }));
        assertThrows(IOException.class, () -> SafeFileIO.decodeUtf8Strict(null));
    }


}
