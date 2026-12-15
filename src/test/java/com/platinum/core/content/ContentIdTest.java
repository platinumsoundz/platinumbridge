package com.platinum.core.content;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ContentIdTest {

    @Test
    void parsesStableNamespacedId() {
        assertEquals(new ContentId("platinum", "platinum_sword"),
                ContentId.parse("platinum:platinum_sword"));
    }

    @Test
    void rejectsMalformedIds() {
        assertThrows(IllegalArgumentException.class, () -> ContentId.parse("platinum"));
        assertThrows(IllegalArgumentException.class, () -> ContentId.parse("Platinum:sword"));
        assertThrows(IllegalArgumentException.class, () -> ContentId.parse("platinum:"));
    }
}
