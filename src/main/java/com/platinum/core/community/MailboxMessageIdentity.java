package com.platinum.core.community;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/** Stable fallback identity for mailbox rows written before message IDs existed. */
final class MailboxMessageIdentity {
    private MailboxMessageIdentity() { }

    static String legacyId(UUID recipient, int originalIndex, String sender,
                           long sentAt, String subject, String body) {
        if (recipient == null || originalIndex < 0 || sender == null || subject == null || body == null) {
            throw new IllegalArgumentException("Mailbox identity fields are required.");
        }
        String seed = recipient + ":" + originalIndex + ":" + sender + ":" + sentAt
                + ":" + subject + ":" + body;
        return UUID.nameUUIDFromBytes(seed.getBytes(StandardCharsets.UTF_8)).toString();
    }
}
