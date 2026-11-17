package com.platinum.core.profile;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.logging.Logger;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class PlayerProfileStoreTest {

    @TempDir
    Path temporaryDirectory;

    private PlayerProfileStore store() {
        return new PlayerProfileStore(temporaryDirectory, Logger.getLogger("profile-store-test"));
    }


    @Test
    void rejectsProfileDirectoryInsideSymlinkedParent() throws Exception {
        Path real = temporaryDirectory.resolve("real-data");
        Files.createDirectory(real);
        Path linked = temporaryDirectory.resolve("linked-data");
        try {
            Files.createSymbolicLink(linked, real.getFileName());
        } catch (UnsupportedOperationException | SecurityException | IOException unsupported) {
            Assumptions.assumeTrue(false, "Symbolic links are not supported in this test environment.");
            return;
        }
        PlayerProfileStore unsafe = new PlayerProfileStore(linked, Logger.getLogger("profile-store-test"));
        assertThrows(IOException.class, () -> unsafe.load(UUID.randomUUID()));
        assertFalse(Files.exists(real.resolve("profiles")));
    }

    @Test
    void recoversFromSymlinkedPrimaryWithoutReadingOrRotatingItsTarget() throws Exception {
        UUID playerId = UUID.randomUUID();
        Path directory = temporaryDirectory.resolve("profiles");
        Files.createDirectories(directory);
        Path primary = directory.resolve(playerId + ".yml");
        Path backup = directory.resolve(playerId + ".yml.bak");
        Path outside = temporaryDirectory.resolve("outside-profile.yml");
        Files.writeString(outside, "external profile data must remain untouched");
        YamlConfiguration knownGood = new YamlConfiguration();
        knownGood.set("schema-version", PlayerProfile.CURRENT_SCHEMA_VERSION);
        knownGood.set("player-uuid", playerId.toString());
        knownGood.set("progression.experience", 80L);
        Files.writeString(backup, knownGood.saveToString());
        try {
            Files.createSymbolicLink(primary, outside);
        } catch (UnsupportedOperationException | SecurityException | IOException unsupported) {
            Assumptions.assumeTrue(false, "Symbolic links are not supported in this test environment.");
            return;
        }

        assertEquals(80L, store().load(playerId).experience());
        PlayerProfile replacement = new PlayerProfile(playerId);
        replacement.setExperience(120L);
        store().save(replacement);

        assertEquals("external profile data must remain untouched", Files.readString(outside));
        assertEquals(120L, new PlayerProfileStore(temporaryDirectory, Logger.getLogger("profile-store-test"))
                .load(playerId).experience());
        assertFalse(Files.isSymbolicLink(primary));
    }

    @Test
    void oversizedPrimaryRecoversOnlyFromABoundedBackup() throws IOException {
        UUID playerId = UUID.randomUUID();
        Path directory = temporaryDirectory.resolve("profiles");
        Files.createDirectories(directory);
        Files.write(directory.resolve(playerId + ".yml"),
                new byte[(int) PlayerProfileStore.MAX_FILE_BYTES + 1]);
        Path backup = directory.resolve(playerId + ".yml.bak");
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("schema-version", PlayerProfile.CURRENT_SCHEMA_VERSION);
        yaml.set("player-uuid", playerId.toString());
        yaml.set("progression.experience", 175L);
        Files.writeString(backup, yaml.saveToString());

        assertEquals(175L, store().load(playerId).experience());
        assertFalse(PlayerProfileStore.isValidProfileFile(
                directory.resolve(playerId + ".yml"), playerId));
    }

    @Test
    void distinguishesNewPrimaryAndBackupProfileLoads() throws IOException {
        UUID playerId = UUID.randomUUID();
        assertEquals(ProfileLoadResult.Origin.NEW, store().loadWithStatus(playerId).origin());

        PlayerProfile profile = new PlayerProfile(playerId);
        profile.recordJoin(1_700_000_000_000L);
        store().save(profile);
        assertEquals(ProfileLoadResult.Origin.PRIMARY, store().loadWithStatus(playerId).origin());

        PlayerProfile update = new PlayerProfile(playerId);
        update.recordJoin(1_700_000_001_000L);
        store().save(update);
        Files.writeString(temporaryDirectory.resolve("profiles").resolve(playerId + ".yml"),
                "schema-version: [broken");
        assertEquals(ProfileLoadResult.Origin.BACKUP, store().loadWithStatus(playerId).origin());
    }

    @Test
    void profileExportCanBeImportedForTheSameUuidAndPreservesCurrentPrimaryAsBackup() throws IOException {
        UUID playerId = UUID.randomUUID();
        PlayerProfile original = new PlayerProfile(playerId);
        original.setExperience(100L);
        store().save(original);

        Path export = store().exportProfile(playerId);
        assertTrue(Files.isRegularFile(export));
        assertTrue(PlayerProfileStore.isValidProfileFile(export, playerId));

        PlayerProfile newer = new PlayerProfile(playerId);
        newer.setExperience(250L);
        store().save(newer);

        store().importProfile(playerId, export);

        assertEquals(100L, store().load(playerId).experience());
        Path backup = temporaryDirectory.resolve("profiles").resolve(playerId + ".yml.bak");
        assertTrue(PlayerProfileStore.isValidProfileFile(backup, playerId));
        YamlConfiguration preserved = YamlConfiguration.loadConfiguration(backup.toFile());
        assertEquals(250L, preserved.getLong("progression.experience"));
    }

    @Test
    void profileImportRejectsAnExportForAnotherUuid() throws IOException {
        UUID ownerId = UUID.randomUUID();
        UUID otherId = UUID.randomUUID();
        PlayerProfile other = new PlayerProfile(otherId);
        other.setExperience(900L);
        store().save(other);
        Path export = store().exportProfile(otherId);

        assertThrows(IOException.class, () -> store().importProfile(ownerId, export));
        assertFalse(store().exists(ownerId));
    }

    @Test
    void lifecycleTimestampsRoundTripAndLegacyProfilesReceiveZeroDefaults() throws IOException {
        UUID playerId = UUID.randomUUID();
        PlayerProfile profile = new PlayerProfile(playerId);
        profile.recordJoin(1_700_000_000_000L);
        profile.recordLeave(1_700_000_003_000L);
        profile.recordJoin(1_700_000_010_000L);
        store().save(profile);

        PlayerProfile restored = store().load(playerId);
        assertEquals(1_700_000_000_000L, restored.createdAtMillis());
        assertEquals(1_700_000_000_000L, restored.firstJoinedAtMillis());
        assertEquals(1_700_000_010_000L, restored.lastJoinedAtMillis());
        assertEquals(1_700_000_003_000L, restored.lastSeenAtMillis());

        UUID legacyId = UUID.randomUUID();
        YamlConfiguration legacy = new YamlConfiguration();
        legacy.set("schema-version", 6);
        legacy.set("player-uuid", legacyId.toString());
        legacy.set("progression.experience", 99L);
        Path legacyFile = temporaryDirectory.resolve("profiles").resolve(legacyId + ".yml");
        Files.writeString(legacyFile, legacy.saveToString());
        PlayerProfile legacyProfile = store().load(legacyId);
        assertEquals(99L, legacyProfile.experience());
        assertEquals(0L, legacyProfile.createdAtMillis());
        assertEquals(0L, legacyProfile.firstJoinedAtMillis());
    }

    @Test
    void rejectsNonChronologicalLifecycleTimestamps() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        assertThrows(IllegalArgumentException.class,
                () -> profile.restoreLifecycleTimestamps(200L, 100L, 300L, 400L));
    }

    @Test
    void onboardingProgressIsVersionedIdempotentAndPersisted() throws IOException {
        UUID playerId = UUID.randomUUID();
        PlayerProfile profile = new PlayerProfile(playerId);
        assertEquals(1, profile.onboardingVersion());
        assertTrue(profile.completeOnboardingStep("welcome.viewed", 1_700_000_000_000L));
        assertFalse(profile.completeOnboardingStep("welcome.viewed", 1_800_000_000_000L));
        assertEquals(1_700_000_000_000L,
                profile.completedOnboardingSteps().get("welcome.viewed"));
        assertThrows(UnsupportedOperationException.class,
                () -> profile.completedOnboardingSteps().put("profile.reviewed", 10L));
        store().save(profile);

        PlayerProfile restored = store().load(playerId);
        assertEquals(1, restored.onboardingVersion());
        assertTrue(restored.isOnboardingStepComplete("welcome.viewed"));
        assertEquals(1_700_000_000_000L,
                restored.completedOnboardingSteps().get("welcome.viewed"));
    }

    @Test
    void legacyProfilesStartAtOnboardingVersionZeroWithoutInventedCompletions() throws IOException {
        UUID playerId = UUID.randomUUID();
        YamlConfiguration legacy = new YamlConfiguration();
        legacy.set("schema-version", 7);
        legacy.set("player-uuid", playerId.toString());
        Path directory = temporaryDirectory.resolve("profiles");
        Files.createDirectories(directory);
        Files.writeString(directory.resolve(playerId + ".yml"), legacy.saveToString());

        PlayerProfile restored = store().load(playerId);
        assertEquals(0, restored.onboardingVersion());
        assertTrue(restored.completedOnboardingSteps().isEmpty());
    }

    @Test
    void rejectsInvalidOnboardingStepIdsAndNegativeTimestamps() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        assertThrows(IllegalArgumentException.class,
                () -> profile.completeOnboardingStep("not a valid id", 10L));
        assertThrows(IllegalArgumentException.class,
                () -> profile.completeOnboardingStep("welcome.viewed", -1L));
        assertThrows(IllegalArgumentException.class,
                () -> profile.setOnboardingVersion(-1));
    }

    @Test
    void interfaceProfileDefaultsToClassicAndRoundTrips() throws IOException {
        UUID playerId = UUID.randomUUID();
        PlayerProfile profile = new PlayerProfile(playerId);
        assertEquals(InterfaceProfile.CLASSIC, profile.interfaceProfile());
        profile.setInterfaceProfile(InterfaceProfile.ACCESSIBILITY);
        store().save(profile);
        assertEquals(InterfaceProfile.ACCESSIBILITY, store().load(playerId).interfaceProfile());
    }

    @Test
    void invalidPersistedInterfaceProfileFallsBackToClassic() throws IOException {
        UUID playerId = UUID.randomUUID();
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("schema-version", 9);
        yaml.set("player-uuid", playerId.toString());
        yaml.set("preferences.interface-profile", "UNRECOGNISED");
        Path directory = temporaryDirectory.resolve("profiles");
        Files.createDirectories(directory);
        Files.writeString(directory.resolve(playerId + ".yml"), yaml.saveToString());
        assertEquals(InterfaceProfile.CLASSIC, store().load(playerId).interfaceProfile());
    }

    @Test
    void profilePrivacyPreferencesDefaultPrivateAndRoundTrip() throws IOException {
        UUID playerId = UUID.randomUUID();
        PlayerProfile fresh = new PlayerProfile(playerId);
        assertEquals(ProfileVisibility.PRIVATE, fresh.profileVisibility());
        assertFalse(fresh.showOnlineStatus());
        assertFalse(fresh.showProgression());

        fresh.setProfileVisibility(ProfileVisibility.PUBLIC);
        fresh.setShowOnlineStatus(true);
        fresh.setShowProgression(true);
        store().save(fresh);

        PlayerProfile restored = store().load(playerId);
        assertEquals(ProfileVisibility.PUBLIC, restored.profileVisibility());
        assertTrue(restored.showOnlineStatus());
        assertTrue(restored.showProgression());
    }

    @Test
    void legacyProfilesDefaultToPrivateWithoutChangingLeaderboardPrivacy() throws IOException {
        UUID playerId = UUID.randomUUID();
        YamlConfiguration legacy = new YamlConfiguration();
        legacy.set("schema-version", 8);
        legacy.set("player-uuid", playerId.toString());
        legacy.set("counters.leaderboards.hidden", 1L);
        Path directory = temporaryDirectory.resolve("profiles");
        Files.createDirectories(directory);
        Files.writeString(directory.resolve(playerId + ".yml"), legacy.saveToString());

        PlayerProfile restored = store().load(playerId);
        assertEquals(ProfileVisibility.PRIVATE, restored.profileVisibility());
        assertFalse(restored.showOnlineStatus());
        assertFalse(restored.showProgression());
        assertTrue(LeaderboardService.hidden(restored));
    }

    @Test
    void invalidPersistedProfileVisibilityFailsClosedToPrivate() throws IOException {
        UUID playerId = UUID.randomUUID();
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("schema-version", 8);
        yaml.set("player-uuid", playerId.toString());
        yaml.set("preferences.profile-visibility", "EVERYONE_AND_THEIR_DOG");
        Path directory = temporaryDirectory.resolve("profiles");
        Files.createDirectories(directory);
        Files.writeString(directory.resolve(playerId + ".yml"), yaml.saveToString());

        assertEquals(ProfileVisibility.PRIVATE, store().load(playerId).profileVisibility());
    }

    @Test
    void profileLoadResultDistinguishesNewAndRecoveredWithoutTreatingRecoveryAsNew() {
        UUID playerId = UUID.randomUUID();
        PlayerProfile profile = new PlayerProfile(playerId);
        ProfileLoadResult fresh = new ProfileLoadResult(profile, ProfileLoadResult.Origin.NEW);
        ProfileLoadResult recovered = new ProfileLoadResult(profile, ProfileLoadResult.Origin.BACKUP);
        assertTrue(fresh.newlyCreated());
        assertFalse(fresh.recoveredFromBackup());
        assertFalse(recovered.newlyCreated());
        assertTrue(recovered.recoveredFromBackup());
    }

    @Test
    void roundTripsCurrentSchemaOwnershipInstancesAndExactCounters() throws IOException {
        UUID playerId = UUID.randomUUID();
        PlayerProfile profile = new PlayerProfile(playerId);
        var creature = new com.platinum.core.content.ContentId("platinum", "storm_wolf");
        profile.ownContent(creature);
        var firstCreature = new com.platinum.core.content.ContentInstance(
                UUID.randomUUID(), creature, 3, 9_007_199_254_740_993L, "Storm",
                Map.of("health", 47.5D, "bond", 2.0D), Map.of("temperament", "loyal"));
        var secondCreature = com.platinum.core.content.ContentInstance.create(creature);
        profile.addContentInstance(firstCreature);
        profile.addContentInstance(secondCreature);
        profile.unlockSleeve(com.platinum.core.sleeve.SleeveIds.SLEEVE_1);
        profile.equipSleeve(com.platinum.core.sleeve.SleeveIds.SLEEVE_1);
        profile.setLongStatistic("skills.mining.experience", 9_007_199_254_740_993L);
        profile.setStatistic("movement.distance", 123.5D);
        profile.setExperience(250L);
        store().save(profile);

        PlayerProfile restored = store().load(playerId);
        assertEquals(250L, restored.experience());
        assertEquals(9_007_199_254_740_993L, restored.longStatistic("skills.mining.experience"));
        assertEquals(123.5D, restored.statistic("movement.distance"));
        assertTrue(restored.ownsContent(creature));
        assertEquals(2, restored.contentInstances().size());
        var restoredCreature = restored.contentInstance(firstCreature.instanceId()).orElseThrow();
        assertEquals(creature, restoredCreature.contentId());
        assertEquals(9_007_199_254_740_993L, restoredCreature.experience());
        assertEquals("Storm", restoredCreature.customName());
        assertEquals("loyal", restoredCreature.metadata().get("temperament"));
        assertEquals(47.5D, restoredCreature.attributes().get("health"));
        assertTrue(restored.hasSleeve(com.platinum.core.sleeve.SleeveIds.SLEEVE_1));
        assertEquals(com.platinum.core.sleeve.SleeveIds.SLEEVE_1, restored.equippedSleeve().orElseThrow());
    }

    @Test
    void roundTripsProfessionCooldownAndLeaderboardPrivacyPreferences() throws IOException {
        UUID playerId = UUID.randomUUID();
        PlayerProfile profile = new PlayerProfile(playerId);
        profile.setLongStatistic("professions.miner.last-award-at", 1_799_999_999_000L);
        profile.setLongStatistic("leaderboards.hidden", 1L);
        store().save(profile);

        PlayerProfile restored = store().load(playerId);

        assertEquals(1_799_999_999_000L,
                restored.longStatistic("professions.miner.last-award-at"));
        assertTrue(LeaderboardService.hidden(restored));
    }

    @Test
    void recoversLastKnownGoodProfileWhenPrimaryYamlIsDamaged() throws IOException {
        UUID playerId = UUID.randomUUID();
        PlayerProfile first = new PlayerProfile(playerId);
        first.setExperience(100L);
        store().save(first);
        PlayerProfile second = new PlayerProfile(playerId);
        second.setExperience(150L);
        store().save(second);

        Path primary = temporaryDirectory.resolve("profiles").resolve(playerId + ".yml");
        Files.writeString(primary, "schema-version: [broken");
        assertEquals(100L, store().load(playerId).experience());
    }

    @Test
    void preservesGoodBackupWhenSavingOverDamagedPrimaryAndRecoversIfPrimaryDisappears() throws IOException {
        UUID playerId = UUID.randomUUID();
        PlayerProfile first = new PlayerProfile(playerId);
        first.setExperience(100L);
        store().save(first);
        PlayerProfile second = new PlayerProfile(playerId);
        second.setExperience(150L);
        store().save(second);

        Path primary = temporaryDirectory.resolve("profiles").resolve(playerId + ".yml");
        Path backup = temporaryDirectory.resolve("profiles").resolve(playerId + ".yml.bak");
        Files.writeString(primary, "schema-version: [broken");
        PlayerProfile replacement = new PlayerProfile(playerId);
        replacement.setExperience(200L);
        store().save(replacement);

        Files.writeString(primary, "schema-version: [broken");
        assertEquals(100L, store().load(playerId).experience());
        Files.delete(primary);
        assertEquals(100L, store().load(playerId).experience());
        assertTrue(Files.isRegularFile(backup));
    }

    @Test
    void loadsValidOwnedInstancesAndSkipsOnlyInvalidInstanceEntries() throws IOException {
        UUID playerId = UUID.randomUUID();
        UUID validInstanceId = UUID.randomUUID();
        Path directory = temporaryDirectory.resolve("profiles");
        Files.createDirectories(directory);
        Files.writeString(directory.resolve(playerId + ".yml"), """
                schema-version: 6
                player-uuid: %s
                ownership:
                  instances:
                    %s:
                      content-id: platinum:storm_wolf
                      level: 4
                      experience: 250
                      custom-name: Tempest
                      attributes:
                        health: 48.5
                      metadata:
                        temperament: loyal
                    invalid-instance:
                      content-id: not-a-valid-id
                      level: 1
                      experience: 0
                """.formatted(playerId, validInstanceId));

        PlayerProfile restored = store().load(playerId);
        assertEquals(1, restored.contentInstances().size());
        assertEquals("Tempest", restored.contentInstance(validInstanceId).orElseThrow().customName());
        assertTrue(restored.ownsContent(com.platinum.core.content.ContentId.parse("platinum:storm_wolf")));
    }

    @Test
    void existenceIncludesRecoveryBackupAndDeleteRemovesAllProfileCopies() throws IOException {
        UUID playerId = UUID.randomUUID();
        PlayerProfile first = new PlayerProfile(playerId);
        store().save(first);
        PlayerProfile second = new PlayerProfile(playerId);
        second.setExperience(10L);
        store().save(second);

        Path directory = temporaryDirectory.resolve("profiles");
        Path primary = directory.resolve(playerId + ".yml");
        Path backup = directory.resolve(playerId + ".yml.bak");
        Path temporary = directory.resolve(playerId + ".yml.tmp");
        assertTrue(store().exists(playerId));
        Files.delete(primary);
        assertTrue(store().exists(playerId));

        Files.writeString(temporary, "interrupted write");
        assertTrue(store().delete(playerId));
        assertFalse(store().exists(playerId));
        assertFalse(Files.exists(primary));
        assertFalse(Files.exists(backup));
        assertFalse(Files.exists(temporary));
        assertEquals(0L, store().load(playerId).experience());
    }

    @Test
    void migratesRealSchemaFourSkillCountersWithoutRounding() throws IOException {
        UUID playerId = UUID.randomUUID();
        Path directory = temporaryDirectory.resolve("profiles");
        Files.createDirectories(directory);
        Files.writeString(directory.resolve(playerId + ".yml"), """
                schema-version: 4
                player-uuid: %s
                statistics:
                  skills:
                    mining:
                      experience: 125.0
                      level: 2.0
                    fishing:
                      experience: 9007199254740994.0
                """.formatted(playerId));

        PlayerProfile restored = store().load(playerId);
        assertEquals(125L, restored.longStatistic("skills.mining.experience"));
        assertEquals(2L, restored.longStatistic("skills.mining.level"));
        assertEquals(0L, restored.longStatistic("skills.fishing.experience"));
        assertEquals(9_007_199_254_740_994D,
                restored.statistic("skills.fishing.experience"));
    }

    @Test
    void rejectsNegativeProfileSchemaVersions() throws IOException {
        UUID playerId = UUID.randomUUID();
        Path directory = temporaryDirectory.resolve("profiles");
        Files.createDirectories(directory);
        Files.writeString(directory.resolve(playerId + ".yml"),
                "schema-version: -1\nplayer-uuid: " + playerId + "\n");
        assertThrows(IOException.class, () -> store().load(playerId));
    }

    @Test
    void backupRotationFailureDoesNotReplaceThePrimaryProfile() throws IOException {
        UUID playerId = UUID.randomUUID();
        PlayerProfile first = new PlayerProfile(playerId);
        first.setExperience(100L);
        store().save(first);

        Path directory = temporaryDirectory.resolve("profiles");
        Path backup = directory.resolve(playerId + ".yml.bak");
        Files.createDirectory(backup);

        PlayerProfile replacement = new PlayerProfile(playerId);
        replacement.setExperience(200L);
        assertThrows(IOException.class, () -> store().save(replacement));
        assertEquals(100L, store().load(playerId).experience());
    }

    @Test
    void refusesProfilesWrittenByAFutureSchema() throws IOException {
        UUID playerId = UUID.randomUUID();
        Path directory = temporaryDirectory.resolve("profiles");
        Files.createDirectories(directory);
        Files.writeString(directory.resolve(playerId + ".yml"),
                "schema-version: 999\nplayer-uuid: " + playerId + "\n");
        assertThrows(IOException.class, () -> store().load(playerId));
    }

    @Test
    void refusesToTreatDamagedOrMismatchedProfilesAsBackupSources() throws IOException {
        UUID playerId = UUID.randomUUID();
        Path valid = temporaryDirectory.resolve("valid.yml");
        Files.writeString(valid, "schema-version: 4\nplayer-uuid: " + playerId + "\n");
        assertTrue(PlayerProfileStore.isValidProfileFile(valid, playerId));

        Path mismatched = temporaryDirectory.resolve("mismatched.yml");
        Files.writeString(mismatched, "schema-version: 4\nplayer-uuid: " + UUID.randomUUID() + "\n");
        assertFalse(PlayerProfileStore.isValidProfileFile(mismatched, playerId));

        Path damaged = temporaryDirectory.resolve("damaged.yml");
        Files.writeString(damaged, "schema-version: [unterminated");
        assertFalse(PlayerProfileStore.isValidProfileFile(damaged, playerId));
    }


    @Test
    void refusesSymbolicLinkPrimaryAndBackupFiles() throws IOException {
        UUID playerId = UUID.randomUUID();
        Path outside = temporaryDirectory.resolve("outside-profile.yml");
        Files.writeString(outside, "schema-version: 6\nplayer-uuid: " + playerId + "\n");
        Path directory = temporaryDirectory.resolve("profiles");
        Files.createDirectories(directory);
        Path primary = directory.resolve(playerId + ".yml");
        Path backup = directory.resolve(playerId + ".yml.bak");

        try {
            Files.createSymbolicLink(primary, outside);
        } catch (UnsupportedOperationException | SecurityException | IOException unsupported) {
            Assumptions.assumeTrue(false, "Symbolic links are not supported in this test environment.");
            return;
        }
        assertThrows(IOException.class, () -> store().load(playerId));

        Files.delete(primary);
        Files.createSymbolicLink(backup, outside);
        assertThrows(IOException.class, () -> store().load(playerId));
        assertFalse(PlayerProfileStore.isValidProfileFile(backup, playerId));
    }

    @Test
    void migratesOnlyLegacyCountersThatAreExactlyRepresentableAsDoubles() {
        assertTrue(PlayerProfileStore.isSafelyMigratableLegacyCounter(9_007_199_254_740_992D));
        assertTrue(PlayerProfileStore.isSafelyMigratableLegacyCounter(125.0D));
        assertFalse(PlayerProfileStore.isSafelyMigratableLegacyCounter(9_007_199_254_740_994D));
        assertFalse(PlayerProfileStore.isSafelyMigratableLegacyCounter(12.5D));
        assertFalse(PlayerProfileStore.isSafelyMigratableLegacyCounter(-1.0D));
        assertFalse(PlayerProfileStore.isSafelyMigratableLegacyCounter(Double.NaN));
    }

    @Test
    void restoresNestedLongCounterPathsWithoutFloatingPointConversion() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("counters.skills.mining.experience", 9_007_199_254_740_993L);
        Map<String, Long> restored =
                PlayerProfileStore.flattenLongCounters(yaml.getConfigurationSection("counters"));
        assertEquals(9_007_199_254_740_993L, restored.get("skills.mining.experience"));
    }

    @Test
    void restoresNestedStatisticPathsAsDottedProfileKeys() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("statistics.movement.distance", 125.75D);
        yaml.set("statistics.combat.hostile_mobs_killed", 9.0D);
        yaml.set("statistics.progression.mob_kill.last_award_at", 1_800_000_000_000D);

        Map<String, Double> restored =
                PlayerProfileStore.flattenStatistics(yaml.getConfigurationSection("statistics"));

        assertEquals(125.75D, restored.get("movement.distance"));
        assertEquals(9.0D, restored.get("combat.hostile_mobs_killed"));
        assertEquals(1_800_000_000_000D,
                restored.get("progression.mob_kill.last_award_at"));
    }
    @Test
    void migratesUnversionedSchemaZeroProfileAndPreservesExactLegacyCounters() throws IOException {
        UUID playerId = UUID.randomUUID();
        Path directory = temporaryDirectory.resolve("profiles");
        Files.createDirectories(directory);
        Files.writeString(directory.resolve(playerId + ".yml"), """
                player-uuid: %s
                progression:
                  experience: 75
                  level: 2
                statistics:
                  skills:
                    mining:
                      experience: 125.0
                      level: 2.0
                """.formatted(playerId));

        PlayerProfile restored = store().load(playerId);
        assertEquals(75L, restored.experience());
        assertEquals(2, restored.level());
        assertEquals(125L, restored.longStatistic("skills.mining.experience"));
        assertEquals(2L, restored.longStatistic("skills.mining.level"));
    }


    @Test
    void roundTripsDurableCompanionEntityIdentityAndState() throws IOException {
        UUID playerId = UUID.randomUUID();
        UUID entityId = UUID.randomUUID();
        PlayerProfile profile = new PlayerProfile(playerId);
        var companion = com.platinum.core.adventure.CompanionRoster.register(
                profile, entityId, "WOLF", 3);
        com.platinum.core.adventure.CompanionRoster.setState(profile, companion.instanceId(),
                com.platinum.core.adventure.CompanionRoster.State.STABLED);
        store().save(profile);

        PlayerProfile restored = store().load(playerId);
        var restoredCompanion = com.platinum.core.adventure.CompanionRoster
                .findByEntityId(restored, entityId).orElseThrow();

        assertEquals(companion.instanceId(), restoredCompanion.instanceId());
        assertEquals("stabled", restoredCompanion.metadata().get("state"));
        assertEquals(0, com.platinum.core.adventure.CompanionRoster.activeCount(restored));
    }


    @Test
    void profileImportRejectsSymlinkedExportWithoutReadingOrChangingItsTarget() throws Exception {
        UUID playerId = UUID.randomUUID();
        Path outside = temporaryDirectory.resolve("outside-export.yml");
        Path linkedExport = temporaryDirectory.resolve("linked-export.yml");
        String original = "external export target must remain untouched";
        Files.writeString(outside, original);
        try {
            Files.createSymbolicLink(linkedExport, outside.getFileName());
        } catch (UnsupportedOperationException | SecurityException | IOException unsupported) {
            Assumptions.assumeTrue(false, "Symbolic links are not supported in this test environment.");
            return;
        }

        assertThrows(IOException.class, () -> store().importProfile(playerId, linkedExport));
        assertEquals(original, Files.readString(outside));
        assertFalse(Files.exists(temporaryDirectory.resolve("profiles").resolve(playerId + ".yml")));
    }


    @Test
    void acceptsLegacyProfileSnapshotsWithoutAnEmbeddedPlayerUuid() throws Exception {
        UUID playerId = UUID.randomUUID();
        Path legacy = temporaryDirectory.resolve("legacy-profile.yml");
        Files.writeString(legacy, "schema-version: 0\nprogression:\n  experience: 12\n");
        assertTrue(PlayerProfileStore.isValidProfileFile(legacy, playerId));
    }


    @Test
    void profileSaveRejectsSymlinkedBackupTemporaryWithoutChangingPrimaryOrTarget() throws Exception {
        UUID playerId = UUID.randomUUID();
        Path directory = temporaryDirectory.resolve("profiles");
        Files.createDirectories(directory);
        Path primary = directory.resolve(playerId + ".yml");
        Path backupTemporary = directory.resolve(playerId + ".yml.bak.tmp");
        Path outside = temporaryDirectory.resolve("outside-backup.tmp");
        YamlConfiguration original = new YamlConfiguration();
        original.set("schema-version", PlayerProfile.CURRENT_SCHEMA_VERSION);
        original.set("player-uuid", playerId.toString());
        original.set("progression.experience", 45L);
        Files.writeString(primary, original.saveToString());
        String external = "outside profile backup target";
        Files.writeString(outside, external);
        try {
            Files.createSymbolicLink(backupTemporary, outside.getFileName());
        } catch (UnsupportedOperationException | SecurityException | IOException unsupported) {
            Assumptions.assumeTrue(false, "Symbolic links are not supported in this test environment.");
            return;
        }

        PlayerProfile replacement = new PlayerProfile(playerId);
        replacement.setExperience(90L);
        assertThrows(IOException.class, () -> store().save(replacement));
        assertEquals(45L, store().load(playerId).experience());
        assertEquals(external, Files.readString(outside));
    }


    @Test
    void rejectsMalformedUtf8ProfileAndPreservesTheOriginalBytes() throws Exception {
        UUID playerId = UUID.randomUUID();
        Path directory = temporaryDirectory.resolve("profiles");
        Files.createDirectories(directory);
        Path primary = directory.resolve(playerId + ".yml");
        byte[] malformed = new byte[] { 's', 'c', 'h', 'e', 'm', 'a', '-', 'v', 'e', 'r', 's', 'i', 'o', 'n',
                ':', ' ', '1', (byte) 0xC3 };
        Files.write(primary, malformed);

        assertThrows(IOException.class, () -> store().load(playerId));
        assertArrayEquals(malformed, Files.readAllBytes(primary));
    }



    @Test
    void testScopeKeepsPlayerProfilesAndExportsSeparateFromLiveAndOtherSessions() throws Exception {
        UUID playerId = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();
        PlayerProfileStore test = new PlayerProfileStore(temporaryDirectory,
                Logger.getLogger("profile-test-scope"),
                com.platinum.core.setup.TestModeStorageScope.test(sessionId));
        PlayerProfileStore live = new PlayerProfileStore(temporaryDirectory,
                Logger.getLogger("profile-test-scope"),
                com.platinum.core.setup.TestModeStorageScope.live());
        PlayerProfileStore other = new PlayerProfileStore(temporaryDirectory,
                Logger.getLogger("profile-test-scope"),
                com.platinum.core.setup.TestModeStorageScope.test(UUID.randomUUID()));

        PlayerProfile profile = new PlayerProfile(playerId);
        profile.setExperience(321L);
        test.save(profile);

        assertEquals(321L, test.load(playerId).experience());
        assertEquals(0L, live.load(playerId).experience());
        assertEquals(0L, other.load(playerId).experience());
        Path scopedRoot = temporaryDirectory.resolve("test-" + sessionId);
        assertTrue(Files.exists(scopedRoot.resolve("profiles").resolve(playerId + ".yml")));
        assertTrue(test.exportProfile(playerId).startsWith(scopedRoot.resolve("profile-exports")));
    }
}
