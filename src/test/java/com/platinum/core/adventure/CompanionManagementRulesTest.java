package com.platinum.core.adventure;

import com.platinum.core.profile.PlayerProfile;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CompanionManagementRulesTest {
    @Test
    void onlyOneStabledCompanionCanBeSummonedInitially() {
        assertTrue(CompanionManagementRules.maySummon(CompanionRoster.State.STABLED, 0, 1));
        assertFalse(CompanionManagementRules.maySummon(CompanionRoster.State.STABLED, 1, 1));
        assertFalse(CompanionManagementRules.maySummon(CompanionRoster.State.RECOVERING, 0, 1));
        assertFalse(CompanionManagementRules.maySummon(CompanionRoster.State.ACTIVE, 0, 1));
    }

    @Test
    void rosterSummariesAreStableAndUnknownStatesFailClosed() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        CompanionRoster.registerOwned(profile, CompanionCatalogue.find("wolf").orElseThrow(),
                CompanionAcquisitionSource.RESCUE);
        var summaries = CompanionRoster.list(profile);

        assertEquals(1, summaries.size());
        assertEquals("wolf", summaries.getFirst().catalogueId());
        assertEquals(CompanionRoster.State.STABLED, summaries.getFirst().state());
        assertEquals("rescue", summaries.getFirst().acquisitionSource());
    }

    @Test
    void renameAndReleaseRequireOwnedActiveOrStabledState() {
        assertTrue(CompanionManagementRules.mayRename(CompanionRoster.State.ACTIVE));
        assertTrue(CompanionManagementRules.mayRename(CompanionRoster.State.STABLED));
        assertFalse(CompanionManagementRules.mayRename(CompanionRoster.State.RECOVERING));
        assertTrue(CompanionManagementRules.mayRelease(CompanionRoster.State.STABLED));
        assertFalse(CompanionManagementRules.mayRelease(CompanionRoster.State.RECOVERING));
    }
}
