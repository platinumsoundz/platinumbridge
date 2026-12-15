package com.platinum.core.reconciliation;

import com.platinum.core.reconciliation.FeatureEvidenceRecord.EvidenceLevel;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * V2-01B reconciliation rules: row completeness, claim inflation checks and
 * the exit gate that must pass before V2-02C2 preset preview starts.
 *
 * <p>A complete row traces source paths, config keys, UI/command routes,
 * capabilities, persistence, tests and acceptance criteria (explicit
 * {@code "n/a: <reason>"} counts as traced) and records its gaps. Claims
 * are capped by their references: build-verified needs a build reference
 * (exact run/commit), runtime/feature-verified need a runtime reference,
 * feature-verified also needs tests and acceptance criteria, and
 * release-ready additionally needs owner approval and no recorded gaps.
 * The summary never upgrades a claim; it reports the effective level.
 *
 * <p>Pure Java, no Bukkit/Paper types, no 5 Sleeves coupling.
 */
public final class ReconciliationRules {

    /** Aggregate outcome of one reconciliation pass. */
    public record Summary(int totalRows, int completeRows, int inflatedRows,
                          List<String> duplicateFeatureIds,
                          Map<EvidenceLevel, Integer> rowsByEffectiveLevel,
                          boolean exitCriteriaMet) {
        public Summary {
            duplicateFeatureIds = List.copyOf(duplicateFeatureIds);
            rowsByEffectiveLevel = Map.copyOf(rowsByEffectiveLevel);
        }

        /** V2-02C2 follows only after the V2-01B exit criteria are met. */
        public boolean mayStartV202C2() {
            return exitCriteriaMet;
        }
    }

    private ReconciliationRules() { }

    /** Trace fields with no entries at all; explicit n/a entries count. */
    public static List<String> missingTraceFields(FeatureEvidenceRecord record) {
        if (record == null) {
            return List.of("record");
        }
        List<String> missing = new ArrayList<>();
        if (record.sourcePaths().isEmpty()) {
            missing.add("sourcePaths");
        }
        if (record.configKeys().isEmpty()) {
            missing.add("configKeys");
        }
        if (record.routes().isEmpty()) {
            missing.add("routes");
        }
        if (record.capabilities().isEmpty()) {
            missing.add("capabilities");
        }
        if (record.persistence().isEmpty()) {
            missing.add("persistence");
        }
        if (record.testPaths().isEmpty()) {
            missing.add("testPaths");
        }
        if (record.acceptanceCriteria().isEmpty()) {
            missing.add("acceptanceCriteria");
        }
        if (record.gaps().isEmpty()) {
            missing.add("gaps");
        }
        return List.copyOf(missing);
    }

    /** Reasons the claimed level exceeds its evidence; empty means honest. */
    public static List<String> claimProblems(FeatureEvidenceRecord record) {
        if (record == null) {
            return List.of("missing record");
        }
        List<String> problems = new ArrayList<>();
        EvidenceLevel claimed = record.claimedLevel();
        if (claimed.ordinal() >= EvidenceLevel.IMPLEMENTED_UNVERIFIED.ordinal()
                && record.sourcePaths().isEmpty()) {
            problems.add("implemented claim without source paths");
        }
        if (claimed.ordinal() >= EvidenceLevel.BUILD_VERIFIED.ordinal()
                && record.buildRef() == null) {
            problems.add("build-verified claim without an exact build reference");
        }
        if (claimed.ordinal() >= EvidenceLevel.RUNTIME_VERIFIED.ordinal()
                && record.runtimeRef() == null) {
            problems.add("runtime-verified claim without a runtime reference");
        }
        if (claimed.ordinal() >= EvidenceLevel.FEATURE_VERIFIED.ordinal()
                && (record.testPaths().isEmpty()
                        || record.acceptanceCriteria().isEmpty())) {
            problems.add("feature-verified claim without tests and acceptance criteria");
        }
        if (claimed == EvidenceLevel.RELEASE_READY) {
            if (record.ownerApprovalRef() == null) {
                problems.add("release-ready claim without owner approval");
            }
            if (!record.gapsExplicitlyNone()) {
                problems.add("release-ready claim with recorded gaps");
            }
        }
        return List.copyOf(problems);
    }

    /**
     * Highest level the references actually support. Downgrade only: this
     * never raises a claim, and missing source caps the row at PLANNED.
     */
    public static EvidenceLevel effectiveLevel(FeatureEvidenceRecord record) {
        if (record == null || record.sourcePaths().isEmpty()) {
            return EvidenceLevel.PLANNED;
        }
        EvidenceLevel cap = record.claimedLevel();
        if (record.buildRef() == null
                && cap.ordinal() > EvidenceLevel.CODE_REVIEWED.ordinal()) {
            cap = EvidenceLevel.CODE_REVIEWED;
        }
        if (record.runtimeRef() == null
                && cap.ordinal() > EvidenceLevel.BUILD_VERIFIED.ordinal()) {
            cap = EvidenceLevel.BUILD_VERIFIED;
        }
        if ((record.testPaths().isEmpty() || record.acceptanceCriteria().isEmpty())
                && cap.ordinal() > EvidenceLevel.RUNTIME_VERIFIED.ordinal()) {
            cap = EvidenceLevel.RUNTIME_VERIFIED;
        }
        if (cap == EvidenceLevel.RELEASE_READY
                && (record.ownerApprovalRef() == null || !record.gapsExplicitlyNone())) {
            cap = EvidenceLevel.FEATURE_VERIFIED;
        }
        return cap;
    }

    /** Complete = fully traced and claim not inflated. Gaps may be recorded. */
    public static boolean isRowComplete(FeatureEvidenceRecord record) {
        return record != null
                && missingTraceFields(record).isEmpty()
                && claimProblems(record).isEmpty();
    }

    /**
     * Summarise one pass. Exit criteria: at least one row, every row
     * complete, no duplicate feature ids and no inflated claims.
     */
    public static Summary summarize(List<FeatureEvidenceRecord> records) {
        if (records == null) {
            return new Summary(0, 0, 0, List.of(), Map.of(), false);
        }
        Set<String> seen = new HashSet<>();
        List<String> duplicates = new ArrayList<>();
        Map<EvidenceLevel, Integer> byLevel = new EnumMap<>(EvidenceLevel.class);
        int complete = 0;
        int inflated = 0;
        for (FeatureEvidenceRecord record : records) {
            if (record == null) {
                inflated++;
                continue;
            }
            if (!seen.add(record.featureId()) && !duplicates.contains(record.featureId())) {
                duplicates.add(record.featureId());
            }
            if (isRowComplete(record)) {
                complete++;
            }
            if (!claimProblems(record).isEmpty()) {
                inflated++;
            }
            byLevel.merge(effectiveLevel(record), 1, Integer::sum);
        }
        boolean exit = !records.isEmpty()
                && complete == records.size()
                && duplicates.isEmpty()
                && inflated == 0;
        return new Summary(records.size(), complete, inflated, duplicates, byLevel, exit);
    }
}
