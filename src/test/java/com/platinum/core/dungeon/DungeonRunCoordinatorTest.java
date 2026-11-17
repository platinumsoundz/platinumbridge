package com.platinum.core.dungeon;

import org.junit.jupiter.api.Test;
import java.util.Set;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class DungeonRunCoordinatorTest {
    @Test void partyLifecycleIsBoundedAndLeaderControlled() {
        DungeonRunCoordinator service = new DungeonRunCoordinator();
        UUID leader = UUID.randomUUID(), member = UUID.randomUUID(), stranger = UUID.randomUUID();
        var run = service.create("run-1", "crypt", leader, 3, 1_000L, 600_000L);
        assertNotNull(run);
        assertTrue(service.join(run.id(), member, 2_000L));
        assertFalse(service.join(run.id(), member, 2_000L));
        assertFalse(service.start(run.id(), stranger, 3_000L));
        assertTrue(service.start(run.id(), leader, 3_000L));
        assertTrue(service.advanceWave(run.id(), 0L, 4_000L));
        assertFalse(service.advanceWave(run.id(), 2L, 5_000L));
        assertEquals(1, service.snapshot(run.id()).wave());
    }

    @Test void completionIsOnlyPossibleAfterFinalWaveClears() {
        DungeonRunCoordinator service = new DungeonRunCoordinator();
        UUID leader = UUID.randomUUID();
        var run = service.create("run-2", "ruins", leader, 2, 1_000L, 600_000L);
        assertTrue(service.start(run.id(), leader, 2_000L));
        assertTrue(service.advanceWave(run.id(), 0L, 3_000L));
        assertTrue(service.advanceWave(run.id(), 0L, 4_000L));
        assertEquals(DungeonRunCoordinator.State.COMPLETED, service.snapshot(run.id()).state());
        assertFalse(service.fail(run.id(), 5_000L));
    }

    @Test void expiryAndRestartInterruptWithoutRewardableCompletion() {
        DungeonRunCoordinator service = new DungeonRunCoordinator();
        UUID leader = UUID.randomUUID();
        var run = service.create("run-3", "crypt", leader, 1, 1_000L, 60_000L);
        assertEquals(1, service.expire(61_000L).size());
        assertEquals(DungeonRunCoordinator.State.INTERRUPTED, service.snapshot(run.id()).state());

        var second = service.create("run-4", "crypt", leader, 1, 70_000L, 60_000L);
        assertTrue(service.start(second.id(), leader, 71_000L));
        service.interruptAll(72_000L);
        assertEquals(DungeonRunCoordinator.State.INTERRUPTED, service.snapshot(second.id()).state());
    }

    @Test void partyCapacityAndLeaderDepartureCancelSafely() {
        DungeonRunCoordinator service = new DungeonRunCoordinator();
        UUID leader = UUID.randomUUID();
        var run = service.create("party-run", "crypt", leader, 2, 1_000L, 600_000L);
        for (int index = 0; index < DungeonRunCoordinator.MAXIMUM_PARTICIPANTS - 1; index++) {
            assertTrue(service.join(run.id(), UUID.randomUUID(), 2_000L));
        }
        assertFalse(service.join(run.id(), UUID.randomUUID(), 2_000L));
        assertTrue(service.leave(run.id(), leader, 3_000L));
        assertEquals(DungeonRunCoordinator.State.CANCELLED, service.snapshot(run.id()).state());
    }

    @Test void lifecycleRejectsBackwardsTimestampsAndExpiresBeforeLateFailure() {
        DungeonRunCoordinator service = new DungeonRunCoordinator();
        UUID leader = UUID.randomUUID();
        UUID member = UUID.randomUUID();
        var run = service.create("monotonic-run", "crypt", leader, 2, 1_000L, 60_000L);
        assertTrue(service.join(run.id(), member, 2_000L));
        assertFalse(service.start(run.id(), leader, 1_500L));
        assertFalse(service.leave(run.id(), member, 1_500L));
        assertTrue(service.start(run.id(), leader, 2_000L));
        assertFalse(service.fail(run.id(), 61_000L));
        assertEquals(DungeonRunCoordinator.State.INTERRUPTED,
                service.expire(61_000L).getFirst().state());
    }

    @Test void invalidAndOversizedRunsAreRejected() {
        DungeonRunCoordinator service = new DungeonRunCoordinator();
        UUID leader = UUID.randomUUID();
        assertNull(service.create("../bad", "crypt", leader, 1, 0L, 60_000L));
        assertNull(service.create("run", "crypt", leader, 13, 0L, 60_000L));
        assertNull(service.create("run", "crypt", leader, 1, 0L, Long.MAX_VALUE));
    }
    @Test void privateLobbiesRequireLeaderInvitationsWhilePublicLobbiesAllowOpenMatchmaking() {
        DungeonRunCoordinator service = new DungeonRunCoordinator();
        UUID leader = UUID.randomUUID();
        UUID invited = UUID.randomUUID();
        UUID stranger = UUID.randomUUID();
        var privateRun = service.create("private-run", "crypt", leader, 2,
                1_000L, 600_000L, DungeonRunCoordinator.Access.PRIVATE);
        assertNotNull(privateRun);
        assertEquals(DungeonRunCoordinator.Access.PRIVATE, privateRun.access());
        assertFalse(service.join(privateRun.id(), stranger, 2_000L));
        assertFalse(service.invite(privateRun.id(), stranger, invited, 2_000L));
        assertTrue(service.invite(privateRun.id(), leader, invited, 2_000L));
        assertFalse(service.invite(privateRun.id(), leader, invited, 2_000L));
        assertFalse(service.join(privateRun.id(), stranger, 3_000L));
        assertTrue(service.join(privateRun.id(), invited, 3_000L));

        var publicRun = service.create("public-run", "crypt", leader, 2,
                4_000L, 600_000L, DungeonRunCoordinator.Access.PUBLIC);
        assertNotNull(publicRun);
        assertTrue(service.join(publicRun.id(), stranger, 5_000L));
    }

    @Test void privateLobbyInvitationsCannotBeAddedAfterStartOrToFullRuns() {
        DungeonRunCoordinator service = new DungeonRunCoordinator();
        UUID leader = UUID.randomUUID();
        UUID member = UUID.randomUUID();
        var run = service.create("closed-private", "crypt", leader, 1,
                1_000L, 600_000L, DungeonRunCoordinator.Access.PRIVATE);
        assertTrue(service.invite(run.id(), leader, member, 2_000L));
        assertTrue(service.join(run.id(), member, 3_000L));

        long now = 4_000L;
        for (int index = 0; index < DungeonRunCoordinator.MAXIMUM_PARTICIPANTS - 2; index++) {
            UUID additional = UUID.randomUUID();
            assertTrue(service.invite(run.id(), leader, additional, now));
            assertTrue(service.join(run.id(), additional, now + 1L));
            now += 2L;
        }
        assertFalse(service.invite(run.id(), leader, UUID.randomUUID(), now));
        assertTrue(service.start(run.id(), leader, now));
        assertFalse(service.invite(run.id(), leader, UUID.randomUUID(), now + 1L));
    }

    @Test void privateInvitationsAreDiscoverableAndConsumedOnJoin() {
        DungeonRunCoordinator service = new DungeonRunCoordinator();
        UUID leader = UUID.randomUUID();
        UUID invited = UUID.randomUUID();
        var run = service.create("invite-view", "crypt", leader, 3, 1_000L, 60_000L,
                DungeonRunCoordinator.Access.PRIVATE);
        assertNotNull(run);
        assertTrue(service.invite(run.id(), leader, invited, 2_000L));
        assertEquals(1, service.invitedRuns(invited).size());
        assertTrue(service.invitedRuns(invited).getFirst().id().equals(run.id()));
        assertTrue(service.join(run.id(), invited, 3_000L));
        assertTrue(service.invitedRuns(invited).isEmpty());
    }

    @Test void expiredPrivateLobbyCannotAcceptNewInvitations() {
        DungeonRunCoordinator service = new DungeonRunCoordinator();
        UUID leader = UUID.randomUUID();
        UUID invited = UUID.randomUUID();
        var run = service.create("expired-invite", "crypt", leader, 2, 1_000L, 60_000L,
                DungeonRunCoordinator.Access.PRIVATE);
        assertNotNull(run);
        assertFalse(service.invite(run.id(), leader, invited, 61_000L));
        assertEquals(1, service.expire(61_000L).size());
        assertTrue(service.invitedRuns(invited).isEmpty());
    }

    @Test void restartRestoreInterruptsActiveRunsWithoutResumingThem() {
        DungeonRunCoordinator source = new DungeonRunCoordinator();
        UUID leader = UUID.randomUUID();
        var active = source.create("restart-run", "crypt", leader, 3, 1_000L, 600_000L,
                DungeonRunCoordinator.Access.PRIVATE);
        assertNotNull(active);
        assertTrue(source.start(active.id(), leader, 2_000L));

        DungeonRunCoordinator restored = new DungeonRunCoordinator();
        assertTrue(restored.restoreInterrupted(source.allRuns()));
        assertEquals(DungeonRunCoordinator.State.INTERRUPTED,
                restored.snapshot(active.id()).state());
        assertTrue(restored.activeRuns().isEmpty());
        assertFalse(restored.start(active.id(), leader, 3_000L));
    }

    @Test void invalidRestartSnapshotIsRejectedWithoutPartialRestore() {
        DungeonRunCoordinator restored = new DungeonRunCoordinator();
        UUID leader = UUID.randomUUID();
        var invalid = new DungeonRunCoordinator.Snapshot("bad-run", "crypt", leader,
                Set.of(UUID.randomUUID()), 0, 3, DungeonRunCoordinator.State.ACTIVE,
                DungeonRunCoordinator.Access.PUBLIC, 1_000L, 1_000L, 601_000L);
        assertFalse(restored.restoreInterrupted(java.util.List.of(invalid)));
        assertTrue(restored.allRuns().isEmpty());
    }

    @Test void terminalRunHistoryRemainsBoundedAsNewRunsAreCreated() {
        DungeonRunCoordinator service = new DungeonRunCoordinator();
        UUID leader = UUID.randomUUID();
        for (int index = 0; index < 300; index++) {
            long now = 1_000L + index * 2_000L;
            var run = service.create("history-" + index, "crypt", leader, 1, now, 60_000L);
            assertNotNull(run);
            assertTrue(service.leave(run.id(), leader, now + 1L));
        }
        assertTrue(service.allRuns().size() <= DungeonRunCoordinator.MAXIMUM_ACTIVE_RUNS * 4);
    }

}
