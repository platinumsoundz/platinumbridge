package com.platinum.core.audit;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class AuditRecordTest {

    @Test
    void normalizesActionAndSuppliesTimestamp() {
        AuditRecord record = new AuditRecord(null, "operator", UUID.randomUUID(),
                "PLAYER.CASH.SET", "player-123", "SUCCESS", "set by staff");

        assertNotNull(record.timestamp());
        assertEquals("player.cash.set", record.action());
    }

    @Test
    void rejectsInvalidActionIds() {
        assertThrows(IllegalArgumentException.class, () ->
                new AuditRecord(Instant.EPOCH, "operator", null,
                        "set cash!", "-", "SUCCESS", ""));
    }

    @Test
    void redactsSecretAssignmentsFromAuditDetails() {
        AuditRecord record = new AuditRecord(Instant.EPOCH, "operator", null,
                "config.change", "integration", "SUCCESS",
                "password=hunter2 token: abc123 api_key=private-value");

        assertTrue(record.details().contains("password=[REDACTED]"));
        assertTrue(record.details().contains("token: [REDACTED]"));
        assertTrue(record.details().contains("api_key=[REDACTED]"));
        assertFalse(record.details().contains("hunter2"));
        assertFalse(record.details().contains("abc123"));
        assertFalse(record.details().contains("private-value"));
    }

    @Test
    void boundsFreeTextFieldsBeforeQueueing() {
        AuditRecord record = new AuditRecord(null, "a".repeat(200), null,
                "config.change", "t".repeat(700), "s".repeat(100),
                "d".repeat(9_000));

        assertTrue(record.actor().length() <= 128);
        assertTrue(record.target().length() <= 512);
        assertTrue(record.outcome().length() <= 64);
        assertTrue(record.details().length() <= 8_192);
        assertTrue(record.details().endsWith("[truncated]"));
    }

    @Test
    void rejectsOversizedActionIds() {
        assertThrows(IllegalArgumentException.class, () ->
                new AuditRecord(Instant.EPOCH, "operator", null,
                        "a".repeat(97), "target", "SUCCESS", ""));
    }

    @Test
    void stripsLineBreaksFromMetadata() {
        AuditRecord record = new AuditRecord(Instant.EPOCH, "operator\nspoof",
                null, "player.kick", "target", "SUCCESS", "reason\nfor action");

        assertFalse(record.actor().contains("\n"));
        assertFalse(record.details().contains("\n"));
    }
}
