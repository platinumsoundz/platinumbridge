package com.platinum.core.profile;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CharacterStatProviderTest {
    @Test
    void enabledSnapshotUsesOneCanonicalBuildCalculationAndNamedUnits() {
        var builds = new CharacterBuildService(100, 5);
        var provider = new CharacterStatProvider(builds);
        var profile = new PlayerProfile(UUID.randomUUID());
        profile.setLevel(6);
        profile.setLongStatistic("skills.defense.experience", 1625L);
        profile.setLongStatistic("skills.agility.experience", 350L);
        assertTrue(builds.unlock(profile, "endurance") == CharacterBuildService.PurchaseResult.UNLOCKED);

        var snapshot = provider.snapshot(profile, true);
        assertTrue(snapshot.enabled());
        assertEquals(6, snapshot.values().size());
        assertEquals(22.0D, snapshot.valueOrBase("health"));
        assertEquals(107.0D, snapshot.valueOrBase("stamina"));
        assertEquals(CharacterStatProvider.Unit.HEALTH_POINTS,
                snapshot.find("health").orElseThrow().definition().unit());
        assertEquals(CharacterStatProvider.Unit.MULTIPLIER,
                snapshot.find("damage").orElseThrow().definition().unit());
        assertEquals(2.0D, snapshot.find("health").orElseThrow().bonus());
        assertEquals(2.0D, snapshot.find("health").orElseThrow().sources().get("build:endurance"));
        assertEquals(2.0D, snapshot.find("stamina").orElseThrow().sources().get("skill:agility"));
        assertThrows(UnsupportedOperationException.class, () -> snapshot.values().clear());
        assertThrows(UnsupportedOperationException.class,
                () -> snapshot.find("health").orElseThrow().sources().clear());
    }

    @Test
    void disabledBuildFeatureExposesNoActiveBonusesOrPrestige() {
        var provider = new CharacterStatProvider(new CharacterBuildService(100, 5));
        var profile = new PlayerProfile(UUID.randomUUID());
        profile.setLongStatistic("build.prestige", 9L);
        profile.setLongStatistic("build.tree.endurance", 1L);

        var snapshot = provider.snapshot(profile, false);
        assertFalse(snapshot.enabled());
        assertTrue(snapshot.values().isEmpty());
        assertEquals(20.0D, snapshot.valueOrBase("health"));
        assertEquals(1.0D, snapshot.valueOrBase("damage"));
        assertEquals(0, snapshot.prestige());
    }

    @Test
    void providerRejectsUnknownStatIdsAndNonFiniteValues() {
        var provider = new CharacterStatProvider(new CharacterBuildService(100, 5));
        assertThrows(IllegalArgumentException.class,
                () -> provider.snapshot(new PlayerProfile(UUID.randomUUID()), true).valueOrBase("unknown"));
        assertThrows(IllegalArgumentException.class, () -> new CharacterStatProvider.Value(
                new CharacterStatProvider.Definition("health", "Health",
                        CharacterStatProvider.Unit.HEALTH_POINTS, 20.0D, "base"),
                Double.NaN, 0.0D));
        var health = new CharacterStatProvider.Definition("health", "Health",
                CharacterStatProvider.Unit.HEALTH_POINTS, 20.0D, "base");
        assertThrows(IllegalArgumentException.class, () -> new CharacterStatProvider.Value(
                health, 22.0D, 2.0D, java.util.Map.of("skill:agility", 1.0D)));
        assertThrows(IllegalArgumentException.class, () -> new CharacterStatProvider.Value(
                health, 23.0D, 2.0D, java.util.Map.of("build:endurance", 2.0D)));
    }
    @Test
    void snapshotRejectsMismatchedStatKeysAndInvalidSourceIds() {
        var health = new CharacterStatProvider.Definition("health", "Health",
                CharacterStatProvider.Unit.HEALTH_POINTS, 20.0D, "base");
        var value = new CharacterStatProvider.Value(health, 22.0D, 2.0D, java.util.Map.of("build:endurance", 2.0D));
        assertThrows(IllegalArgumentException.class,
                () -> new CharacterStatProvider.Snapshot(true, java.util.Map.of("damage", value), 0));
        assertThrows(IllegalArgumentException.class,
                () -> new CharacterStatProvider.Value(health, 22.0D, 2.0D,
                        java.util.Map.of(" ", 2.0D)));
        assertThrows(IllegalArgumentException.class,
                () -> new CharacterStatProvider.Value(health, 22.0D, 2.0D,
                        java.util.Map.of("x".repeat(97), 2.0D)));
        var unknown = new CharacterStatProvider.Definition("unknown", "Unknown",
                CharacterStatProvider.Unit.MULTIPLIER, 1.0D, "base");
        assertThrows(IllegalArgumentException.class,
                () -> new CharacterStatProvider.Snapshot(true,
                        java.util.Map.of("unknown", new CharacterStatProvider.Value(unknown, 1.0D, 0.0D)), 0));
        assertThrows(IllegalArgumentException.class,
                () -> new CharacterStatProvider.Snapshot(true, java.util.Map.of("health", value), 0));
        assertThrows(IllegalArgumentException.class, () -> new CharacterStatProvider.Value(
                health, 22.0D, 2.0D,
                java.util.Map.of("BUILD:ENDURANCE", 1.0D, "build:endurance", 1.0D)));
    }

}
