package com.platinum.config;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ConfigSchemaTest {

    @Test
    void exposesImmutableTypedDefinitionsAndDefaultsToRestartRequired() {
        var definitions = ConfigSchema.definitions();
        assertFalse(definitions.isEmpty());
        assertTrue(definitions.stream().anyMatch(rule ->
                rule.path().equals("core.progression.maximum-level")
                        && rule.type() == ConfigSchema.ValueType.INTEGER
                        && rule.fallback().equals(1_000_000)));
        assertEquals(ConfigSchema.ReloadPolicy.RESTART_REQUIRED,
                ConfigSchema.reloadPolicy("core.progression.maximum-level"));
        assertEquals(ConfigSchema.ReloadPolicy.RESTART_REQUIRED,
                ConfigSchema.reloadPolicy("unknown.extension.setting"));
        assertThrows(UnsupportedOperationException.class, () -> definitions.clear());
    }


    @Test
    void onlyTheDynamicWarDamageMultiplierIsExplicitlyLiveReloadable() {
        assertEquals(ConfigSchema.ReloadPolicy.LIVE,
                ConfigSchema.reloadPolicy("core.community.diplomacy.war-damage-multiplier"));
        assertEquals(ConfigSchema.ReloadPolicy.RESTART_REQUIRED,
                ConfigSchema.reloadPolicy("core.combat.tag-duration-ms"));
        assertEquals(ConfigSchema.ReloadPolicy.SERVICE_RELOAD,
                ConfigSchema.reloadPolicy("core.hud.update-interval-ticks"));
        assertEquals(ConfigSchema.ReloadPolicy.SERVICE_RELOAD,
                ConfigSchema.reloadPolicy("core.explorer.scope.maximum-range"));
        assertEquals(ConfigSchema.ReloadPolicy.SERVICE_RELOAD,
                ConfigSchema.reloadPolicy("core.explorer.scope.cooldown-ms"));
        var serviceReloadPaths = ConfigSchema.definitions().stream()
                .filter(definition -> definition.reloadPolicy() == ConfigSchema.ReloadPolicy.SERVICE_RELOAD)
                .map(ConfigSchema.Definition::path)
                .collect(java.util.stream.Collectors.toUnmodifiableSet());
        assertEquals(java.util.Set.of("core.hud.update-interval-ticks",
                "core.explorer.scope.maximum-range", "core.explorer.scope.cooldown-ms"), serviceReloadPaths);
        YamlConfiguration config = new YamlConfiguration();
        config.set("core.community.diplomacy.war-damage-multiplier", 2.5D);
        var issues = ConfigSchema.validate(config);
        assertEquals(1, issues.size());
        assertEquals(1.10D, config.getDouble("core.community.diplomacy.war-damage-multiplier"), 0.000001D);
    }

    @Test
    void validatesExplorerScopeSettingsWithinTheirServiceReloadBounds() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("core.explorer.scope.maximum-range", 100.0D);
        config.set("core.explorer.scope.cooldown-ms", 100L);

        var issues = ConfigSchema.validate(config);

        assertTrue(issues.stream().anyMatch(issue -> issue.path().equals("core.explorer.scope.maximum-range")));
        assertTrue(issues.stream().anyMatch(issue -> issue.path().equals("core.explorer.scope.cooldown-ms")));
        assertEquals(24.0D, config.getDouble("core.explorer.scope.maximum-range"), 0.000001D);
        assertEquals(1_200L, config.getLong("core.explorer.scope.cooldown-ms"));
    }

    @Test
    void normalizesQuotedNumericGatheringAndProfessionSettings() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("core.gathering.maximum-chain-blocks", "8");
        config.set("core.gathering.maximum-radius", "4");
        config.set("core.professions.money-payouts.miner", "1.25");
        config.set("core.professions.money-cooldowns-ms.miner", "2000");
        config.set("core.professions.money-daily-caps.miner", "150.00");

        assertTrue(ConfigSchema.validate(config).isEmpty());
        assertEquals(8, config.getInt("core.gathering.maximum-chain-blocks"));
        assertEquals(4, config.getInt("core.gathering.maximum-radius"));
        assertEquals(1.25D, config.getDouble("core.professions.money-payouts.miner"), 0.000001D);
        assertEquals(2000L, config.getLong("core.professions.money-cooldowns-ms.miner"));
        assertEquals(150.00D, config.getDouble("core.professions.money-daily-caps.miner"), 0.000001D);
    }

    @Test
    void suppliesNewProfessionEconomyDefaultsToExistingConfigurations() {
        YamlConfiguration config = new YamlConfiguration();

        assertTrue(ConfigSchema.validate(config).isEmpty());
        assertFalse(config.getBoolean("core.professions.require-active-job"));
        assertEquals(2.00D, config.getDouble("core.professions.money-payouts.blacksmith"), 0.000001D);
        assertEquals(150.00D, config.getDouble("core.professions.money-daily-caps.blacksmith"), 0.000001D);
        assertEquals(2000L, config.getLong("core.professions.money-cooldowns-ms.blacksmith"));
    }

    @Test
    void quotedNumericGatheringValuesStillRespectSafeBounds() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("core.gathering.maximum-chain-blocks", "17");
        config.set("core.gathering.maximum-radius", "0");

        List<ConfigSchema.ValidationIssue> issues = ConfigSchema.validate(config);

        assertEquals(2, issues.size());
        assertEquals(8, config.getInt("core.gathering.maximum-chain-blocks"));
        assertEquals(4, config.getInt("core.gathering.maximum-radius"));
    }

    @Test
    void replacesInvalidTypedValuesWithSafeInMemoryDefaults() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("core.progression.maximum-level", "one million");
        config.set("core.modules.profiles.enabled", "yes");
        config.set("core.modules.trade.enabled", "yes");
        config.set("core.movement.costs.air-dash", -5);

        List<ConfigSchema.ValidationIssue> issues = ConfigSchema.validate(config);

        assertEquals(4, issues.size());
        assertEquals(1_000_000, config.getInt("core.progression.maximum-level"));
        assertTrue(config.getBoolean("core.modules.profiles.enabled"));
        assertFalse(config.getBoolean("core.modules.trade.enabled"));
        assertEquals(12.0D, config.getDouble("core.movement.costs.air-dash"), 0.0001D);
    }

    @Test
    void acceptsValidConfiguredValuesWithoutChangingThem() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("core.progression.maximum-level", 250_000);
        config.set("core.modules.sleeves.enabled", false);
        config.set("mechanics.double-jump.base-height", 1.25D);

        assertTrue(ConfigSchema.validate(config).isEmpty());
        assertEquals(250_000, config.getInt("core.progression.maximum-level"));
        assertFalse(config.getBoolean("core.modules.sleeves.enabled"));
        assertEquals(1.25D, config.getDouble("mechanics.double-jump.base-height"), 0.0001D);
    }
    @Test
    void replacesUnsafeSurvivalValuesAndKeepsIndependentFeatureToggles() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("core.survival.tick-seconds", 1);
        config.set("core.survival.thirst.drain-per-minute", -4.0D);
        config.set("core.survival.injuries.bleeding-chance", 2.0D);
        config.set("core.survival.events.acid-rain-enabled", "sometimes");
        config.set("core.survival.features.stamina", false);

        List<ConfigSchema.ValidationIssue> issues = ConfigSchema.validate(config);

        assertEquals(4, issues.size());
        assertEquals(10L, config.getLong("core.survival.tick-seconds"));
        assertEquals(0.8D, config.getDouble("core.survival.thirst.drain-per-minute"), 0.000001D);
        assertEquals(0.15D, config.getDouble("core.survival.injuries.bleeding-chance"), 0.000001D);
        assertTrue(config.getBoolean("core.survival.events.acid-rain-enabled"));
        assertFalse(config.getBoolean("core.survival.features.stamina"));
    }

    @Test
    void acceptsValidSurvivalTuningAndIndependentDisableSwitches() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("core.survival.tick-seconds", 15L);
        config.set("core.survival.temperature.change-per-minute", 0.4D);
        config.set("core.survival.features.thirst", false);
        config.set("core.survival.features.world-events", false);

        assertTrue(ConfigSchema.validate(config).isEmpty());
        assertEquals(15L, config.getLong("core.survival.tick-seconds"));
        assertFalse(config.getBoolean("core.survival.features.thirst"));
        assertFalse(config.getBoolean("core.survival.features.world-events"));
    }


    @Test
    void eventDirectorLimitsAndNewEventTypesFailClosed() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("core.survival.event-director.enabled", "yes");
        config.set("core.survival.event-director.max-scheduled-events", 999);
        config.set("core.survival.event-director.maximum-region-blocks", 999999);
        config.set("core.survival.event-director.action-cooldown-ms", 10L);
        config.set("core.survival.event-director.minimum-reward-contribution", -1.0D);
        config.set("core.survival.event-director.reward-xp", -1L);
        config.set("core.survival.event-types.flood", "enabled");

        var issues = ConfigSchema.validate(config);

        assertEquals(7, issues.size());
        assertFalse(config.getBoolean("core.survival.event-director.enabled"));
        assertEquals(32, config.getInt("core.survival.event-director.max-scheduled-events"));
        assertEquals(65536, config.getInt("core.survival.event-director.maximum-region-blocks"));
        assertEquals(2000L, config.getLong("core.survival.event-director.action-cooldown-ms"));
        assertEquals(10.0D, config.getDouble("core.survival.event-director.minimum-reward-contribution"));
        assertEquals(50L, config.getLong("core.survival.event-director.reward-xp"));
        assertFalse(config.getBoolean("core.survival.event-types.flood"));
    }

    @Test
    void acceptsDisabledEventDirectorDefaults() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("core.survival.event-director.enabled", false);
        config.set("core.survival.event-director.max-scheduled-events", 32);
        config.set("core.survival.event-director.maximum-region-blocks", 65536);
        config.set("core.survival.event-director.action-cooldown-ms", 2000L);
        config.set("core.survival.event-director.minimum-reward-contribution", 10.0D);
        config.set("core.survival.event-director.reward-xp", 50L);
        config.set("core.survival.event-types.flood", false);

        assertTrue(ConfigSchema.validate(config).isEmpty());
    }

    @Test
    void economyMonitoringThresholdsAndTradeVerificationAreValidated() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("core.trade.escrow-verified", "yes");
        config.set("core.economy.monitor.large-transaction-threshold", -5.0);
        config.set("core.economy.monitor.rapid-transaction-limit", 1);
        config.set("core.economy.monitor.window-seconds", 0L);

        var issues = ConfigSchema.validate(config);

        assertEquals(4, issues.size());
        assertFalse(config.getBoolean("core.trade.escrow-verified"));
        assertEquals(10_000.0D, config.getDouble("core.economy.monitor.large-transaction-threshold"));
        assertEquals(8, config.getInt("core.economy.monitor.rapid-transaction-limit"));
        assertEquals(60L, config.getLong("core.economy.monitor.window-seconds"));
    }

    @Test
    void validatesMarketplaceLimitsAndFeeBounds() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("core.modules.marketplace.enabled", "yes");
        config.set("core.marketplace.enabled", "no");
        config.set("core.marketplace.maximum-listings-per-player", 0);
        config.set("core.marketplace.offer-expiry-minutes", 99999L);
        config.set("core.marketplace.fee-percent", 0.5D);

        var issues = ConfigSchema.validate(config);

        assertEquals(5, issues.size());
        assertTrue(config.getBoolean("core.modules.marketplace.enabled"));
        assertTrue(config.getBoolean("core.marketplace.enabled"));
        assertEquals(10, config.getInt("core.marketplace.maximum-listings-per-player"));
        assertEquals(120L, config.getLong("core.marketplace.offer-expiry-minutes"));
        assertEquals(0.05D, config.getDouble("core.marketplace.fee-percent"), 0.000001D);
    }

    @Test
    void validatesAdventureAndVehicleFeatureSwitchesAndBounds() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("core.adventure.enabled", "sometimes");
        config.set("core.adventure.bestiary.enabled", "true");
        config.set("core.adventure.pets.enabled", "no");
        config.set("core.adventure.pets.maximum-per-player", 99);
        config.set("core.adventure.exploration.enabled", "yes");
        config.set("core.adventure.exploration.maximum-biomes", 0);
        config.set("core.adventure.activities.enabled", "yes");
        config.set("core.adventure.activities.interval-minutes", 0);
        config.set("core.adventure.activities.duration-minutes", 999);
        config.set("core.adventure.activities.kills-to-complete", 101);
        config.set("core.adventure.activities.reward-xp", -1L);
        config.set("core.vehicles.enabled", "yes");
        config.set("core.vehicles.garage.enabled", "no");
        config.set("core.vehicles.racing.enabled", "no");
        config.set("core.vehicles.racing.reward-xp", 251L);

        List<ConfigSchema.ValidationIssue> issues = ConfigSchema.validate(config);

        assertEquals(15, issues.size());
        assertFalse(config.getBoolean("core.adventure.enabled"));
        assertFalse(config.getBoolean("core.adventure.bestiary.enabled"));
        assertFalse(config.getBoolean("core.adventure.pets.enabled"));
        assertFalse(config.getBoolean("core.adventure.exploration.enabled"));
        assertFalse(config.getBoolean("core.adventure.activities.enabled"));
        assertEquals(3, config.getInt("core.adventure.pets.maximum-per-player"));
        assertEquals(256, config.getInt("core.adventure.exploration.maximum-biomes"));
        assertEquals(60, config.getInt("core.adventure.activities.interval-minutes"));
        assertEquals(20, config.getInt("core.adventure.activities.duration-minutes"));
        assertEquals(10, config.getInt("core.adventure.activities.kills-to-complete"));
        assertEquals(50L, config.getLong("core.adventure.activities.reward-xp"));
        assertFalse(config.getBoolean("core.vehicles.enabled"));
        assertFalse(config.getBoolean("core.vehicles.garage.enabled"));
        assertFalse(config.getBoolean("core.vehicles.racing.enabled"));
        assertEquals(25L, config.getLong("core.vehicles.racing.reward-xp"));
    }

    @Test
    void validatesCompanionProgressionSettingsAndDefaults() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("core.adventure.pets.progression.enabled", "sometimes");
        config.set("core.adventure.pets.progression.xp-per-kill", 0L);
        config.set("core.adventure.pets.progression.experience-per-level", 1L);
        config.set("core.adventure.pets.progression.maximum-level", 101);
        config.set("core.adventure.pets.progression.range-blocks", 99);

        var issues = ConfigSchema.validate(config);

        assertEquals(5, issues.size());
        assertFalse(config.getBoolean("core.adventure.pets.progression.enabled"));
        assertEquals(5L, config.getLong("core.adventure.pets.progression.xp-per-kill"));
        assertEquals(100L, config.getLong("core.adventure.pets.progression.experience-per-level"));
        assertEquals(20, config.getInt("core.adventure.pets.progression.maximum-level"));
        assertEquals(12, config.getInt("core.adventure.pets.progression.range-blocks"));

        YamlConfiguration safe = new YamlConfiguration();
        safe.set("core.adventure.pets.progression.enabled", false);
        safe.set("core.adventure.pets.progression.xp-per-kill", 5L);
        safe.set("core.adventure.pets.progression.experience-per-level", 100L);
        safe.set("core.adventure.pets.progression.maximum-level", 20);
        safe.set("core.adventure.pets.progression.range-blocks", 12);
        assertTrue(ConfigSchema.validate(safe).isEmpty());
    }

    @Test
    void acceptsSafeDisabledAdventureAndVehicleDefaults() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("core.adventure.enabled", false);
        config.set("core.adventure.bestiary.enabled", false);
        config.set("core.adventure.pets.enabled", false);
        config.set("core.adventure.pets.maximum-per-player", 3);
        config.set("core.adventure.exploration.enabled", false);
        config.set("core.adventure.exploration.maximum-biomes", 256);
        config.set("core.adventure.activities.enabled", false);
        config.set("core.adventure.activities.interval-minutes", 60);
        config.set("core.adventure.activities.duration-minutes", 20);
        config.set("core.adventure.activities.kills-to-complete", 10);
        config.set("core.adventure.activities.reward-xp", 50L);
        config.set("core.vehicles.enabled", false);
        config.set("core.vehicles.garage.enabled", false);
        config.set("core.vehicles.racing.enabled", false);
        config.set("core.vehicles.racing.reward-xp", 25L);
        config.set("core.dungeons.enabled", false);
        config.set("core.dungeons.arena.enabled", false);

        assertTrue(ConfigSchema.validate(config).isEmpty());
    }


    @Test
    void dungeonAndArenaFeatureGatesFailClosed() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("core.dungeons.enabled", "yes");
        config.set("core.dungeons.arena.enabled", "enabled");

        var issues = ConfigSchema.validate(config);

        assertEquals(2, issues.size());
        assertFalse(config.getBoolean("core.dungeons.enabled"));
        assertFalse(config.getBoolean("core.dungeons.arena.enabled"));
    }

    @Test
    void validatesTeleportRequestFeatureGate() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("core.community.teleport-requests.enabled", "sometimes");

        var issues = ConfigSchema.validate(config);

        assertEquals(1, issues.size());
        assertFalse(config.getBoolean("core.community.teleport-requests.enabled"));

        config.set("core.community.teleport-requests.enabled", true);
        assertTrue(ConfigSchema.validate(config).isEmpty());
    }
}
