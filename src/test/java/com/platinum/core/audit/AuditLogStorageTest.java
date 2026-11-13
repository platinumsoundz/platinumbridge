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
}
