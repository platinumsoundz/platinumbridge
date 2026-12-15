package com.platinum.core.adventure;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CompanionRosterRulesTest {
    @Test
    void clampsConfiguredRosterLimit() {
        assertEquals(1, CompanionRosterRules.clampLimit(-4));
        assertEquals(3, CompanionRosterRules.clampLimit(3));
        assertEquals(10, CompanionRosterRules.clampLimit(100));
    }

    @Test
    void refusesDuplicateOrForeignCompanionIdentity() {
        UUID owner = UUID.randomUUID();
        UUID companion = UUID.randomUUID();
        assertFalse(CompanionRosterRules.mayRegister(owner, companion, owner, 1, 3));
        assertFalse(CompanionRosterRules.mayRegister(owner, companion, UUID.randomUUID(), 1, 3));
    }

    @Test
    void registrationRequiresCapacityAndValidIdentity() {
        UUID owner = UUID.randomUUID();
        UUID companion = UUID.randomUUID();
        assertTrue(CompanionRosterRules.mayRegister(owner, companion, null, 2, 3));
        assertFalse(CompanionRosterRules.mayRegister(owner, companion, null, 3, 3));
        assertFalse(CompanionRosterRules.mayRegister(owner, owner, null, 0, 3));
    }

    @Test
    void countChangesAreBounded() {
        assertEquals(3, CompanionRosterRules.countAfterRegistration(2, 3));
        assertEquals(0, CompanionRosterRules.countAfterRelease(0));
        assertEquals(1, CompanionRosterRules.countAfterRelease(2));
        assertThrows(IllegalStateException.class,
                () -> CompanionRosterRules.countAfterRegistration(3, 3));
    }

    @Test
    void removesStabledDeceasedAndStaleLoadedEntitiesButKeepsCurrentActiveEntity() {
        UUID current = UUID.randomUUID();
        UUID stale = UUID.randomUUID();

        assertTrue(CompanionRosterRules.shouldRemoveLoadedEntity("stabled", current, current));
        assertTrue(CompanionRosterRules.shouldRemoveLoadedEntity("deceased", current, current));
        assertTrue(CompanionRosterRules.shouldRemoveLoadedEntity("active", current, stale));
        assertFalse(CompanionRosterRules.shouldRemoveLoadedEntity("active", current, current));
        assertFalse(CompanionRosterRules.shouldRemoveLoadedEntity("active", null, current));
        assertFalse(CompanionRosterRules.shouldRemoveLoadedEntity("active", current, null));
    }

}
