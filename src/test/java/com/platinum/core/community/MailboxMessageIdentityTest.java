package com.platinum.core.community;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class MailboxMessageIdentityTest {
    @Test
    void legacyIdentityIsStableForTheSameMailboxRow() {
        UUID recipient = UUID.randomUUID();
        String first = MailboxMessageIdentity.legacyId(recipient, 2, "sender", 1234L, "Hello", "Body");
        String second = MailboxMessageIdentity.legacyId(recipient, 2, "sender", 1234L, "Hello", "Body");
        assertEquals(first, second);
    }

    @Test
    void legacyIdentityIsScopedToRecipientAndOriginalPosition() {
        UUID recipient = UUID.randomUUID();
        String base = MailboxMessageIdentity.legacyId(recipient, 2, "sender", 1234L, "Hello", "Body");
        assertNotEquals(base, MailboxMessageIdentity.legacyId(UUID.randomUUID(), 2, "sender", 1234L, "Hello", "Body"));
        assertNotEquals(base, MailboxMessageIdentity.legacyId(recipient, 3, "sender", 1234L, "Hello", "Body"));
    }

    @Test
    void rejectsIncompleteLegacyRows() {
        assertThrows(IllegalArgumentException.class,
                () -> MailboxMessageIdentity.legacyId(null, 0, "sender", 1L, "Hello", "Body"));
    }
}
