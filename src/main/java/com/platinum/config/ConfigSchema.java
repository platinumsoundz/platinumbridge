package com.platinum.config;

import org.bukkit.configuration.ConfigurationSection;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Small typed allowlist for safety-critical configuration values. Invalid
 * values are replaced in memory with documented safe defaults and reported.
 * Validation itself never writes the user's config file.
 */
public final class ConfigSchema {
    public record ValidationIssue(String path, String expected, Object fallback) { }
    public enum ValueType { BOOLEAN, INTEGER, LONG, DECIMAL }
    public enum ReloadPolicy { LIVE, SERVICE_RELOAD, RESTART_REQUIRED }

    /** Public immutable metadata for a validated configuration value. */
    public record Definition(String path, ValueType type, double minimum, double maximum,
                             Object fallback, ReloadPolicy reloadPolicy) { }

    private enum Kind { BOOLEAN, INTEGER, LONG, DECIMAL }
    private record Rule(String path, Kind kind, double minimum, double maximum,
                        Object fallback, ReloadPolicy reloadPolicy) {
        private Rule(String path, Kind kind, double minimum, double maximum, Object fallback) {
            this(path, kind, minimum, maximum, fallback, ReloadPolicy.RESTART_REQUIRED);
        }
    }

    private static final List<Rule> RULES = List.of(
            // Adventure and vehicle module services may load while their gameplay remains opt-in.
            new Rule("core.adventure.enabled", Kind.BOOLEAN, 0, 1, false),
            new Rule("core.adventure.bestiary.enabled", Kind.BOOLEAN, 0, 1, false),
            new Rule("core.adventure.pets.enabled", Kind.BOOLEAN, 0, 1, false),
            new Rule("core.adventure.pets.maximum-per-player", Kind.INTEGER, 1, 10, 3),
            new Rule("core.adventure.pets.progression.enabled", Kind.BOOLEAN, 0, 1, false),
            new Rule("core.adventure.pets.progression.xp-per-kill", Kind.LONG, 1, 25, 5L),
            new Rule("core.adventure.pets.progression.experience-per-level", Kind.LONG, 10, 10_000, 100L),
            new Rule("core.adventure.pets.progression.maximum-level", Kind.INTEGER, 1, 100, 20),
            new Rule("core.adventure.pets.progression.range-blocks", Kind.INTEGER, 4, 32, 12),
            new Rule("core.adventure.exploration.enabled", Kind.BOOLEAN, 0, 1, false),
            new Rule("core.adventure.exploration.maximum-biomes", Kind.INTEGER, 1, 512, 256),
            new Rule("core.adventure.activities.enabled", Kind.BOOLEAN, 0, 1, false),
            new Rule("core.adventure.activities.interval-minutes", Kind.INTEGER, 10, 1_440, 60),
            new Rule("core.adventure.activities.duration-minutes", Kind.INTEGER, 5, 60, 20),
            new Rule("core.adventure.activities.kills-to-complete", Kind.INTEGER, 1, 100, 10),
            new Rule("core.adventure.activities.reward-xp", Kind.LONG, 1, 500, 50L),
            new Rule("core.vehicles.enabled", Kind.BOOLEAN, 0, 1, false),
            new Rule("core.vehicles.garage.enabled", Kind.BOOLEAN, 0, 1, false),
            new Rule("core.vehicles.racing.enabled", Kind.BOOLEAN, 0, 1, false),
            new Rule("core.vehicles.racing.reward-xp", Kind.LONG, 1, 250, 25L),
            new Rule("core.progression.base-xp-per-level", Kind.LONG, 1, 1_000_000_000L, 100L),
            new Rule("core.progression.increment-per-level", Kind.LONG, 0, 1_000_000_000L, 50L),
            new Rule("core.progression.maximum-level", Kind.INTEGER, 1, 1_000_000, 1_000_000),
            new Rule("core.progression.build.levels-per-point", Kind.INTEGER, 1, 25, 5),
            new Rule("core.hud.update-interval-ticks", Kind.INTEGER, 1, 1_200, 20, ReloadPolicy.SERVICE_RELOAD),
            new Rule("core.explorer.scope.maximum-range", Kind.DECIMAL, 1.0D, 64.0D, 24.0D, ReloadPolicy.SERVICE_RELOAD),
            new Rule("core.explorer.scope.cooldown-ms", Kind.LONG, 250L, 10_000L, 1_200L, ReloadPolicy.SERVICE_RELOAD),
            new Rule("core.movement.costs.double-jump", Kind.DECIMAL, 0, 10_000, 5.0D),
            new Rule("core.movement.costs.air-dash", Kind.DECIMAL, 0, 10_000, 12.0D),
            new Rule("core.movement.costs.combat-roll", Kind.DECIMAL, 0, 10_000, 8.0D),
            new Rule("core.movement.cooldowns.double-jump-ms", Kind.LONG, 0, 600_000, 1_100L),
            new Rule("core.movement.cooldowns.air-dash-ms", Kind.LONG, 0, 600_000, 1_800L),
            new Rule("core.movement.cooldowns.combat-roll-ms", Kind.LONG, 0, 600_000, 1_400L),
            new Rule("mechanics.double-jump.base-height", Kind.DECIMAL, 0.1, 3.0, 0.6D),
            new Rule("mechanics.air-dash.multiplier", Kind.DECIMAL, 0.1, 5.0, 1.2D),
            new Rule("mechanics.combat-roll.multiplier", Kind.DECIMAL, 0.1, 5.0, 1.2D),
            new Rule("core.modules.profiles.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.modules.spawn-village.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.modules.quests.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.modules.community.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.modules.properties.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.spawn-village.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.spawn-village.maximum-blueprint-blocks", Kind.INTEGER, 64, 32768, 32768),
            new Rule("core.spawn-village.apply-blocks-per-tick", Kind.INTEGER, 1, 500, 100),
            new Rule("core.spawn-village.edit-idle-timeout-seconds", Kind.INTEGER, 30, 3600, 600),
            new Rule("core.spawn-village.region.min-x", Kind.INTEGER, -30_000_000, 30_000_000, 0),
            new Rule("core.spawn-village.region.max-x", Kind.INTEGER, -30_000_000, 30_000_000, -1),
            new Rule("core.spawn-village.region.min-y", Kind.INTEGER, -64, 320, 0),
            new Rule("core.spawn-village.region.max-y", Kind.INTEGER, -64, 320, -1),
            new Rule("core.spawn-village.region.min-z", Kind.INTEGER, -30_000_000, 30_000_000, 0),
            new Rule("core.spawn-village.region.max-z", Kind.INTEGER, -30_000_000, 30_000_000, -1),
            new Rule("core.spawn-village.spawn-location.x", Kind.DECIMAL, -30_000_000, 30_000_000, 0.0D),
            new Rule("core.spawn-village.spawn-location.y", Kind.DECIMAL, -64, 320, 0.0D),
            new Rule("core.spawn-village.spawn-location.z", Kind.DECIMAL, -30_000_000, 30_000_000, 0.0D),
            new Rule("core.spawn-village.spawn-location.yaw", Kind.DECIMAL, -360, 360, 0.0D),
            new Rule("core.spawn-village.spawn-location.pitch", Kind.DECIMAL, -90, 90, 0.0D),
            new Rule("core.quests.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.dungeons.enabled", Kind.BOOLEAN, 0, 1, false),
            new Rule("core.dungeons.arena.enabled", Kind.BOOLEAN, 0, 1, false),
            new Rule("core.community.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.community.maximum-party-size", Kind.INTEGER, 2, 10, 5),
            new Rule("core.community.maximum-guild-size", Kind.INTEGER, 2, 100, 50),
            new Rule("core.community.maximum-mailbox-size", Kind.INTEGER, 1, 100, 50),
            new Rule("core.community.teleport-requests.enabled", Kind.BOOLEAN, 0, 1, false),
            new Rule("core.community.reports.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.community.moderation.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.properties.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.properties.maximum-claims-per-player", Kind.INTEGER, 1, 10, 1),
            new Rule("core.modules.items.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.modules.audit.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.modules.economy.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.modules.admin.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.modules.sleeves.enabled", Kind.BOOLEAN, 0, 1, false),
            new Rule("core.modules.trade.enabled", Kind.BOOLEAN, 0, 1, false),
            new Rule("core.trade.escrow-verified", Kind.BOOLEAN, 0, 1, false),
            new Rule("core.modules.marketplace.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.marketplace.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.marketplace.maximum-listings-per-player", Kind.INTEGER, 1, 50, 10),
            new Rule("core.marketplace.offer-expiry-minutes", Kind.LONG, 5, 1_440, 120L),
            new Rule("core.marketplace.fee-percent", Kind.DECIMAL, 0, 0.20, 0.05D),
            new Rule("core.economy.monitor.large-transaction-threshold", Kind.DECIMAL, 0.01, 1_000_000_000_000.0, 10_000.0D),
            new Rule("core.economy.monitor.rapid-transaction-limit", Kind.INTEGER, 2, 1_000, 8),
            new Rule("core.economy.monitor.window-seconds", Kind.LONG, 1, 86_400, 60L),
            new Rule("core.modules.abilities.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.modules.movement-abilities.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.modules.aerial-traversal.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.modules.mob-profiles.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.modules.mob-behaviours.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.modules.combat.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.modules.content.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.modules.platform.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.modules.ui.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.modules.hud.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.modules.shop.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.modules.skills.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.modules.professions.enabled", Kind.BOOLEAN, 0, 1, true),
            // Read on every hostile player-vs-player hit; no service snapshot or task restart is required.
            new Rule("core.community.diplomacy.war-damage-multiplier", Kind.DECIMAL, 1.0, 2.0, 1.10D, ReloadPolicy.LIVE),
            new Rule("core.combat.tag-duration-ms", Kind.LONG, 1_000, 600_000, 15_000L),
            new Rule("core.combat.allow-plugin-teleports-while-tagged", Kind.BOOLEAN, 0, 1, false),
            new Rule("core.combat.safe-zones.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.combat.safe-zones.notify", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.combat.boss-phases.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.combat.elemental-affinities.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.mobs.ranks.boss", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.mobs.ranks.chances.boss", Kind.DECIMAL, 0, 10, 0.25D),
            new Rule("core.combat.elemental-multipliers.fire", Kind.DECIMAL, 0, 5, 1.0D),
            new Rule("core.combat.elemental-multipliers.ice", Kind.DECIMAL, 0, 5, 1.0D),
            new Rule("core.combat.elemental-multipliers.lightning", Kind.DECIMAL, 0, 5, 1.0D),
            new Rule("core.combat.elemental-multipliers.poison", Kind.DECIMAL, 0, 5, 1.0D),
            new Rule("core.combat.elemental-multipliers.wither", Kind.DECIMAL, 0, 5, 1.0D),
            new Rule("core.combat.elemental-multipliers.water", Kind.DECIMAL, 0, 5, 1.0D),
            new Rule("core.combat.elemental-multipliers.arcane", Kind.DECIMAL, 0, 5, 1.0D),
            new Rule("core.combat.elemental-multipliers.physical", Kind.DECIMAL, 0, 5, 1.0D),
            new Rule("core.gathering.require-sneak", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.gathering.maximum-chain-blocks", Kind.INTEGER, 1, 16, 8),
            new Rule("core.gathering.maximum-radius", Kind.INTEGER, 1, 6, 4),
            new Rule("core.gathering.safe-vein-mining.enabled", Kind.BOOLEAN, 0, 1, false),
            new Rule("core.gathering.tree-felling.enabled", Kind.BOOLEAN, 0, 1, false),
            new Rule("core.equipment.armor-set-bonuses.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.equipment.armor-set-bonuses.full-set-damage-reduction", Kind.DECIMAL, 0, 0.25, 0.02D),
            new Rule("core.professions.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.professions.base-xp-per-level", Kind.LONG, 1, 1_000_000_000L, 100L),
            new Rule("core.professions.increment-per-level", Kind.LONG, 0, 1_000_000_000L, 50L),
            new Rule("core.professions.maximum-level", Kind.INTEGER, 1, 1000, 100),
            new Rule("core.professions.action-cooldown-ms", Kind.LONG, 250, 60_000, 2_000L),
            new Rule("core.professions.exploration-cooldown-ms", Kind.LONG, 30_000, 3_600_000, 300_000L),
            new Rule("core.shop.catalogue.auto-categorize-misc", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.professions.require-active-job", Kind.BOOLEAN, 0, 1, false),
            new Rule("core.professions.money-cooldowns-ms.blacksmith", Kind.LONG, 250, 3600000, 2000L),
            new Rule("core.professions.money-cooldowns-ms.engineer", Kind.LONG, 250, 3600000, 2000L),
            new Rule("core.professions.money-cooldowns-ms.chef", Kind.LONG, 250, 3600000, 2000L),
            new Rule("core.professions.money-cooldowns-ms.alchemist", Kind.LONG, 250, 3600000, 3000L),
            new Rule("core.professions.money-cooldowns-ms.hunter", Kind.LONG, 250, 3600000, 3000L),
            new Rule("core.professions.money-cooldowns-ms.farmer", Kind.LONG, 250, 3600000, 2000L),
            new Rule("core.professions.money-cooldowns-ms.miner", Kind.LONG, 250, 3600000, 2000L),
            new Rule("core.professions.money-cooldowns-ms.fisher", Kind.LONG, 250, 3600000, 3000L),
            new Rule("core.professions.money-cooldowns-ms.explorer", Kind.LONG, 250, 3600000, 300000L),
            new Rule("core.professions.money-cooldowns-ms.forager", Kind.LONG, 250, 3600000, 2000L),
            new Rule("core.professions.money-cooldowns-ms.enchanting", Kind.LONG, 250, 3600000, 5000L),
            new Rule("core.professions.money-cooldowns-ms.merchant", Kind.LONG, 250, 3600000, 30000L),
            new Rule("core.professions.money-payouts.blacksmith", Kind.DECIMAL, 0, 1000, 2.00D),
            new Rule("core.professions.money-payouts.engineer", Kind.DECIMAL, 0, 1000, 1.75D),
            new Rule("core.professions.money-payouts.chef", Kind.DECIMAL, 0, 1000, 1.00D),
            new Rule("core.professions.money-payouts.alchemist", Kind.DECIMAL, 0, 1000, 2.00D),
            new Rule("core.professions.money-payouts.hunter", Kind.DECIMAL, 0, 1000, 2.50D),
            new Rule("core.professions.money-payouts.farmer", Kind.DECIMAL, 0, 1000, 0.75D),
            new Rule("core.professions.money-payouts.miner", Kind.DECIMAL, 0, 1000, 1.25D),
            new Rule("core.professions.money-payouts.fisher", Kind.DECIMAL, 0, 1000, 1.50D),
            new Rule("core.professions.money-payouts.explorer", Kind.DECIMAL, 0, 1000, 0.75D),
            new Rule("core.professions.money-payouts.forager", Kind.DECIMAL, 0, 1000, 0.50D),
            new Rule("core.professions.money-payouts.enchanting", Kind.DECIMAL, 0, 1000, 2.00D),
            new Rule("core.professions.money-payouts.merchant", Kind.DECIMAL, 0, 1000, 1.00D),
            new Rule("core.professions.money-daily-caps.blacksmith", Kind.DECIMAL, 0, 1000000, 150.00D),
            new Rule("core.professions.money-daily-caps.engineer", Kind.DECIMAL, 0, 1000000, 125.00D),
            new Rule("core.professions.money-daily-caps.chef", Kind.DECIMAL, 0, 1000000, 100.00D),
            new Rule("core.professions.money-daily-caps.alchemist", Kind.DECIMAL, 0, 1000000, 125.00D),
            new Rule("core.professions.money-daily-caps.hunter", Kind.DECIMAL, 0, 1000000, 175.00D),
            new Rule("core.professions.money-daily-caps.farmer", Kind.DECIMAL, 0, 1000000, 100.00D),
            new Rule("core.professions.money-daily-caps.miner", Kind.DECIMAL, 0, 1000000, 150.00D),
            new Rule("core.professions.money-daily-caps.fisher", Kind.DECIMAL, 0, 1000000, 125.00D),
            new Rule("core.professions.money-daily-caps.explorer", Kind.DECIMAL, 0, 1000000, 75.00D),
            new Rule("core.professions.money-daily-caps.forager", Kind.DECIMAL, 0, 1000000, 75.00D),
            new Rule("core.professions.money-daily-caps.enchanting", Kind.DECIMAL, 0, 1000000, 125.00D),
            new Rule("core.professions.money-daily-caps.merchant", Kind.DECIMAL, 0, 1000000, 100.00D),
            new Rule("core.modules.placeholders.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.modules.progression-gameplay.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.modules.survival.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.survival.medical-recipes.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.survival.features.thirst", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.survival.features.stamina", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.survival.features.temperature", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.survival.features.injuries", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.survival.features.food-illness", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.survival.features.world-events", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.survival.event-director.enabled", Kind.BOOLEAN, 0, 1, false),
            new Rule("core.survival.event-director.max-scheduled-events", Kind.INTEGER, 1, 32, 32),
            new Rule("core.survival.event-director.maximum-region-blocks", Kind.INTEGER, 1, 65536, 65536),
            new Rule("core.survival.event-director.action-cooldown-ms", Kind.LONG, 250, 60000, 2000L),
            new Rule("core.survival.event-director.minimum-reward-contribution", Kind.DECIMAL, 0, 10000, 10.0D),
            new Rule("core.survival.event-director.reward-xp", Kind.LONG, 0, 10000, 50L),
            new Rule("core.survival.event-types.zombie-horde", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.survival.event-types.supply-drop", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.survival.event-types.blizzard", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.survival.event-types.heatwave", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.survival.event-types.toxic-fog", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.survival.event-types.drought", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.survival.event-types.flood", Kind.BOOLEAN, 0, 1, false),
            new Rule("core.survival.event-types.meteor-shower", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.survival.tick-seconds", Kind.LONG, 5, 300, 10L),
            new Rule("core.survival.thirst.drain-per-minute", Kind.DECIMAL, 0, 100, 0.8D),
            new Rule("core.survival.thirst.sprint-multiplier", Kind.DECIMAL, 0, 10, 1.8D),
            new Rule("core.survival.thirst.heat-multiplier", Kind.DECIMAL, 0, 10, 1.5D),
            new Rule("core.survival.thirst.dehydration-damage", Kind.DECIMAL, 0, 20, 1.0D),
            new Rule("core.survival.thirst.water-bottle-hydration", Kind.DECIMAL, 0, 100, 30.0D),
            new Rule("core.survival.stamina.sprint-drain-per-second", Kind.DECIMAL, 0, 100, 1.0D),
            new Rule("core.survival.stamina.jump-cost", Kind.DECIMAL, 0, 100, 3.0D),
            new Rule("core.survival.stamina.jump-cooldown-ms", Kind.LONG, 150, 60_000, 450L),
            new Rule("core.survival.stamina.swing-cost", Kind.DECIMAL, 0, 100, 1.5D),
            new Rule("core.survival.stamina.swing-cooldown-ms", Kind.LONG, 150, 60_000, 400L),
            new Rule("core.survival.stamina.recovery-per-second", Kind.DECIMAL, 0, 100, 2.0D),
            new Rule("core.survival.temperature.hypothermia-threshold", Kind.DECIMAL, 20, 40, 35.0D),
            new Rule("core.survival.temperature.heatstroke-threshold", Kind.DECIMAL, 35, 50, 39.0D),
            new Rule("core.survival.temperature.hot-target", Kind.DECIMAL, 35, 50, 39.0D),
            new Rule("core.survival.temperature.cold-target", Kind.DECIMAL, 20, 40, 34.0D),
            new Rule("core.survival.temperature.normal-target", Kind.DECIMAL, 30, 42, 37.0D),
            new Rule("core.survival.temperature.change-per-minute", Kind.DECIMAL, 0, 5, 0.25D),
            new Rule("core.survival.temperature.leather-cold-protection-per-piece", Kind.DECIMAL, 0, 0.25D, 0.15D),
            new Rule("core.survival.temperature.leather-heat-protection-per-piece", Kind.DECIMAL, 0, 0.25D, 0.05D),
            new Rule("core.survival.temperature.metal-heat-protection-per-piece", Kind.DECIMAL, 0, 0.25D, 0.10D),
            new Rule("core.survival.temperature.netherite-heat-protection-per-piece", Kind.DECIMAL, 0, 0.25D, 0.18D),
            new Rule("core.survival.recovery.food-poisoning-per-minute", Kind.DECIMAL, 0, 100, 0.1D),
            new Rule("core.survival.recovery.sprain-per-minute", Kind.DECIMAL, 0, 100, 0.05D),
            new Rule("core.survival.recovery.fracture-per-minute", Kind.DECIMAL, 0, 100, 0.002D),
            new Rule("core.survival.recovery.broken-arm-per-minute", Kind.DECIMAL, 0, 100, 0.002D),
            new Rule("core.survival.recovery.concussion-per-minute", Kind.DECIMAL, 0, 100, 0.03D),
            new Rule("core.survival.injuries.bleeding-threshold", Kind.DECIMAL, 0, 100, 7.0D),
            new Rule("core.survival.injuries.bleeding-chance", Kind.DECIMAL, 0, 1, 0.15D),
            new Rule("core.survival.injuries.bleeding-damage", Kind.DECIMAL, 0, 20, 1.0D),
            new Rule("core.survival.injuries.bleeding-damage-interval-seconds", Kind.LONG, 5, 600, 60L),
            new Rule("core.survival.injuries.fracture-fall-damage", Kind.DECIMAL, 0, 100, 12.0D),
            new Rule("core.survival.injuries.fracture-chance", Kind.DECIMAL, 0, 1, 0.25D),
            new Rule("core.survival.injuries.sprain-fall-damage", Kind.DECIMAL, 0, 100, 6.0D),
            new Rule("core.survival.injuries.sprain-chance", Kind.DECIMAL, 0, 1, 0.20D),
            new Rule("core.survival.injuries.arm-fracture-damage", Kind.DECIMAL, 0, 100, 9.0D),
            new Rule("core.survival.injuries.arm-fracture-chance", Kind.DECIMAL, 0, 1, 0.08D),
            new Rule("core.survival.injuries.concussion-damage", Kind.DECIMAL, 0, 100, 14.0D),
            new Rule("core.survival.injuries.concussion-chance", Kind.DECIMAL, 0, 1, 0.08D),
            new Rule("core.survival.injuries.infection-chance-on-wound", Kind.DECIMAL, 0, 1, 0.02D),
            new Rule("core.survival.injuries.infection-damage-per-stage", Kind.DECIMAL, 0, 20, 0.5D),
            new Rule("core.survival.injuries.infection-stage-minutes", Kind.DECIMAL, 1, 1_440, 15.0D),
            new Rule("core.survival.events.blood-moon-enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.survival.events.acid-rain-enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.survival.events.acid-rain-chance-per-check", Kind.DECIMAL, 0, 1, 0.02D),
            new Rule("core.survival.events.acid-rain-damage", Kind.DECIMAL, 0, 20, 1.0D),
            new Rule("core.survival.events.acid-rain-leather-protection-per-piece", Kind.DECIMAL, 0, 0.25D, 0.15D),
            new Rule("core.survival.events.acid-rain-damage-interval-seconds", Kind.LONG, 1, 600, 10L),
            new Rule("core.survival.events.acid-rain-duration-minutes", Kind.LONG, 1, 1_440, 3L),
            new Rule("core.survival.events.blood-moon-chance-per-check", Kind.DECIMAL, 0, 1, 0.002D),
            new Rule("core.survival.events.blood-moon-duration-minutes", Kind.LONG, 1, 1_440, 5L),
            new Rule("core.modules.forge.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.hud.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.hud.sidebar.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.hud.sidebar.rotate-seconds", Kind.INTEGER, 5, 300, 10),
            new Rule("core.hud.nameplates.players", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.hud.nameplates.mobs", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.movement.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.movement.freerunning.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.movement.freerunning.double-jump", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.movement.freerunning.air-dash", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.movement.freerunning.combat-roll", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.flight.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.flight.elytra.enhanced-control", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.flight.elytra.stamina-cost", Kind.DECIMAL, 0, 100, 2.0D),
            new Rule("core.flight.elytra.stamina-interval-ms", Kind.LONG, 0, 600_000, 1_000L),
            new Rule("core.movement.costs.slide", Kind.DECIMAL, 0, 10_000, 6.0D),
            new Rule("core.movement.costs.wall-jump", Kind.DECIMAL, 0, 10_000, 10.0D),
            new Rule("core.movement.cooldowns.slide-ms", Kind.LONG, 0, 600_000, 1_600L),
            new Rule("core.movement.cooldowns.wall-jump-ms", Kind.LONG, 0, 600_000, 1_600L),
            new Rule("core.movement.wall-jump.horizontal-force", Kind.DECIMAL, 0, 5, 0.72D),
            new Rule("core.movement.wall-jump.vertical-force", Kind.DECIMAL, 0, 5, 0.62D),
            new Rule("core.movement.wall-run.speed", Kind.DECIMAL, 0, 3, 0.42D),
            new Rule("core.movement.wall-run.stamina-cost", Kind.DECIMAL, 0, 1000, 1.5D),
            new Rule("core.movement.wall-run.stamina-interval-ms", Kind.LONG, 0, 600_000, 800L),
            new Rule("core.progression.rewards.mob-kill-xp", Kind.LONG, 0, 100_000, 5L),
            new Rule("core.progression.rewards.mob-kill-cooldown-seconds", Kind.LONG, 0, 86_400, 3L),
            new Rule("core.progression.rewards.movement-xp-per-milestone", Kind.LONG, 0, 100_000, 10L),
            new Rule("core.progression.rewards.movement-distance-per-milestone", Kind.DECIMAL, 1, 100_000, 250.0D),
            new Rule("core.skills.base-xp-per-level", Kind.LONG, 1, 1_000_000_000L, 50L),
            new Rule("core.skills.increment-per-level", Kind.LONG, 0, 1_000_000_000L, 25L),
            new Rule("core.skills.maximum-level", Kind.INTEGER, 1, 1_000_000, 10_000),
            new Rule("mechanics.ability-engine-movement.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("mechanics.double-jump.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("mechanics.air-dash.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("mechanics.floor-slide.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("mechanics.grapple.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("mechanics.combat-roll.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("mechanics.attack.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("mechanics.air-dash.downward-force", Kind.DECIMAL, -3, 3, -0.2D),
            new Rule("mechanics.floor-slide.multiplier", Kind.DECIMAL, 0.1, 5, 1.5D),
            new Rule("mechanics.grapple.multiplier", Kind.DECIMAL, 0.1, 5, 1.5D),
            new Rule("mechanics.attack.sword-multiplier", Kind.DECIMAL, 0.1, 10, 1.5D)
    );

    private ConfigSchema() { }

    /** Returns the immutable typed allowlist used by startup validation. */
    public static List<Definition> definitions() {
        return RULES.stream().map(rule -> new Definition(rule.path(), ValueType.valueOf(rule.kind().name()),
                rule.minimum(), rule.maximum(), rule.fallback(), rule.reloadPolicy())).toList();
    }

    /**
     * Unknown keys default to restart-required. A key may be marked live or
     * service-reloadable only after its owning service has a safe apply contract.
     */
    public static ReloadPolicy reloadPolicy(String path) {
        if (path == null || path.isBlank()) return ReloadPolicy.RESTART_REQUIRED;
        return RULES.stream().filter(rule -> rule.path().equals(path))
                .map(Rule::reloadPolicy).findFirst().orElse(ReloadPolicy.RESTART_REQUIRED);
    }

    public static List<ValidationIssue> validate(ConfigurationSection configuration) {
        Objects.requireNonNull(configuration, "configuration");
        List<ValidationIssue> issues = new ArrayList<>();
        for (Rule rule : RULES) {
            Object value = configuration.get(rule.path());
            if (value == null) {
                // Existing installations do not automatically merge newly added
                // config.yml keys, so apply the new profession economy defaults
                // in memory without requiring administrators to edit their files.
                if (rule.path().equals("core.professions.require-active-job")
                        || rule.path().startsWith("core.professions.money-")) {
                    configuration.set(rule.path(), rule.fallback());
                }
                continue;
            }
            if (valid(rule, value)) {
                // Older hand-edited YAML files sometimes quote numeric values.
                // Normalise those values in memory so Bukkit's typed getters read them.
                if (value instanceof String text && rule.kind() != Kind.BOOLEAN) {
                    BigDecimal parsed = new BigDecimal(text.trim());
                    Object normalized = switch (rule.kind()) {
                        case INTEGER -> parsed.intValueExact();
                        case LONG -> parsed.longValueExact();
                        case DECIMAL -> parsed.doubleValue();
                        case BOOLEAN -> throw new IllegalStateException("Unexpected boolean conversion.");
                    };
                    configuration.set(rule.path(), normalized);
                }
                continue;
            }
            configuration.set(rule.path(), rule.fallback());
            issues.add(new ValidationIssue(rule.path(), expected(rule), rule.fallback()));
        }
        return List.copyOf(issues);
    }

    private static boolean valid(Rule rule, Object value) {
        if (rule.kind() == Kind.BOOLEAN) return value instanceof Boolean;
        BigDecimal numeric;
        try {
            if (value instanceof BigDecimal decimal) numeric = decimal;
            else if (value instanceof Number number) numeric = BigDecimal.valueOf(number.doubleValue());
            else if (value instanceof String text) numeric = new BigDecimal(text.trim());
            else return false;
        } catch (NumberFormatException invalidNumber) {
            return false;
        }
        if (numeric.compareTo(BigDecimal.valueOf(rule.minimum())) < 0
                || numeric.compareTo(BigDecimal.valueOf(rule.maximum())) > 0) return false;
        if (rule.kind() == Kind.INTEGER || rule.kind() == Kind.LONG) {
            return numeric.stripTrailingZeros().scale() <= 0;
        }
        return true;
    }

    private static String expected(Rule rule) {
        return switch (rule.kind()) {
            case BOOLEAN -> "boolean";
            case INTEGER -> "whole number " + (long) rule.minimum() + "–" + (long) rule.maximum();
            case LONG -> "whole number " + (long) rule.minimum() + "–" + (long) rule.maximum();
            case DECIMAL -> "number " + rule.minimum() + "–" + rule.maximum();
        };
    }
}
