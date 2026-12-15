package com.platinum.core.reconciliation;

import com.platinum.core.reconciliation.FeatureEvidenceRecord.EvidenceLevel;
import java.util.List;

/**
 * Seed catalogue for the V2-01B second pass, transcribed from the initial
 * family classification in
 * docs/PLATINUMBRIDGE_V2_01B_FEATURE_RECONCILIATION_2026-11-13.md.
 *
 * <p>Reconciliation finding recorded while transcribing: that document's
 * prose says "30 feature families" / "30 module-family rows", but its
 * classification table contains 29 rows. This catalogue encodes the 29
 * traceable rows and does not invent a thirtieth; identifying the missing
 * family (or correcting the prose) is an explicit V2-01B exit item.
 *
 * <p>Each family starts as an untraced row (gap recorded, trace fields
 * empty) so the reconciliation summary reports the pass as incomplete
 * until exact source/config/route/capability/persistence/test/acceptance
 * evidence is filled in per sub-feature. "Partial" in the source document
 * maps to IMPLEMENTED_UNVERIFIED here: a connected source path exists, the
 * full journey is not proven.
 *
 * <p>Pure Java, no Bukkit/Paper types, no 5 Sleeves coupling.
 */
public final class V201bFamilyCatalogue {

    /** One documented family row before sub-feature tracing. */
    public record Family(String featureId, String documentedStatus,
                         EvidenceLevel initialLevel, String mainGap) { }

    /** Families the source document claims, versus rows it actually lists. */
    public static final int DOCUMENTED_CLAIMED_FAMILIES = 30;

