package com.platinum.core.world;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ResourceBlockProvenanceServiceTest {
    @Test
    void cleanupOnlyConsumesMarkersAfterTheBlockWasRemoved() {
        assertTrue(ResourceBlockProvenanceService.shouldConsumeMarker(true));
        assertFalse(ResourceBlockProvenanceService.shouldConsumeMarker(false));
    }

    @Test
    void packsLocalCoordinatesAndNegativeAndPositiveWorldHeights() {
        int belowZero = ResourceBlockProvenanceService.pack(15, -64, 2);
        int aboveZero = ResourceBlockProvenanceService.pack(0, 320, 15);

        assertTrue(belowZero >= 0);
        assertTrue(aboveZero >= 0);
        assertNotEquals(belowZero, aboveZero);
        assertEquals(-1, ResourceBlockProvenanceService.pack(16, 64, 0));
        assertEquals(-1, ResourceBlockProvenanceService.pack(0, -2_049, 0));
        assertEquals(-1, ResourceBlockProvenanceService.pack(0, 2_048, 0));
    }

    @Test
    void markerEncodingRoundTripsAndDeduplicates() {
        Set<Integer> markers = new LinkedHashSet<>(Set.of(
                ResourceBlockProvenanceService.pack(1, -64, 2),
                ResourceBlockProvenanceService.pack(15, 319, 15)));

        Set<Integer> decoded = ResourceBlockProvenanceService.decode(
                ResourceBlockProvenanceService.encode(markers));

        assertEquals(markers, decoded);
    }

    @Test
    void malformedOrOverCapacityMarkerDataFailsClosed() {
        assertNull(ResourceBlockProvenanceService.decode("not-a-marker"));
        assertNull(ResourceBlockProvenanceService.decode("1,,2"));
        assertNull(ResourceBlockProvenanceService.decode("1,1"));
        StringBuilder tooMany = new StringBuilder();
        for (int i = 0; i <= ResourceBlockProvenanceService.MAX_MARKERS_PER_CHUNK; i++) {
            if (i > 0) tooMany.append(',');
            tooMany.append(Integer.toString(i, 36));
        }
        assertNull(ResourceBlockProvenanceService.decode(tooMany.toString()));
    }

    @Test
    void markerLimitIsExplicitlyBoundedPerChunk() {
        assertEquals(2_048, ResourceBlockProvenanceService.MAX_MARKERS_PER_CHUNK);
        Set<Integer> maximum = new LinkedHashSet<>();
        for (int i = 0; i < ResourceBlockProvenanceService.MAX_MARKERS_PER_CHUNK; i++) {
            maximum.add(i);
        }
        assertEquals(maximum, ResourceBlockProvenanceService.decode(
                ResourceBlockProvenanceService.encode(maximum)));
    }

    @Test
    void emptyMarkerDataDecodesAsAnEmptySet() {
        assertTrue(ResourceBlockProvenanceService.decode(null).isEmpty());
        assertTrue(ResourceBlockProvenanceService.decode("").isEmpty());
    }
}
