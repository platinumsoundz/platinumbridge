package com.platinum.core.tombstone;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class TombstoneRecordTest {
    @Test
    void ownerOnlyAccessDuringFirstTenMinutesThenPublicAccess() {
        UUID owner = UUID.randomUUID();
        UUID other = UUID.randomUUID();
        long created = 1_800_000_000_000L;
        TombstoneRecord record = new TombstoneRecord(UUID.randomUUID(), owner, "Owner",
                UUID.randomUUID(), "minecraft:overworld", 10, 64, -4,
                created, "Fell from a high place", new byte[]{1, 2, 3}, false);

        assertTrue(record.mayAccess(owner, created));
        assertFalse(record.mayAccess(other, created + 599_999L));
        assertTrue(record.mayAccess(other, created + 600_000L));
        assertFalse(record.withRetrieved(true).mayAccess(owner, created));
    }


    @Test
    void accessWindowDoesNotOverflowNearMaximumTimestamp() {
        UUID owner = UUID.randomUUID();
        UUID stranger = UUID.randomUUID();
        long created = Long.MAX_VALUE - 100L;
        TombstoneRecord record = new TombstoneRecord(UUID.randomUUID(), owner, "Owner",
                UUID.randomUUID(), "minecraft:overworld", 0, 64, 0,
                created, "Unknown", new byte[]{1}, false);

        assertFalse(record.mayAccess(stranger, Long.MAX_VALUE));
        assertTrue(record.mayAccess(owner, Long.MAX_VALUE));
    }

    @Test
    void itemPayloadIsDefensivelyCopied() {
        byte[] payload = new byte[]{4, 5, 6};
        TombstoneRecord record = new TombstoneRecord(UUID.randomUUID(), UUID.randomUUID(),
                "Owner", UUID.randomUUID(), "minecraft:overworld", 0, 64, 0,
                1_800_000_000_000L, "Unknown", payload, false);
        payload[0] = 99;
        byte[] returned = record.itemPayload();
        returned[1] = 99;

        assertArrayEquals(new byte[]{4, 5, 6}, record.itemPayload());
    }
}
