package com.platinum.core.death;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class TombstoneAccessRulesTest {

    private final UUID owner = UUID.randomUUID();
    private final UUID other = UUID.randomUUID();
    private static final long CREATED = 1_000_000L;

    @Test
    void ownerCanAlwaysAccessTheirTombstone() {
        assertTrue(TombstoneAccessRules.mayAccess(owner, owner, CREATED, CREATED));
        assertTrue(TombstoneAccessRules.mayAccess(owner, owner, CREATED, CREATED + 60_000L));
        assertTrue(TombstoneAccessRules.mayAccess(owner, owner, CREATED, CREATED + 30L * 86_400_000L));
    }

    @Test
    void otherPlayersAreBlockedDuringTheTenMinuteProtectionWindow() {
        assertFalse(TombstoneAccessRules.mayAccess(owner, other, CREATED, CREATED));
        assertFalse(TombstoneAccessRules.mayAccess(owner, other, CREATED, CREATED + 599_999L));
    }

    @Test
    void otherPlayersCanAccessAtExactlyTenMinutes() {
        assertTrue(TombstoneAccessRules.mayAccess(
                owner, other, CREATED, CREATED + TombstoneAccessRules.OWNER_PROTECTION_MILLIS));
    }

    @Test
    void tombstonesNeverExpire() {
        assertFalse(TombstoneAccessRules.isExpired(CREATED, CREATED));
        assertFalse(TombstoneAccessRules.isExpired(CREATED, CREATED + 365L * 86_400_000L));
        assertFalse(TombstoneAccessRules.isExpired(CREATED, Long.MAX_VALUE));
    }

    @Test
    void invalidIdentityCannotAccessAndClockRollbackDoesNotOpenTheGrave() {
        assertFalse(TombstoneAccessRules.mayAccess(owner, null, CREATED, CREATED));
        assertFalse(TombstoneAccessRules.mayAccess(null, other, CREATED, CREATED));
        assertFalse(TombstoneAccessRules.mayAccess(owner, other, CREATED, CREATED - 1L));
    }

    @Test
    void zeroTimestampNeverOpensPublicAccess() {
        assertTrue(TombstoneAccessRules.ownerProtectionActive(0L, Long.MAX_VALUE));
        assertFalse(TombstoneAccessRules.mayAccess(owner, other, 0L, Long.MAX_VALUE));
        assertTrue(TombstoneAccessRules.mayAccess(owner, owner, 0L, Long.MAX_VALUE));
        assertEquals(TombstoneAccessRules.OWNER_PROTECTION_MILLIS,
                TombstoneAccessRules.remainingOwnerProtectionMillis(0L, Long.MAX_VALUE));
    }

    @Test
    void remainingProtectionIsBoundedAndReachesZeroAtTenMinutes() {
        assertEquals(600_000L, TombstoneAccessRules.remainingOwnerProtectionMillis(CREATED, CREATED));
        assertEquals(1L, TombstoneAccessRules.remainingOwnerProtectionMillis(CREATED, CREATED + 599_999L));
        assertEquals(0L, TombstoneAccessRules.remainingOwnerProtectionMillis(CREATED, CREATED + 600_000L));
    }

    @Test
    void extremeClockValuesDoNotReopenPublicAccessOrProduceNegativeRemainingTime() {
        assertTrue(TombstoneAccessRules.ownerProtectionActive(Long.MAX_VALUE, CREATED));
        assertFalse(TombstoneAccessRules.mayAccess(owner, other, CREATED, Long.MAX_VALUE));
        assertEquals(0L, TombstoneAccessRules.remainingOwnerProtectionMillis(CREATED, Long.MAX_VALUE));
        assertEquals(TombstoneAccessRules.OWNER_PROTECTION_MILLIS,
                TombstoneAccessRules.remainingOwnerProtectionMillis(Long.MAX_VALUE, CREATED));
    }

    @Test
    void publicAccessRemainsOpenIndefinitelyAfterProtectionWindow() {
        long publicSince = CREATED + TombstoneAccessRules.OWNER_PROTECTION_MILLIS;
        assertTrue(TombstoneAccessRules.mayAccess(owner, other, publicSince, publicSince));
        assertTrue(TombstoneAccessRules.mayAccess(owner, other, publicSince, Long.MAX_VALUE));
        assertFalse(TombstoneAccessRules.isExpired(publicSince, Long.MAX_VALUE));
    }

}
