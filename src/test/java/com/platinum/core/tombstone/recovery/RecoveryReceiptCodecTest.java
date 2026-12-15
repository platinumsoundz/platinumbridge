package com.platinum.core.tombstone.recovery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Authored tests for the receipt record codec. Pure Java: no
 * Paper/Bukkit runtime needed. Evidence level: implemented
 * (unverified) until run under the Gradle test task on Java 25.
 */
class RecoveryReceiptCodecTest {

    private static final String HASH = "a".repeat(64);
    private static final UUID OP = UUID.fromString("00000000-0000-4000-8000-000000000001");
    private static final UUID TOMBSTONE = UUID.fromString("00000000-0000-4000-8000-000000000002");
    private static final UUID OWNER = UUID.fromString("00000000-0000-4000-8000-000000000003");

    private static RecoveryMailboxReceipt receipt(RecoveryDeliveryState state) {
        return new RecoveryMailboxReceipt(OP, TOMBSTONE, OWNER, HASH, 128,
                1_000L, state, 2_000L);
    }

    @Test
    void roundTripsEveryStateExactly() {
        for (RecoveryDeliveryState state : RecoveryDeliveryState.values()) {
            RecoveryMailboxReceipt original = receipt(state);
            String record = RecoveryReceiptCodec.encode(original);
            assertTrue(record.startsWith("PB-RCPT/1|"));
            assertTrue(record.length() <= RecoveryReceiptCodec.MAX_RECORD_CHARS);
            assertEquals(original, RecoveryReceiptCodec.decode(record));
            // Encoding is deterministic: same receipt, same record.
            assertEquals(record, RecoveryReceiptCodec.encode(original));
        }
    }

    @Test
    void rejectsTamperedTruncatedAndOversizeRecords() {
        String record = RecoveryReceiptCodec.encode(receipt(RecoveryDeliveryState.PENDING));
        // Flip the payload size: checksum must catch it.
        String tampered = record.replace("|128|", "|129|");
        assertThrows(IllegalArgumentException.class,
                () -> RecoveryReceiptCodec.decode(tampered));
        // State escalation PENDING -> ACKNOWLEDGED must not parse.
        String escalated = record.replace("PENDING", "ACKNOWLEDGED");
        assertThrows(IllegalArgumentException.class,
                () -> RecoveryReceiptCodec.decode(escalated));
        assertThrows(IllegalArgumentException.class,
                () -> RecoveryReceiptCodec.decode(record.substring(0, record.length() - 1)));
        assertThrows(IllegalArgumentException.class,
                () -> RecoveryReceiptCodec.decode(record + "\n" + record));
        assertThrows(IllegalArgumentException.class,
                () -> RecoveryReceiptCodec.decode("x".repeat(RecoveryReceiptCodec.MAX_RECORD_CHARS + 1)));
        assertThrows(IllegalArgumentException.class, () -> RecoveryReceiptCodec.decode(null));
        assertThrows(IllegalArgumentException.class, () -> RecoveryReceiptCodec.decode(""));
    }

    @Test
    void rejectsUnknownSchemaEvenWithValidChecksumShape() {
        String record = RecoveryReceiptCodec.encode(receipt(RecoveryDeliveryState.PENDING));
        String future = "PB-RCPT/2" + record.substring("PB-RCPT/1".length());
        assertThrows(IllegalArgumentException.class,
                () -> RecoveryReceiptCodec.decode(future));
    }
}