    private static final List<Family> FAMILIES = List.of(
            new Family("CORE-00", "Implemented-unverified foundation", EvidenceLevel.IMPLEMENTED_UNVERIFIED, "Audit every direct listener/task/service and prove shutdown/disable ownership"),
            new Family("CORE-01", "Partial", EvidenceLevel.IMPLEMENTED_UNVERIFIED, "Full schema migration, restart, corruption, privacy, import/export and backup matrix"),
            new Family("CORE-02", "Implemented-unverified foundation", EvidenceLevel.IMPLEMENTED_UNVERIFIED, "Every command/menu/NPC/service action needs a capability and failure-path mapping"),
            new Family("CORE-03", "Partial", EvidenceLevel.IMPLEMENTED_UNVERIFIED, "Stable versioned public API, extension lifecycle and compatibility contract"),
            new Family("CORE-04", "Partial", EvidenceLevel.IMPLEMENTED_UNVERIFIED, "Service-owned reload/rollback contracts, complete health/dependency explanation"),
            new Family("PLAYER-01", "Partial", EvidenceLevel.IMPLEMENTED_UNVERIFIED, "Reward-source ownership, full player journey, catalogue parity, caps, stat consumers and persistence"),
            new Family("COMBAT-01", "Partial", EvidenceLevel.IMPLEMENTED_UNVERIFIED, "Full ability/defence/magic/PvP catalogue, balance, configuration and combat acceptance"),
            new Family("ITEM-01", "Partial", EvidenceLevel.IMPLEMENTED_UNVERIFIED, "Canonical identity through crafting, affixes, repair, trade, mail, shop, collections and Bedrock"),
            new Family("PROF-01", "Partial", EvidenceLevel.IMPLEMENTED_UNVERIFIED, "Complete job loops, resource regeneration, contracts/orders, anti-farm and every award source"),
            new Family("SURV-01", "Partial", EvidenceLevel.IMPLEMENTED_UNVERIFIED, "Full condition lifecycle, world/region gates, death/recovery, food/water/sleep and performance"),
            new Family("MOB-01", "Partial", EvidenceLevel.IMPLEMENTED_UNVERIFIED, "Complete archetypes, ecology, loot, faction, bestiary, population and cleanup acceptance"),
            new Family("QUEST-01", "Partial", EvidenceLevel.IMPLEMENTED_UNVERIFIED, "Authored campaigns, reset rules, sharing/offline progress and reward recovery"),
            new Family("NPC-01", "Partial", EvidenceLevel.IMPLEMENTED_UNVERIFIED, "Reusable NPC registry, schedules, authoring, persistent choices and interaction-route arbitration"),
            new Family("WORLD-01", "Partial", EvidenceLevel.IMPLEMENTED_UNVERIFIED, "Complete Wayfinder unlock/return journey, dimension policy and safe travel coverage"),
            new Family("DUNGEON-01", "Partial", EvidenceLevel.IMPLEMENTED_UNVERIFIED, "Dedicated lifecycle, instances/rooms, queue, checkpoints and restart/offline participant recovery"),
            new Family("ECON-01", "Implemented-unverified foundation", EvidenceLevel.IMPLEMENTED_UNVERIFIED, "End-to-end crash/concurrency/dupe tests; trade remains gated until escrow acceptance"),
            new Family("SOCIAL-01", "Partial", EvidenceLevel.IMPLEMENTED_UNVERIFIED, "Blocking/privacy, messaging, party UX, full guild/faction/town journeys and recovery"),
            new Family("LAND-01", "Partial", EvidenceLevel.IMPLEMENTED_UNVERIFIED, "Trust/flags, rollback, staff inspection and optional protection adapter acceptance"),
            new Family("SPAWN-01", "Partial", EvidenceLevel.IMPLEMENTED_UNVERIFIED, "First-run wizard, all spawn/respawn modes, preview/import/export and rollback journey"),
            new Family("EVENT-01", "Implemented-unverified foundation", EvidenceLevel.IMPLEMENTED_UNVERIFIED, "Full reversible world-state policy, reward recovery, content breadth and restart acceptance"),
            new Family("UI-01", "Partial", EvidenceLevel.IMPLEMENTED_UNVERIFIED, "Route parity, accessibility/localization, channel ownership, inventory safety and Bedrock UX"),
            new Family("ADMIN-01", "Partial", EvidenceLevel.IMPLEMENTED_UNVERIFIED, "Complete per-action permission matrix, operational recovery and anti-exploit coverage"),
            new Family("DEV-01", "Partial", EvidenceLevel.IMPLEMENTED_UNVERIFIED, "Stable public API, extension contracts, content-pack validation and distribution"),
            new Family("PROPERTY-01", "Partial", EvidenceLevel.IMPLEMENTED_UNVERIFIED, "Full settlement simulation, residents, projects and lifecycle"),
            new Family("WORLD-02", "Partial", EvidenceLevel.IMPLEMENTED_UNVERIFIED, "World generation, reset, import/export, resource-world lifecycle and rollback"),
            new Family("NETWORK-01", "Deferred / adapter architecture", EvidenceLevel.PLANNED, "No complete proxy/multi-server identity, economy, party or transfer layer confirmed"),
            new Family("RETAIN-01", "Partial", EvidenceLevel.IMPLEMENTED_UNVERIFIED, "Full streaks, login rewards, milestones, collection journeys and time/reset policy"),
            new Family("MODE-01", "Planned / partial foundations", EvidenceLevel.PLANNED, "Actual server-mode preset matrices and mode-specific player journeys are not yet implemented"),
            new Family("INTEGRATION-01", "Adapter candidates", EvidenceLevel.PLANNED, "Each provider needs independent optionality, version checks, failure isolation and tests")
    );

    private V201bFamilyCatalogue() { }

    public static List<Family> families() {
        return FAMILIES;
    }

    /** True while the claimed family count exceeds the traceable rows. */
    public static boolean hasCountDiscrepancy() {
        return FAMILIES.size() != DOCUMENTED_CLAIMED_FAMILIES;
    }

    /**
     * Untraced seed rows for the reconciliation pass: claimed level and gap
     * from the document, every trace field still to be filled with exact
     * evidence. Summarising these must not meet the exit criteria.
     */
    public static List<FeatureEvidenceRecord> seedRows() {
        return FAMILIES.stream()
                .map(family -> new FeatureEvidenceRecord(
                        family.featureId(), family.documentedStatus(),
                        family.initialLevel(),
                        List.of(), List.of(), List.of(), List.of(),
                        List.of(), List.of(), List.of(),
                        List.of(family.mainGap()), null, null, null))
                .toList();
    }
}
