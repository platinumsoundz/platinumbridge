package com.platinum.core.adventure;

import com.platinum.core.profile.PlayerProfile;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CompanionStanceTest {
    @Test
    void newOwnedCompanionsDefaultToFollowAndCanChangeOnlyWhileActive() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        var entry = CompanionCatalogue.find("wolf").orElseThrow();
        var companion = CompanionRoster.registerOwned(profile, entry, CompanionAcquisitionSource.RESCUE);

        assertEquals(CompanionStance.FOLLOW, CompanionRoster.stance(companion));
        assertThrows(IllegalStateException.class, () ->
                CompanionRoster.setStance(profile, companion.instanceId(), CompanionStance.DEFEND));

        CompanionRoster.setState(profile, companion.instanceId(), CompanionRoster.State.ACTIVE);
        var updated = CompanionRoster.setStance(profile, companion.instanceId(), CompanionStance.DEFEND);

        assertEquals(CompanionStance.DEFEND, CompanionRoster.stance(updated));
        assertEquals(CompanionStance.DEFEND,
                CompanionRoster.summary(profile, companion.instanceId()).orElseThrow().stance());
    }

    @Test
    void invalidPersistedStanceFailsClosedToStay() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        var companion = CompanionRoster.registerOwned(profile,
                CompanionCatalogue.find("cat").orElseThrow(), CompanionAcquisitionSource.RESCUE);
        var metadata = new java.util.LinkedHashMap<>(companion.metadata());
        metadata.put(CompanionRoster.STANCE, "execute-arbitrary-command");
        var corrupted = new com.platinum.core.content.ContentInstance(companion.instanceId(),
                companion.contentId(), companion.level(), companion.experience(),
                companion.customName(), companion.attributes(), metadata);

        assertEquals(CompanionStance.STAY, CompanionRoster.stance(corrupted));
    }
}
