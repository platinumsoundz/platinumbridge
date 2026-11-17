package com.platinum.core.setup;

import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Read-only catalogue of server archetype recommendations.
 *
 * Recommendations are descriptive only. This class has no Bukkit,
 * configuration writer, module toggle or apply dependency.
 */
public final class ServerPresetCatalog {
    private static final Pattern MODULE_ID = Pattern.compile("[a-z0-9][a-z0-9._-]*");
    private static final List<String> UNIVERSAL_SAFE_DEFAULTS = List.of(
            "No module is disabled by a preset preview.",
            "No configuration value is saved or applied.",
            "Existing world-profile assignments and fallback are retained.",
            "No feature provider is inferred from installed plugins.",
            "Trade, vehicles and the held Sleeves prototype receive no automatic enablement.",
            "No player, economy, world or item data is migrated."
    );

    public record Definition(
            ServerSetupProfile profile,
            String summary,
            List<String> recommendedModules,
            List<String> featureNotes,
            List<String> worldOwnershipAssumptions,
            List<String> menuEffects,
            List<String> unsupportedCapabilities,
            List<String> safeDefaults) {
        public Definition {
            profile = Objects.requireNonNull(profile, "profile");
            summary = requireText(summary, "summary");
            recommendedModules = normaliseModules(recommendedModules);
            featureNotes = copyText(featureNotes, "featureNotes");
            worldOwnershipAssumptions = copyText(worldOwnershipAssumptions, "worldOwnershipAssumptions");
            menuEffects = copyText(menuEffects, "menuEffects");
            unsupportedCapabilities = copyText(unsupportedCapabilities, "unsupportedCapabilities");
            safeDefaults = copyText(safeDefaults, "safeDefaults");
        }

        public boolean isPreviewOnly() {
            return true;
        }
    }

    private static final Map<ServerSetupProfile, Definition> DEFINITIONS = createDefinitions();

    private ServerPresetCatalog() {
    }

    public static Definition forProfile(ServerSetupProfile profile) {
        return DEFINITIONS.get(Objects.requireNonNull(profile, "profile"));
    }

    public static Map<ServerSetupProfile, Definition> all() {
        return DEFINITIONS;
    }

