package com.platinum.core.world;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class WorldProfileContextTest {

    @Test
    void contextResolvesWorldSpecificOwnershipWithoutChangingRegistry() {
        WorldProfile profile = new WorldProfile("platinum", WorldProfile.Kind.PLATINUM);
        FeatureOwnershipRegistry ownership = new FeatureOwnershipRegistry(List.of(
                FeatureOwnership.profile("skills", "platinum", FeatureProvider.PLATINUM),
                FeatureOwnership.world("economy", "new world", FeatureProvider.DISABLED)));

        WorldProfileContext context = new WorldProfileContext(
                UUID.randomUUID(), "new world", profile, ownership);

        assertEquals(FeatureProvider.DISABLED,
                context.ownershipFor("economy").orElseThrow().provider());
        assertEquals(FeatureProvider.PLATINUM,
                context.ownershipFor("skills").orElseThrow().provider());
        assertTrue(context.ownershipFor("combat").isEmpty());
        assertEquals(2, ownership.assignments().size());
    }

    @Test
    void contextRequiresStablePlayerAndWorldIdentity() {
        WorldProfile profile = new WorldProfile("legacy", WorldProfile.Kind.LEGACY);
        FeatureOwnershipRegistry ownership = new FeatureOwnershipRegistry(List.of());

        assertThrows(NullPointerException.class,
                () -> new WorldProfileContext(null, "world", profile, ownership));
        assertThrows(IllegalArgumentException.class,
                () -> new WorldProfileContext(UUID.randomUUID(), "  ", profile, ownership));
    }
}
