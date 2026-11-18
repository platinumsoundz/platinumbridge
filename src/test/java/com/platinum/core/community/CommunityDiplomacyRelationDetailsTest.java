package com.platinum.core.community;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CommunityDiplomacyRelationDetailsTest {

    @Test
    void immutableDetailsPreserveRelationProposalAndTimestamps() {
        var details = new CommunityDiplomacyService.RelationDetails(
                CommunityDiplomacyService.Relation.WAR, false, true, 1_000L, 2_000L, 3_000L);

        assertEquals(CommunityDiplomacyService.Relation.WAR, details.relation());
        assertEquals(false, details.outgoingProposal());
        assertEquals(true, details.incomingProposal());
        assertEquals(1_000L, details.proposalCreatedAt());
        assertEquals(2_000L, details.startedAt());
        assertEquals(3_000L, details.updatedAt());
    }

    @Test
    void relationDetailsRejectInvalidTimestampAndContradictoryProposalDirections() {
        assertThrows(IllegalArgumentException.class, () -> new CommunityDiplomacyService.RelationDetails(
                CommunityDiplomacyService.Relation.NONE, false, false, -1L, 0L, 0L));
        assertThrows(IllegalArgumentException.class, () -> new CommunityDiplomacyService.RelationDetails(
                CommunityDiplomacyService.Relation.NONE, true, true, 1L, 0L, 0L));
    }

    @Test
    void relationIsRequired() {
        assertThrows(NullPointerException.class, () -> new CommunityDiplomacyService.RelationDetails(
                null, false, false, 0L, 0L, 0L));
    }
}
