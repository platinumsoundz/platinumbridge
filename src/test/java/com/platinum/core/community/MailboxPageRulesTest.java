package com.platinum.core.community;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MailboxPageRulesTest {
    @Test void pagesCoverEmptyAndFullMailboxes() {
        assertEquals(1,MailboxPageRules.pageCount(0));
        assertEquals(1,MailboxPageRules.pageCount(36));
        assertEquals(2,MailboxPageRules.pageCount(37));
        assertEquals(3,MailboxPageRules.pageCount(100));
    }

    @Test void newestFirstPagesMapToUnderlyingInboxIndices() {
        assertEquals(99,MailboxPageRules.messageIndex(0,0,100));
        assertEquals(64,MailboxPageRules.messageIndex(0,35,100));
        assertEquals(63,MailboxPageRules.messageIndex(1,0,100));
        assertEquals(0,MailboxPageRules.messageIndex(2,27,100));
        assertEquals(-1,MailboxPageRules.messageIndex(2,28,100));
    }

    @Test void pageAndVisibleIndicesAreClampedSafely() {
        assertEquals(0,MailboxPageRules.clampPage(-1,100));
        assertEquals(2,MailboxPageRules.clampPage(99,100));
        assertEquals(-1,MailboxPageRules.messageIndex(0,36,100));
    }
}