    private static Map<ServerSetupProfile, Definition> createDefinitions() {
        Map<ServerSetupProfile, Definition> values = new EnumMap<>(ServerSetupProfile.class);
        List<String> ownership = List.of(
                "Keep all existing world-profile assignments and the configured fallback unchanged.",
                "Do not assign LEGACY, PLATINUM or EXTERNAL feature ownership automatically.",
                "World creation, deletion, reset and transfer are outside this read-only preset."
        );

        add(values, ServerSetupProfile.SURVIVAL,
                "A general survival/SMP foundation using existing survival, economy, community and exploration services.",
                List.of("profiles", "abilities", "combat", "items", "platform", "ui", "mob-profiles",
                        "mob-behaviours", "audit", "economy", "shop", "skills", "professions", "hud", "admin",
                        "placeholders", "survival", "movement-abilities", "aerial-traversal", "spawn-village",
                        "community", "properties", "quests", "adventure", "population", "explorer"),
                List.of("No additional per-feature overrides; preserve current survival, HUD and Atlas feature states."),
                ownership,
                List.of("Survival", "Combat", "Movement", "Spawn Village", "Atlas", "Community"),
                List.of("Full seasonal ecology and weather simulation.", "Complete sleep and fatigue lifecycle.",
                        "A full vanilla-like world reset/season rotation service."),
                List.of("Preserve existing survival settings and world rules.", "Keep current death and respawn policy; do not infer Hardcore rules."));

        add(values, ServerSetupProfile.RPG,
                "An RPG-oriented foundation using existing progression, character-build, profession, combat and quest services.",
                List.of("profiles", "abilities", "combat", "content", "items", "equipment-mastery", "platform", "ui",
                        "mob-profiles", "mob-behaviours", "audit", "economy", "shop", "skills", "character-build",
                        "professions", "hud", "admin", "placeholders", "progression-gameplay", "survival",
                        "movement-abilities", "aerial-traversal", "forge", "spawn-village", "community", "properties",
                        "quests", "adventure", "population", "explorer"),
                List.of("Keep registered skill, ability, quest and Atlas feature flags at their current values."),
                ownership,
                List.of("Character Build", "Skills", "Professions", "Equipment Mastery", "Forge", "Combat", "Quests", "Adventure"),
                List.of("Complete class-specialisation and magic systems.", "Full authored campaign editor and branching story engine.",
                        "Dedicated instanced dungeon/room lifecycle and matchmaking."),
                List.of("No automatic class or skill reset.", "No bulk reward/economy changes.", "Keep trade and vehicles at their current state."));

        add(values, ServerSetupProfile.TOWN_COMMUNITY,
                "A community and settlement-oriented foundation using claims, spawn village, NPC and marketplace services.",
                List.of("profiles", "content", "platform", "ui", "audit", "economy", "shop", "skills", "professions",
                        "hud", "admin", "placeholders", "spawn-village", "community", "properties", "quests",
                        "adventure", "population", "marketplace", "explorer"),
                List.of("Keep claim, resident, companion and community feature gates unchanged."),
                ownership,
                List.of("Community", "Property", "Furniture", "Spawn Village", "Marketplace", "Mail", "Adventure"),
                List.of("Complete town government/council and resident simulation.", "Rent, tax and town-maintenance automation.",
                        "Full settlement project and offline resident economy."),
                List.of("No claim transfer or trust changes.", "No rent/tax collection is proposed.", "Preserve all existing world ownership."));

        add(values, ServerSetupProfile.MINIGAMES,
                "A lightweight hub foundation for player profiles, UI, community and existing combat activities.",
                List.of("profiles", "abilities", "combat", "platform", "ui", "audit", "economy", "shop", "hud",
                        "community", "quests", "explorer"),
                List.of("No round-specific feature switches are registered by this preset."),
                ownership,
                List.of("Player/Profile", "Community", "Combat", "HUD", "Quests", "Atlas"),
                List.of("Matchmaking and queue orchestration.", "Round lifecycle, lobby/arena reset and spectator flow.",
                        "Isolated minigame reward and anti-abuse ledger."),
                List.of("No arena reset or world edit.", "No round start/stop automation.", "No reward table changes."));

        add(values, ServerSetupProfile.HARDCORE,
                "A survival/combat recommendation with explicit separation from unsupported permadeath behaviour.",
                List.of("profiles", "abilities", "combat", "items", "audit", "hud", "admin", "survival",
                        "movement-abilities", "aerial-traversal", "spawn-village", "quests", "population", "explorer"),
                List.of("No death, inventory-loss or ban policy is changed by this preset."),
                ownership,
                List.of("Survival", "Combat", "Movement", "Quests", "Spawn Village", "Atlas"),
                List.of("Permadeath, player wipe or death-ban enforcement.", "Hardcore world reset/seed rotation.",
                        "Hardcore-specific loot, difficulty and progression balancing."),
                List.of("Keep the current death/respawn and tombstone policy.", "Do not delete or reset player data.",
                        "No world reset or forced inventory loss."));

        add(values, ServerSetupProfile.PRISON,
                "A progression/economy recommendation using existing professions, shop, marketplace and property foundations.",
                List.of("profiles", "abilities", "combat", "items", "audit", "economy", "shop", "marketplace",
                        "skills", "professions", "progression-gameplay", "survival", "quests", "properties", "community", "hud"),
                List.of("No prison rank, prestige or mine-reset feature switches are proposed."),
                ownership,
                List.of("Professions", "Skills", "Shop", "Marketplace", "Property", "Quests", "Community"),
                List.of("Prison rank ladder and prestige.", "Cell ownership and cell upgrade lifecycle.",
                        "Mine generation, timed reset/refill and automated sell areas."),
                List.of("No mine regeneration or block replacement.", "No rank or currency reset.",
                        "No cell/claim creation or reassignment."));

        add(values, ServerSetupProfile.SKYBLOCK,
                "A sky-island gameplay recommendation using existing profile, economy, quest, property and population foundations.",
                List.of("profiles", "abilities", "combat", "items", "audit", "economy", "shop", "skills", "professions",
                        "progression-gameplay", "quests", "adventure", "population", "explorer", "community",
                        "properties", "spawn-village"),
                List.of("No island-specific feature gate or provider is enabled by this preview."),
                ownership,
                List.of("Adventure", "Companions", "Quests", "Property", "Spawn Village", "Atlas", "Community"),
                List.of("Island generation and void-safety lifecycle.", "Island ownership, co-op/visitor permissions and upgrades.",
                        "Island reset, schematic import/export and resource-island rotation."),
                List.of("No island generation or world edit.", "No island ownership assignment.",
                        "No void teleport or island reset is proposed."));

        add(values, ServerSetupProfile.CREATIVE,
                "A creative/content-oriented recommendation using existing content, UI, community and property foundations.",
                List.of("profiles", "content", "platform", "ui", "hud", "audit", "community", "properties",
                        "spawn-village", "explorer"),
                List.of("No creative plot or build-review feature switch is registered by this preset."),
                ownership,
                List.of("Content", "Community", "Property", "Spawn Village", "Atlas", "Player/Profile"),
                List.of("Creative plot/region editor and plot lifecycle.", "Build review, rollback and blueprint versioning.",
                        "Creative-world import/export and automated protection."),
                List.of("No gamemode change.", "No plot creation or ownership assignment.",
                        "No build permission or world protection changes."));

        add(values, ServerSetupProfile.CUSTOM,
                "A neutral starting point. Keep the current module, feature, world and provider configuration unchanged.",
                List.of(),
                List.of("No profile-specific feature changes are proposed."),
                ownership,
                List.of("Keep all current menu routes and feature visibility unchanged."),
                List.of("No capability is inferred; all feature work requires a separately defined proposal."),
                List.of("Preserve every current setting.", "No automatic enable/disable or data migration."));

        if (values.size() != ServerSetupProfile.values().length) {
            throw new IllegalStateException("Every server setup profile must have one preset definition.");
        }
        return Collections.unmodifiableMap(new LinkedHashMap<>(values));
    }

