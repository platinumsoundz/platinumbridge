package com.platinum.core.population;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PopulationHostileLootServiceTest {
    @Test
    void defeatReceiptIsStableForTheSameNpcAndTimestamp() {
        UUID npc = UUID.randomUUID();
        UUID first = UUID.nameUUIDFromBytes(("platinum-hostile-loot:"
                + npc + ":1800000000000").getBytes(StandardCharsets.UTF_8));
        UUID second = UUID.nameUUIDFromBytes(("platinum-hostile-loot:"
                + npc + ":1800000000000").getBytes(StandardCharsets.UTF_8));
        UUID laterDefeat = UUID.nameUUIDFromBytes(("platinum-hostile-loot:"
                + npc + ":1800000000001").getBytes(StandardCharsets.UTF_8));

        assertEquals(first, second);
        assertNotEquals(first, laterDefeat);
    }
}
