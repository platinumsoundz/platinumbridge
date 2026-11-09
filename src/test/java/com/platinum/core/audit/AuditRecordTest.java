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
    void stripsLineBreaksFromMetadata() {
        AuditRecord record = new AuditRecord(Instant.EPOCH, "operator\nspoof",
                null, "player.kick", "target", "SUCCESS", "reason\nfor action");

        assertFalse(record.actor().contains("\n"));
        assertFalse(record.details().contains("\n"));
    }
}
