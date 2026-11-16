package com.platinum.core.audit;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class AuditLogStorageTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void startupRecoveryTruncatesOnlyAnIncompleteFinalLine() throws Exception {
        Path directory = temporaryDirectory.resolve("audit");
        Files.createDirectories(directory);
        Path file = directory.resolve("audit-2026-11-13.jsonl");
        Files.writeString(file, "{\"event\":1}\n{\"event\":2", StandardCharsets.UTF_8);

        new AuditLogStorage(directory).recover();

        assertEquals("{\"event\":1}\n", Files.readString(file, StandardCharsets.UTF_8));
    }

    @Test
    void appendAfterRecoveryKeepsEarlierCompleteLinesAndPersistsNewLine() throws Exception {
        Path directory = temporaryDirectory.resolve("audit");
        Files.createDirectories(directory);
        Path file = directory.resolve("audit-2026-11-13.jsonl");
        Files.writeString(file, "{\"event\":1}\n{\"event\":2", StandardCharsets.UTF_8);
        AuditLogStorage storage = new AuditLogStorage(directory);

        storage.recover();
        storage.append(Instant.parse("2026-11-13T12:00:00Z"), "{\"event\":3}");

        assertEquals("{\"event\":1}\n{\"event\":3}" + System.lineSeparator(),
                Files.readString(file, StandardCharsets.UTF_8));
    }

    @Test
    void rejectsOversizedAuditLineWithoutCreatingAFile() throws Exception {
        Path directory = temporaryDirectory.resolve("audit");
        AuditLogStorage storage = new AuditLogStorage(directory);
        storage.recover();

        assertThrows(java.io.IOException.class, () -> storage.append(
                Instant.parse("2026-11-13T12:00:00Z"), "x".repeat(AuditLogStorage.MAX_RECORD_BYTES)));
        try (var files = Files.list(directory)) {
            assertEquals(0L, files.count());
        }
    }

    @Test
    void auditRecordsAreSeparatedAcrossLiveAndTestScopes() throws Exception {
        java.util.UUID session = java.util.UUID.randomUUID();
        Path testDirectory = com.platinum.core.setup.TestModeStoragePaths.resolve(
                temporaryDirectory, com.platinum.core.setup.TestModeStorageScope.test(session), "audit");
        Path liveDirectory = com.platinum.core.setup.TestModeStoragePaths.resolve(
                temporaryDirectory, com.platinum.core.setup.TestModeStorageScope.live(), "audit");
        Path otherDirectory = com.platinum.core.setup.TestModeStoragePaths.resolve(
                temporaryDirectory, com.platinum.core.setup.TestModeStorageScope.test(java.util.UUID.randomUUID()),
                "audit");
        AuditLogStorage test = new AuditLogStorage(testDirectory);
        AuditLogStorage live = new AuditLogStorage(liveDirectory);
        AuditLogStorage other = new AuditLogStorage(otherDirectory);
        Instant timestamp = Instant.parse("2026-11-16T12:00:00Z");

        test.recover();
        live.recover();
        other.recover();
        test.append(timestamp, "{\"event\":\"test-only\"}");

        Path testLog = testDirectory.resolve("audit-2026-11-16.jsonl");
        Path liveLog = liveDirectory.resolve("audit-2026-11-16.jsonl");
        Path otherLog = otherDirectory.resolve("audit-2026-11-16.jsonl");
        assertTrue(Files.readString(testLog).contains("test-only"));
        assertFalse(Files.exists(liveLog));
        assertFalse(Files.exists(otherLog));
    }
}
