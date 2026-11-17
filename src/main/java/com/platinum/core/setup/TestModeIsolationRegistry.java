package com.platinum.core.setup;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Fail-closed evidence gate for the future isolated Test Mode.
 *
 * This registry does not switch modes, redirect stores, or make any existing
 * persistence path safe. A subsystem is eligible only after an explicit
 * isolation assessment, or when it is explicitly disabled in Test Mode.
 */
public final class TestModeIsolationRegistry {

    public enum Subsystem {
        PLAYER_PROFILES,
        PROGRESSION_AND_UNLOCKS,
        WALLETS_AND_CURRENCIES,
        ECONOMY_JOURNALS_AND_RECEIPTS,
        INVENTORY_AND_ITEM_OWNERSHIP,
        PLAYER_TRADES_AND_ESCROW,
        MARKETPLACE_AUCTIONS_AND_SHOPS,
        MAIL_AND_PARCELS,
        BUSINESSES_AND_STOCK,
        PROPERTY_CLAIMS_AND_RENT,
        WORLD_AND_SPAWN_STATE,
        REWARDS_AND_ACHIEVEMENTS,
        STATISTICS_AND_ANALYTICS,
        PERMISSIONS_AND_FEATURE_UNLOCKS,
        OWNER_TESTER_PROFILE_AND_BALANCE_MUTATIONS,
        COMPANION_ROSTERS_AND_PURCHASES,
        FORGE_TRANSACTIONS_AND_COMPENSATION,
        EXPLORATION_DISCOVERY_AND_WAYPOINTS,
        POPULATION_NPC_STATE_AND_INVENTORIES,
        WORLD_EVENTS_AND_EVENT_REWARDS,
        BOSS_STEWARDSHIP_AND_ENDGAME_STATE,
        AUDIT_AND_MODERATION_RECORDS,
        DEATH_RECOVERY_AND_TOMBSTONE_TRANSACTIONS,
        DUNGEON_INSTANCES_AND_WORLD_LIFECYCLE,
        SKILLS_GATHERING_QUESTS_AND_LOADOUTS,
        EXTERNAL_PLUGIN_AND_GENERATED_WORLD_STATE,
        VANILLA_PLAYERDATA_AND_ENDERCHESTS,
        WORLD_CHUNKS_AND_GENERATED_WORLD_FILES,
        SERVER_CONFIGURATION_AND_SETUP_APPROVALS,
        RESOURCE_PACKS_AND_CLIENT_DELIVERY,
        SCHEDULED_TASKS_CACHES_AND_IN_MEMORY_STATE,
        EXTERNAL_ECONOMY_AND_NETWORK_PROVIDER_STATE,
        DIAGNOSTIC_REPORTS_AND_RUNTIME_HEALTH,
        SETUP_WIZARD_DRAFTS,
        COMMAND_AND_TAB_COMPLETION_SURFACE,
        EXTERNAL_API_AND_DIRECT_PLUGIN_CALLERS,
        SERVER_LOGS_AND_EXTERNAL_DIAGNOSTICS,
        CONTENT_DEFINITIONS_AND_CUSTOM_PACKS,
        MODULE_REGISTRY_AND_FEATURE_READINESS,
        PLAYER_INTERFACE_SCOREBOARDS_AND_PREFERENCES,
        ITEM_FACTORIES_IDENTITIES_AND_PERSISTENT_METADATA,
        COMBAT_ENCOUNTERS_AND_DAMAGE_STATE,
        PLAYER_ABILITIES_MOVEMENT_AND_COOLDOWNS,
        MOB_AI_PROFILES_AND_ENTITY_METADATA,
        PLAYER_HEALTH_FOOD_AND_ATTRIBUTES,
        WORLD_TIME_WEATHER_AND_SLEEP,
        VEHICLES_AND_ENTITY_OWNERSHIP,
        STARTER_KIT_JOIN_DELIVERY_AND_RECEIPTS,
        PLACEHOLDER_PLAYER_DATA_EXPOSURE,
        PLUGIN_DATA_MIGRATION_AND_SHUTDOWN_WRITERS,
        SCOPED_PLUGIN_STORAGE_PATHS_AND_SYMLINKS
    }

    public enum Status {
        UNVERIFIED,
        ISOLATED,
        DISABLED_IN_TEST
    }

    public record Assessment(Status status, String evidence) {
        public Assessment {
            Objects.requireNonNull(status, "status");
            evidence = normalizeEvidence(evidence);
            if (status == Status.UNVERIFIED && !evidence.isEmpty()) {
                throw new IllegalArgumentException("Unverified entries cannot claim isolation evidence.");
            }
            if (status != Status.UNVERIFIED && evidence.isBlank()) {
                throw new IllegalArgumentException("A completed assessment requires a reason or evidence reference.");
            }
        }
    }

    public record Snapshot(Map<Subsystem, Assessment> assessments,
                           boolean activationReady,
                           List<Subsystem> blockers) {
        public Snapshot {
            assessments = Collections.unmodifiableMap(new LinkedHashMap<>(assessments));
            blockers = List.copyOf(blockers);
        }
    }

    private final Map<Subsystem, Assessment> assessments = new LinkedHashMap<>();

    public TestModeIsolationRegistry() {
        for (Subsystem subsystem : Subsystem.values()) {
            assessments.put(subsystem, new Assessment(Status.UNVERIFIED, ""));
        }
    }

    public synchronized void markIsolated(Subsystem subsystem, String evidence) {
        set(subsystem, new Assessment(Status.ISOLATED, evidence));
    }

    public synchronized void disableInTest(Subsystem subsystem, String reason) {
        set(subsystem, new Assessment(Status.DISABLED_IN_TEST, reason));
    }

    public synchronized void resetToUnverified(Subsystem subsystem) {
        set(subsystem, new Assessment(Status.UNVERIFIED, ""));
    }

    public synchronized Assessment assessment(Subsystem subsystem) {
        return assessments.get(Objects.requireNonNull(subsystem, "subsystem"));
    }

    public synchronized boolean activationReady() {
        return blockers().isEmpty();
    }

    /**
     * Throws with the exact unresolved boundaries instead of allowing callers
     * to interpret a partial assessment as permission to activate Test Mode.
     */
    public synchronized void requireActivationReady() {
        List<Subsystem> unresolved = blockers();
        if (!unresolved.isEmpty()) {
            throw new IllegalStateException("Test Mode is blocked by unverified isolation boundaries: "
                    + unresolved);
        }
    }

    public synchronized List<Subsystem> blockers() {
        return assessments.entrySet().stream()
                .filter(entry -> entry.getValue().status() == Status.UNVERIFIED)
                .map(Map.Entry::getKey)
                .toList();
    }

    public synchronized Snapshot snapshot() {
        List<Subsystem> blockers = blockers();
        return new Snapshot(assessments, blockers.isEmpty(), blockers);
    }

    private void set(Subsystem subsystem, Assessment assessment) {
        assessments.put(Objects.requireNonNull(subsystem, "subsystem"),
                Objects.requireNonNull(assessment, "assessment"));
    }

    private static String normalizeEvidence(String value) {
        String normalized = Objects.requireNonNullElse(value, "").trim();
        if (normalized.length() > 512) {
            throw new IllegalArgumentException("Assessment evidence must be 512 characters or fewer.");
        }
        return normalized;
    }
}
