package com.platinum.core.module;

import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class FeatureRegistryTest {
    @Test void enablesFeatureWhenOwnerAndConfigurationAreEnabled() {
        FeatureRegistry registry = new FeatureRegistry();
        registry.registerAll("profiles", List.of(new FeatureRegistry.Definition(
                "profiles.journal", "core.profiles.journal.enabled", List.of(), true)));
        var result = registry.resolve(Map.of("profiles", ModuleState.ENABLED),
                Map.of("core.profiles.journal.enabled", true));
        assertEquals(FeatureRegistry.State.ENABLED, result.get("profiles.journal").state());
    }

    @Test void usesDeclaredDefaultWhenConfigurationValueIsAbsent() {
        FeatureRegistry registry = new FeatureRegistry();
        registry.registerAll("hud", List.of(new FeatureRegistry.Definition(
                "hud.native-xp", "core.hud.native-xp.enabled", List.of(), false)));
        var result = registry.resolve(Map.of("hud", ModuleState.ENABLED), Map.of());
        assertEquals(FeatureRegistry.State.DISABLED, result.get("hud.native-xp").state());
    }

    @Test void blocksFeatureWhenOwningModuleIsUnavailable() {
        FeatureRegistry registry = new FeatureRegistry();
        registry.registerAll("profiles", List.of(new FeatureRegistry.Definition(
                "profiles.journal", "core.profiles.journal.enabled", List.of(), true)));
        var result = registry.resolve(Map.of("profiles", ModuleState.DISABLED), Map.of());
        assertEquals(FeatureRegistry.State.BLOCKED, result.get("profiles.journal").state());
        assertTrue(result.get("profiles.journal").reason().contains("DISABLED"));
    }

    @Test void treatsIntentionallyDisabledOwningModuleAsDisabledNotBlocked() {
        FeatureRegistry registry = new FeatureRegistry();
        registry.registerAll("vehicles", List.of(new FeatureRegistry.Definition(
                "vehicles.garage", "core.vehicles.garage.enabled", List.of(), true)));
        var snapshot = registry.resolve(Map.of("vehicles", ModuleState.DISABLED), Map.of())
                .get("vehicles.garage");
        assertEquals(FeatureRegistry.State.DISABLED, snapshot.state());
        assertEquals("Owning module is disabled.", snapshot.reason());
    }

    @Test void permitsFeaturesOwnedByDegradedModules() {
        FeatureRegistry registry = new FeatureRegistry();
        registry.registerAll("hud", List.of(new FeatureRegistry.Definition(
                "hud.sidebar", "core.hud.sidebar.enabled", List.of(), true)));
        assertEquals(FeatureRegistry.State.ENABLED,
                registry.resolve(Map.of("hud", ModuleState.DEGRADED), Map.of())
                        .get("hud.sidebar").state());
    }

    @Test void permitsFeatureResolutionDuringOwningModuleStartup() {
        FeatureRegistry registry = new FeatureRegistry();
        registry.registerAll("profiles", List.of(new FeatureRegistry.Definition(
                "profiles.session", "core.profiles.session.enabled", List.of(), true)));
        assertEquals(FeatureRegistry.State.ENABLED,
                registry.resolve(Map.of("profiles", ModuleState.ENABLING), Map.of())
                        .get("profiles.session").state());
    }

    @Test void resolvesDependenciesRegardlessOfRegistrationOrder() {
        FeatureRegistry registry = new FeatureRegistry();
        registry.registerAll("hud", List.of(new FeatureRegistry.Definition(
                "hud.progress", "core.hud.progress.enabled", List.of("profiles.session"), true)));
        registry.registerAll("profiles", List.of(new FeatureRegistry.Definition(
                "profiles.session", "core.profiles.session.enabled", List.of(), true)));
        var result = registry.resolve(Map.of("hud", ModuleState.ENABLED, "profiles", ModuleState.ENABLED), Map.of());
        assertEquals(FeatureRegistry.State.ENABLED, result.get("hud.progress").state());
    }

    @Test void blocksDependentFeatureWhenDependencyIsDisabled() {
        FeatureRegistry registry = new FeatureRegistry();
        registry.registerAll("profiles", List.of(new FeatureRegistry.Definition(
                "profiles.session", "core.profiles.session.enabled", List.of(), false)));
        registry.registerAll("hud", List.of(new FeatureRegistry.Definition(
                "hud.progress", "core.hud.progress.enabled", List.of("profiles.session"), true)));
        var result = registry.resolve(Map.of("hud", ModuleState.ENABLED, "profiles", ModuleState.ENABLED), Map.of());
        assertEquals(FeatureRegistry.State.DISABLED, result.get("profiles.session").state());
        assertEquals(FeatureRegistry.State.BLOCKED, result.get("hud.progress").state());
    }

    @Test void blocksMissingDependenciesAndDependencyCycles() {
        FeatureRegistry missing = new FeatureRegistry();
        missing.registerAll("hud", List.of(new FeatureRegistry.Definition(
                "hud.progress", "core.hud.progress.enabled", List.of("profiles.session"), true)));
        assertEquals(FeatureRegistry.State.BLOCKED,
                missing.resolve(Map.of("hud", ModuleState.ENABLED), Map.of()).get("hud.progress").state());

        FeatureRegistry cycle = new FeatureRegistry();
        cycle.registerAll("hud", List.of(new FeatureRegistry.Definition(
                "hud.progress", "core.hud.progress.enabled", List.of("profiles.session"), true)));
        cycle.registerAll("profiles", List.of(new FeatureRegistry.Definition(
                "profiles.session", "core.profiles.session.enabled", List.of("hud.progress"), true)));
        var result = cycle.resolve(Map.of("hud", ModuleState.ENABLED, "profiles", ModuleState.ENABLED), Map.of());
        assertEquals(FeatureRegistry.State.BLOCKED, result.get("hud.progress").state());
        assertEquals(FeatureRegistry.State.BLOCKED, result.get("profiles.session").state());
    }

    @Test void gameplayModulesDeclareStableFeatureIdsWithParentDependencyGates() {
        FeatureRegistry registry = new FeatureRegistry();
        registry.registerAll("population", new com.platinum.core.population.PopulationModule().features());
        registry.registerAll("adventure", new com.platinum.core.adventure.AdventureModule().features());
        registry.registerAll("vehicles", new com.platinum.core.vehicle.VehicleModule().features());

        var states = Map.of(
                "population", ModuleState.ENABLED,
                "adventure", ModuleState.ENABLED,
                "vehicles", ModuleState.ENABLED);
        var snapshot = registry.resolve(states, Map.ofEntries(
                Map.entry("core.population.enabled", false),
                Map.entry("core.population.features.spawning", true),
                Map.entry("core.adventure.enabled", true),
                Map.entry("core.adventure.pets.enabled", true),
                Map.entry("core.adventure.pets.marketplace.enabled", false),
                Map.entry("core.vehicles.enabled", true),
                Map.entry("core.vehicles.garage.enabled", true),
                Map.entry("core.vehicles.racing.enabled", false)));

        assertEquals(FeatureRegistry.State.BLOCKED, snapshot.get("population.spawning").state());
        assertEquals(FeatureRegistry.State.ENABLED, snapshot.get("adventure.pets").state());
        assertEquals(FeatureRegistry.State.DISABLED, snapshot.get("adventure.pets.marketplace").state());
        assertEquals(FeatureRegistry.State.ENABLED, snapshot.get("vehicles.garage").state());
        assertEquals(FeatureRegistry.State.DISABLED, snapshot.get("vehicles.racing").state());
    }

    @Test void optionalShopEquipmentAndSurvivalFeaturesUseIndependentConfigurationGates() {
        FeatureRegistry registry = new FeatureRegistry();
        registry.registerAll("shop", new com.platinum.core.shop.ShopModule().features());
        registry.registerAll("equipment-mastery", new com.platinum.core.item.EquipmentMasteryModule().features());
        registry.registerAll("survival", new com.platinum.core.survival.SurvivalModule(
                new com.platinum.core.profile.PlayerProfileModule(),
                new com.platinum.core.item.ItemModule()).features());

        var states = Map.of(
                "shop", ModuleState.ENABLED,
                "equipment-mastery", ModuleState.ENABLED,
                "survival", ModuleState.ENABLED);
        var snapshot = registry.resolve(states, Map.of(
                "core.shop.spawners.enabled", false,
                "core.shop.auto-sell-chest.enabled", true,
                "core.equipment.mastery.enabled", false,
                "core.survival.features.thirst", true,
                "core.survival.features.injuries", false,
                "core.survival.medical-recipes.enabled", true,
                "core.survival.event-director.enabled", true,
                "core.survival.features.world-events", false));

        assertEquals(FeatureRegistry.State.DISABLED, snapshot.get("shop.spawners").state());
        assertEquals(FeatureRegistry.State.ENABLED, snapshot.get("shop.auto-sell-chest").state());
        assertEquals(FeatureRegistry.State.DISABLED, snapshot.get("equipment.mastery").state());
        assertEquals(FeatureRegistry.State.ENABLED, snapshot.get("survival.thirst").state());
        assertEquals(FeatureRegistry.State.DISABLED, snapshot.get("survival.injuries").state());
        assertEquals(FeatureRegistry.State.BLOCKED, snapshot.get("survival.medical-recipes").state());
        assertEquals(FeatureRegistry.State.BLOCKED, snapshot.get("survival.event-director").state());
    }

    @Test void combatCommunityAndForgeActionsExposeIndependentFeatureReadiness() {
        FeatureRegistry registry = new FeatureRegistry();
        registry.registerAll("combat", new com.platinum.core.combat.CombatModule().features());
        registry.registerAll("community", new com.platinum.core.community.CommunityModule().features());
        registry.registerAll("forge", new com.platinum.core.forge.ForgeModule().features());

        var states = Map.of(
                "combat", ModuleState.ENABLED,
                "community", ModuleState.ENABLED,
                "forge", ModuleState.ENABLED);
        var snapshot = registry.resolve(states, Map.ofEntries(
                Map.entry("core.combat.safe-zones.enabled", false),
                Map.entry("core.combat.boss-phases.enabled", true),
                Map.entry("core.combat.elemental-affinities.enabled", false),
                Map.entry("core.community.enabled", true),
                Map.entry("core.community.reports.enabled", false),
                Map.entry("core.community.moderation.enabled", true),
                Map.entry("core.community.teleport-requests.enabled", true),
                Map.entry("core.forge.enabled", true),
                Map.entry("core.forge.upgrades.platinum_sword_temper.enabled", true),
                Map.entry("core.forge.upgrades.leather_survival_treatment.enabled", false),
                Map.entry("core.forge.upgrades.wooden_pickaxe_reinforcement.enabled", true)));

        assertEquals(FeatureRegistry.State.DISABLED, snapshot.get("combat.safe-zones").state());
        assertEquals(FeatureRegistry.State.ENABLED, snapshot.get("combat.boss-phases").state());
        assertEquals(FeatureRegistry.State.DISABLED, snapshot.get("combat.elemental-affinities").state());
        assertEquals(FeatureRegistry.State.DISABLED, snapshot.get("community.reports").state());
        assertEquals(FeatureRegistry.State.ENABLED, snapshot.get("community.moderation").state());
        assertEquals(FeatureRegistry.State.ENABLED, snapshot.get("forge.upgrade.platinum-sword-temper").state());
        assertEquals(FeatureRegistry.State.DISABLED,
                snapshot.get("forge.upgrade.leather-survival-treatment").state());
    }

    @Test void serverWorldAndEconomyDomainsExposeTheirMasterFeatureGates() {
        FeatureRegistry registry = new FeatureRegistry();
        registry.registerAll("properties", new com.platinum.core.property.PropertyModule().features());
        registry.registerAll("quests", new com.platinum.core.quest.QuestModule().features());
        registry.registerAll("marketplace", new com.platinum.core.marketplace.MarketplaceModule().features());
        registry.registerAll("spawn-village", new com.platinum.core.spawn.SpawnVillageModule().features());
        registry.registerAll("professions", new com.platinum.core.profession.ProfessionModule(
                null, null, null).features());

        var states = Map.of(
                "properties", ModuleState.ENABLED,
                "quests", ModuleState.ENABLED,
                "marketplace", ModuleState.ENABLED,
                "spawn-village", ModuleState.ENABLED,
                "professions", ModuleState.ENABLED);
        var snapshot = registry.resolve(states, Map.of(
                "core.properties.enabled", false,
                "core.quests.enabled", true,
                "core.dungeons.enabled", true,
                "core.dungeons.arena.enabled", false,
                "core.marketplace.enabled", false,
                "core.spawn-village.enabled", true,
                "core.professions.enabled", true,
                "core.gathering.safe-vein-mining.enabled", true,
                "core.gathering.tree-felling.enabled", false));

        assertEquals(FeatureRegistry.State.DISABLED, snapshot.get("properties.core").state());
        assertEquals(FeatureRegistry.State.ENABLED, snapshot.get("quests.core").state());
        assertEquals(FeatureRegistry.State.ENABLED, snapshot.get("dungeons.core").state());
        assertEquals(FeatureRegistry.State.DISABLED, snapshot.get("dungeons.arena").state());
        assertEquals(FeatureRegistry.State.DISABLED, snapshot.get("marketplace.core").state());
        assertEquals(FeatureRegistry.State.ENABLED, snapshot.get("spawn-village.core").state());
        assertEquals(FeatureRegistry.State.ENABLED, snapshot.get("professions.core").state());
        assertEquals(FeatureRegistry.State.ENABLED, snapshot.get("gathering.safe-vein-mining").state());
        assertEquals(FeatureRegistry.State.DISABLED, snapshot.get("gathering.tree-felling").state());
    }

    @Test void movementFlightAndMobFeaturesResolveParentAndIndependentChildGates() {
        FeatureRegistry registry = new FeatureRegistry();
        registry.registerAll("movement-abilities", new com.platinum.core.ability.MovementAbilityModule().features());
        registry.registerAll("aerial-traversal", new com.platinum.core.ability.AerialTraversalModule().features());
        registry.registerAll("mob-profiles", new com.platinum.core.mob.MobProfileModule().features());
        registry.registerAll("mob-behaviours", new com.platinum.core.mob.MobBehaviourModule().features());

        var states = Map.of(
                "movement-abilities", ModuleState.ENABLED,
                "aerial-traversal", ModuleState.ENABLED,
                "mob-profiles", ModuleState.ENABLED,
                "mob-behaviours", ModuleState.ENABLED);
        var snapshot = registry.resolve(states, Map.of(
                "core.movement.enabled", true,
                "core.movement.freerunning.enabled", true,
                "core.movement.freerunning.double-jump", true,
                "core.movement.freerunning.air-dash", false,
                "core.flight.enabled", true,
                "core.flight.elytra.enhanced-control", true,
                "core.mobs.enabled", true,
                "core.mobs.rank-scaling.enabled", false,
                "core.mobs.movement.enabled", true,
                "core.mobs.movement.ground-hunter", true));

        assertEquals(FeatureRegistry.State.ENABLED, snapshot.get("movement.double-jump").state());
        assertEquals(FeatureRegistry.State.DISABLED, snapshot.get("movement.air-dash").state());
        assertEquals(FeatureRegistry.State.ENABLED, snapshot.get("flight.elytra-enhanced-control").state());
        assertEquals(FeatureRegistry.State.DISABLED, snapshot.get("mobs.rank-scaling").state());
        assertEquals(FeatureRegistry.State.ENABLED, snapshot.get("mobs.movement.ground-hunter").state());
        assertEquals(FeatureRegistry.State.DISABLED, snapshot.get("mobs.movement.aerial-hunter").state());
    }

    @Test void equipmentBonusesAndTradeEscrowRemainSeparatelyOptIn() {
        FeatureRegistry registry = new FeatureRegistry();
        registry.registerAll("equipment-mastery", new com.platinum.core.item.EquipmentMasteryModule().features());
        registry.registerAll("trade", new com.platinum.core.trade.TradeModule().features());
        var snapshot = registry.resolve(Map.of(
                "equipment-mastery", ModuleState.ENABLED,
                "trade", ModuleState.ENABLED), Map.of(
                "core.equipment.mastery.enabled", true,
                "core.equipment.armor-set-bonuses.enabled", false,
                "core.trade.escrow-verified", false));

        assertEquals(FeatureRegistry.State.ENABLED, snapshot.get("equipment.mastery").state());
        assertEquals(FeatureRegistry.State.DISABLED, snapshot.get("equipment.armor-set-bonuses").state());
        assertEquals(FeatureRegistry.State.DISABLED, snapshot.get("trade.escrow").state());
    }

    @Test void allCurrentFeatureOwnersRegisterWithoutDuplicateStableIds() {
        FeatureRegistry registry = new FeatureRegistry();
        registry.registerAll("hud", new com.platinum.core.ui.HudModule().features());
        registry.registerAll("explorer", new com.platinum.core.explorer.ExplorerModule().features());
        registry.registerAll("population", new com.platinum.core.population.PopulationModule().features());
        registry.registerAll("adventure", new com.platinum.core.adventure.AdventureModule().features());
        registry.registerAll("vehicles", new com.platinum.core.vehicle.VehicleModule().features());
        registry.registerAll("shop", new com.platinum.core.shop.ShopModule().features());
        registry.registerAll("equipment-mastery", new com.platinum.core.item.EquipmentMasteryModule().features());
        registry.registerAll("survival", new com.platinum.core.survival.SurvivalModule(
                new com.platinum.core.profile.PlayerProfileModule(),
                new com.platinum.core.item.ItemModule()).features());
        registry.registerAll("community", new com.platinum.core.community.CommunityModule().features());
        registry.registerAll("combat", new com.platinum.core.combat.CombatModule().features());
        registry.registerAll("forge", new com.platinum.core.forge.ForgeModule().features());
        registry.registerAll("properties", new com.platinum.core.property.PropertyModule().features());
        registry.registerAll("quests", new com.platinum.core.quest.QuestModule().features());
        registry.registerAll("marketplace", new com.platinum.core.marketplace.MarketplaceModule().features());
        registry.registerAll("spawn-village", new com.platinum.core.spawn.SpawnVillageModule().features());
        registry.registerAll("professions", new com.platinum.core.profession.ProfessionModule(
                null, null, null).features());
        registry.registerAll("movement-abilities", new com.platinum.core.ability.MovementAbilityModule().features());
        registry.registerAll("aerial-traversal", new com.platinum.core.ability.AerialTraversalModule().features());
        registry.registerAll("mob-profiles", new com.platinum.core.mob.MobProfileModule().features());
        registry.registerAll("mob-behaviours", new com.platinum.core.mob.MobBehaviourModule().features());
        registry.registerAll("trade", new com.platinum.core.trade.TradeModule().features());

        assertEquals(90, registry.definitions().size());
        assertThrows(UnsupportedOperationException.class, () -> registry.definitions().clear());
    }

    @Test void rejectsInvalidAndDuplicateDefinitionsWithoutPartialRegistration() {
        FeatureRegistry registry = new FeatureRegistry();
        assertThrows(IllegalArgumentException.class, () -> registry.registerAll("hud", List.of(
                new FeatureRegistry.Definition("hud.progress", "core.hud.progress.enabled", List.of(), true),
                new FeatureRegistry.Definition("hud.progress", "core.hud.other.enabled", List.of(), true))));
        assertTrue(registry.definitions().isEmpty());
        assertThrows(IllegalArgumentException.class, () -> new FeatureRegistry.Definition(
                "../bad", "core.hud.bad.enabled", List.of(), true));
        assertThrows(IllegalArgumentException.class, () -> new FeatureRegistry.Definition(
                "hud.bad", "core..hud.enabled", List.of(), true));
    }

    @Test void snapshotsAreImmutableAndResolveAgainAfterConfigurationChanges() {
        FeatureRegistry registry = new FeatureRegistry();
        registry.registerAll("hud", List.of(new FeatureRegistry.Definition(
                "hud.progress", "core.hud.progress.enabled", List.of(), true)));
        var enabled = registry.resolve(Map.of("hud", ModuleState.ENABLED), Map.of());
        assertThrows(UnsupportedOperationException.class, enabled::clear);
        var disabled = registry.resolve(Map.of("hud", ModuleState.ENABLED),
                Map.of("core.hud.progress.enabled", false));
        assertEquals(FeatureRegistry.State.ENABLED, enabled.get("hud.progress").state());
        assertEquals(FeatureRegistry.State.DISABLED, disabled.get("hud.progress").state());
    }
}
