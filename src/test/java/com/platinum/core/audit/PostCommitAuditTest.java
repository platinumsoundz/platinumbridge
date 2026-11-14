package com.platinum.core.audit;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PostCommitAuditTest {

    @Test
    void acceptedAuditRecordReturnsTrueWithoutReportingFailure() {
        List<String> reports = new ArrayList<>();

        assertTrue(PostCommitAudit.record(() -> true, reports::add));
        assertTrue(reports.isEmpty());
    }

    @Test
    void rejectedAuditRecordReturnsFalseAndReportsIt() {
        List<String> reports = new ArrayList<>();

        assertFalse(PostCommitAudit.record(() -> false, reports::add));

        assertEquals(1, reports.size());
        assertTrue(reports.getFirst().contains("rejected"));
    }

    @Test
    void thrownAuditFailureReturnsFalseAndReportsItInsteadOfPropagating() {
        List<String> reports = new ArrayList<>();

        assertFalse(PostCommitAudit.record(() -> {
            throw new IllegalStateException("writer unavailable");
        }, reports::add));

        assertEquals(1, reports.size());
        assertTrue(reports.getFirst().contains("writer unavailable"));
    }

    @Test
    void requiresBothCallbacks() {
        assertThrows(NullPointerException.class, () -> PostCommitAudit.record(null, ignored -> { }));
        assertThrows(NullPointerException.class, () -> PostCommitAudit.record(() -> true, null));
    }
}