    private static void add(Map<ServerSetupProfile, Definition> target, ServerSetupProfile profile,
                            String summary, List<String> modules, List<String> featureNotes,
                            List<String> ownership, List<String> menuEffects,
                            List<String> unsupported, List<String> safeDefaults) {
        List<String> safe = new java.util.ArrayList<>(UNIVERSAL_SAFE_DEFAULTS);
        safe.addAll(safeDefaults);
        Definition definition = new Definition(profile, summary, modules, featureNotes,
                ownership, menuEffects, unsupported, safe);
        if (target.putIfAbsent(profile, definition) != null) {
            throw new IllegalStateException("Duplicate server preset definition: " + profile);
        }
    }

    private static List<String> normaliseModules(List<String> modules) {
        Objects.requireNonNull(modules, "recommendedModules");
        java.util.LinkedHashSet<String> result = new java.util.LinkedHashSet<>();
        for (String module : modules) {
            String id = Objects.requireNonNull(module, "module ID").trim().toLowerCase(Locale.ROOT);
            if (!MODULE_ID.matcher(id).matches()) {
                throw new IllegalArgumentException("Invalid recommended module ID: " + module);
            }
            if (!result.add(id)) throw new IllegalArgumentException("Duplicate recommended module ID: " + id);
        }
        return List.copyOf(result);
    }

    private static List<String> copyText(List<String> values, String name) {
        Objects.requireNonNull(values, name);
        java.util.ArrayList<String> result = new java.util.ArrayList<>();
        for (String value : values) result.add(requireText(value, name + " entry"));
        return List.copyOf(result);
    }

    private static String requireText(String value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isBlank()) throw new IllegalArgumentException(name + " must not be blank");
        return value.trim();
    }
}
