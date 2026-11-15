package com.platinum.core.feedback;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class FeedbackCentreStorageRulesTest {

    @Test
    void countsOnlyCompleteNewlineTerminatedRecords() throws Exception {
        assertEquals(0L, FeedbackCentre.countCompleteRecords(new byte[0]));
        assertEquals(2L, FeedbackCentre.countCompleteRecords(
                "first\\nsecond\\n".getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void rejectsAnIncompleteFinalFeedbackRecord() {
        assertThrows(IOException.class, () -> FeedbackCentre.countCompleteRecords(
                "first\\npartial".getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void rejectsMalformedUtf8InsteadOfReplacingIt() {
        assertThrows(IOException.class,
                () -> FeedbackCentre.decodeUtf8Strict(new byte[] { (byte) 0xC3 }));
    }

    @Test
    void decodesValidUtf8FeedbackWithoutChangingIt() throws Exception {
        String expected = "A calm world, with good quests 🌟";
        assertEquals(expected, FeedbackCentre.decodeUtf8Strict(expected.getBytes(StandardCharsets.UTF_8)));
    }
}
