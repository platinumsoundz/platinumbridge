package com.platinum.core.adventure;

import com.platinum.core.content.ContentInstance;
import com.platinum.core.profile.PlayerProfile;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CompanionRosterTest {
    @Test
    void registersUniqueOwnerBoundCompanionInstances() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        UUID entity = UUID.randomUUID();

        ContentInstance registered = CompanionRoster.register(profile, entity, "WOLF", 3);

        assertEquals(entity.toString(), registered.metadata().get(CompanionRoster.ENTITY_UUID));
        assertEquals("wolf", registered.contentId().value().substring("companion/".length()));
        assertEquals(1, CompanionRoster.activeCount(profile));
        assertEquals(registered.instanceId(),
                CompanionRoster.findByEntityId(profile, entity).orElseThrow().instanceId());
        assertThrows(IllegalStateException.class,
                () -> CompanionRoster.register(profile, entity, "WOLF", 3));
    }

    @Test
    void rosterLimitIsEnforcedAgainstPersistedActiveRecords() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        CompanionRoster.register(profile, UUID.randomUUID(), "WOLF", 1);

        assertThrows(IllegalStateException.class,
                () -> CompanionRoster.register(profile, UUID.randomUUID(), "CAT", 1));
        assertEquals(1, CompanionRoster.activeCount(profile));
    }

    @Test
    void stableAndDeceasedRecordsDoNotCountAsActive() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        ContentInstance companion = CompanionRoster.register(profile, UUID.randomUUID(), "WOLF", 3);

        CompanionRoster.setState(profile, companion.instanceId(), CompanionRoster.State.STABLED);
        assertEquals(0, CompanionRoster.activeCount(profile));

        CompanionRoster.setState(profile, companion.instanceId(), CompanionRoster.State.ACTIVE);
        assertEquals(1, CompanionRoster.activeCount(profile));

        CompanionRoster.setState(profile, companion.instanceId(), CompanionRoster.State.DECEASED);
        assertEquals(0, CompanionRoster.activeCount(profile));
        assertTrue(CompanionRoster.findByInstanceId(profile, companion.instanceId()).isPresent());
    }

    @Test
    void removesOnlyKnownCompanionInstances() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        ContentInstance companion = CompanionRoster.register(profile, UUID.randomUUID(), "FOX", 3);

        assertTrue(CompanionRoster.remove(profile, companion.instanceId()).isPresent());
        assertTrue(CompanionRoster.remove(profile, companion.instanceId()).isEmpty());
        assertEquals(0, CompanionRoster.activeCount(profile));
    }

    @Test
    void rejectsInvalidEntityTypeAndNullInputs() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        assertThrows(IllegalArgumentException.class,
                () -> CompanionRoster.register(profile, UUID.randomUUID(), "wolf/../cat", 3));
        assertThrows(NullPointerException.class,
                () -> CompanionRoster.findByEntityId(profile, null));
    }

    @Test
    void activeCompanionGainsBoundedExperienceAndLevelsUp() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        ContentInstance companion = CompanionRoster.register(profile, UUID.randomUUID(), "WOLF", 3);

        var result = CompanionRoster.awardExperience(profile, companion.instanceId(), 125L, 5, 100L);

        assertEquals(2, result.instance().level());
        assertEquals(125L, result.instance().experience());
        assertTrue(result.levelledUp());
    }

    @Test
    void companionExperienceStopsAtConfiguredLevelCap() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        ContentInstance companion = CompanionRoster.register(profile, UUID.randomUUID(), "WOLF", 3);

        var result = CompanionRoster.awardExperience(profile, companion.instanceId(), 10_000L, 3, 100L);

        assertEquals(3, result.instance().level());
        assertEquals(200L, result.instance().experience());
        assertTrue(result.levelledUp());
    }

    @Test
    void maximumExperienceAwardCannotOverflowTheConfiguredCap() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        ContentInstance companion = CompanionRoster.register(profile, UUID.randomUUID(), "WOLF", 3);

        var result = CompanionRoster.awardExperience(profile, companion.instanceId(),
                Long.MAX_VALUE, 3, 100L);

        assertEquals(200L, result.instance().experience());
        assertEquals(3, result.instance().level());
    }

    @Test
    void stabledCompanionsCannotGainExperience() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        ContentInstance companion = CompanionRoster.register(profile, UUID.randomUUID(), "WOLF", 3);
        CompanionRoster.setState(profile, companion.instanceId(), CompanionRoster.State.STABLED);

        assertThrows(IllegalStateException.class,
                () -> CompanionRoster.awardExperience(profile, companion.instanceId(), 10L, 5, 100L));
    }

    @Test
    void invalidProgressionSettingsAreRejected() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        ContentInstance companion = CompanionRoster.register(profile, UUID.randomUUID(), "WOLF", 3);
        assertThrows(IllegalArgumentException.class,
                () -> CompanionRoster.awardExperience(profile, companion.instanceId(), 0L, 5, 100L));
        assertThrows(IllegalArgumentException.class,
                () -> CompanionRoster.awardExperience(profile, companion.instanceId(), 1L, 101, 100L));
    }

    @Test
    void renamePreservesCompanionIdentityAndRejectsUnsafeNames() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        ContentInstance companion = CompanionRoster.register(profile, UUID.randomUUID(), "WOLF", 3);

        ContentInstance renamed = CompanionRoster.rename(profile, companion.instanceId(), "Shadow");

        assertEquals(companion.instanceId(), renamed.instanceId());
        assertEquals("Shadow", renamed.customName());
        assertThrows(IllegalArgumentException.class,
                () -> CompanionRoster.rename(profile, companion.instanceId(), " "));
        assertThrows(IllegalArgumentException.class,
                () -> CompanionRoster.rename(profile, companion.instanceId(), "x".repeat(33)));
    }

    @Test
    void retrievalReattachesStoredCompanionToNewEntityWithoutChangingInstanceIdentity() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        UUID oldEntity = UUID.randomUUID();
        UUID newEntity = UUID.randomUUID();
        ContentInstance companion = CompanionRoster.register(profile, oldEntity, "HORSE", 3);
        CompanionRoster.setState(profile, companion.instanceId(), CompanionRoster.State.STABLED);

        ContentInstance restored = CompanionRoster.reattach(profile, companion.instanceId(), newEntity);

        assertEquals(companion.instanceId(), restored.instanceId());
        assertEquals(newEntity.toString(), restored.metadata().get(CompanionRoster.ENTITY_UUID));
        assertEquals("active", restored.metadata().get("state"));
        assertTrue(CompanionRoster.findByEntityId(profile, newEntity).isPresent());
        assertTrue(CompanionRoster.findByEntityId(profile, oldEntity).isEmpty());
        assertEquals(1, CompanionRoster.activeCount(profile));
    }


    @Test
    void defeatedCompanionKeepsStableInstanceAndHomeUntilRecovery() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        ContentInstance companion = CompanionRoster.register(profile, UUID.randomUUID(), "WOLF", 3);

        ContentInstance recovering = CompanionRoster.markRecoverable(profile, companion.instanceId(),
                123_456L, "minecraft:overworld", 12, 64, -8);

        assertEquals(companion.instanceId(), recovering.instanceId());
        assertEquals("recovering", recovering.metadata().get(CompanionRoster.STATE));
        assertEquals("123456", recovering.metadata().get(CompanionRoster.RECOVERY_AT));
        assertEquals("minecraft:overworld", recovering.metadata().get(CompanionRoster.HOME_WORLD));
        assertEquals(0, CompanionRoster.activeCount(profile));
        assertEquals(123_456L, CompanionRoster.recoveryAt(recovering));
    }

    @Test
    void recoveryReattachmentClearsPendingRecoveryAndPreservesProgression() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        ContentInstance companion = CompanionRoster.register(profile, UUID.randomUUID(), "WOLF", 3);
        CompanionRoster.awardExperience(profile, companion.instanceId(), 125L, 5, 100L);
        CompanionRoster.markRecoverable(profile, companion.instanceId(),
                123_456L, "minecraft:overworld", 12, 64, -8);

        ContentInstance restored = CompanionRoster.reattach(profile, companion.instanceId(), UUID.randomUUID());

        assertEquals("active", restored.metadata().get(CompanionRoster.STATE));
        assertFalse(restored.metadata().containsKey(CompanionRoster.RECOVERY_AT));
        assertEquals(125L, restored.experience());
        assertEquals(2, restored.level());
        assertEquals(1, CompanionRoster.activeCount(profile));
    }

    @Test
    void recoverySnapshotMetadataIsRetainedUntilSuccessfulReattachment() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        ContentInstance companion = CompanionRoster.register(profile, UUID.randomUUID(), "HORSE", 3);
        CompanionRecoverySnapshot snapshot =
                new CompanionRecoverySnapshot("equipment", "inventory", 0.75D);

        ContentInstance recovering = CompanionRoster.markRecoverable(profile, companion.instanceId(),
                123_456L, "minecraft:overworld", 12, 64, -8, snapshot);

        assertEquals("equipment", recovering.metadata().get(CompanionRoster.RECOVERY_EQUIPMENT));
        assertEquals("inventory", recovering.metadata().get(CompanionRoster.RECOVERY_INVENTORY));
        assertEquals("0.75", recovering.metadata().get(CompanionRoster.RECOVERY_HEALTH));

        ContentInstance restored = CompanionRoster.reattach(profile, companion.instanceId(), UUID.randomUUID());
        assertFalse(restored.metadata().containsKey(CompanionRoster.RECOVERY_EQUIPMENT));
        assertFalse(restored.metadata().containsKey(CompanionRoster.RECOVERY_INVENTORY));
        assertFalse(restored.metadata().containsKey(CompanionRoster.RECOVERY_HEALTH));
        assertFalse(restored.metadata().containsKey(CompanionRoster.HOME_WORLD));
    }


    @Test
    void stablingPreservesRecoverySnapshotUntilTheCompanionIsRetrieved() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        ContentInstance companion = CompanionRoster.register(profile, UUID.randomUUID(), "HORSE", 3);
        CompanionRecoverySnapshot snapshot =
                new CompanionRecoverySnapshot("horse-equipment", "horse-inventory", 0.65D);

        ContentInstance stabled = CompanionRoster.markStabled(profile, companion.instanceId(), snapshot);

        assertEquals("stabled", stabled.metadata().get(CompanionRoster.STATE));
        assertEquals("horse-equipment", stabled.metadata().get(CompanionRoster.RECOVERY_EQUIPMENT));
        assertEquals("horse-inventory", stabled.metadata().get(CompanionRoster.RECOVERY_INVENTORY));
        assertEquals("0.65", stabled.metadata().get(CompanionRoster.RECOVERY_HEALTH));
        assertEquals(0, CompanionRoster.activeCount(profile));

        ContentInstance retrieved = CompanionRoster.reattach(profile, companion.instanceId(), UUID.randomUUID());
        assertEquals("active", retrieved.metadata().get(CompanionRoster.STATE));
        assertFalse(retrieved.metadata().containsKey(CompanionRoster.RECOVERY_EQUIPMENT));
        assertFalse(retrieved.metadata().containsKey(CompanionRoster.RECOVERY_INVENTORY));
        assertFalse(retrieved.metadata().containsKey(CompanionRoster.RECOVERY_HEALTH));
        assertEquals(1, CompanionRoster.activeCount(profile));
    }

    @Test
    void onlyActiveCompanionsCanBeStabled() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        ContentInstance companion = CompanionRoster.register(profile, UUID.randomUUID(), "WOLF", 3);
        CompanionRoster.setState(profile, companion.instanceId(), CompanionRoster.State.RECOVERING);

        assertThrows(IllegalStateException.class, () -> CompanionRoster.markStabled(
                profile, companion.instanceId(),
                new CompanionRecoverySnapshot("", "", 0.5D)));
    }



    @Test
    void stablingClearsRecoveryLocationAndRetainsStableSnapshotMetadata() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        ContentInstance companion = CompanionRoster.register(profile, UUID.randomUUID(), "HORSE", 3);
        CompanionRoster.markRecoverable(profile, companion.instanceId(), 1234L,
                "minecraft:world", 10, 64, -20);
        // The companion must first be recovered/reattached before it can be stabled.
        CompanionRoster.reattach(profile, companion.instanceId(), UUID.randomUUID());
        CompanionRecoverySnapshot snapshot = new CompanionRecoverySnapshot("equipment", "inventory", 0.75D);

        ContentInstance stabled = CompanionRoster.markStabled(profile, companion.instanceId(), snapshot);

        assertFalse(stabled.metadata().containsKey(CompanionRoster.RECOVERY_AT));
        assertFalse(stabled.metadata().containsKey(CompanionRoster.HOME_WORLD));
        assertFalse(stabled.metadata().containsKey(CompanionRoster.HOME_X));
        assertFalse(stabled.metadata().containsKey(CompanionRoster.HOME_Y));
        assertFalse(stabled.metadata().containsKey(CompanionRoster.HOME_Z));
        assertEquals("equipment", stabled.metadata().get(CompanionRoster.RECOVERY_EQUIPMENT));
        assertEquals("inventory", stabled.metadata().get(CompanionRoster.RECOVERY_INVENTORY));
        assertEquals("0.75", stabled.metadata().get(CompanionRoster.RECOVERY_HEALTH));
    }


}
