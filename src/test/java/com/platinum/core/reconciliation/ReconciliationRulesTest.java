package com.platinum.core.reconciliation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.platinum.core.reconciliation.FeatureEvidenceRecord.EvidenceLevel;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Authored tests for V2-01B reconciliation prep. Pure Java; evidence level
 * implemented (unverified) until run on a Java 25 host.
 */
class ReconciliationRulesTest {

    private static FeatureEvidenceRecord row(EvidenceLevel level, String buildRef,
                                             String runtimeRef, String ownerRef,
                                             List<String> gaps) {
        return new FeatureEvidenceRecord("ECON-01", "Economy foundation", level,
                List.of("src/main/java/com/platinum/core/economy/EconomyService.java"),
                List.of("core.modules.economy.enabled"),
                List.of("Nether Star > Shop"),
                List.of("economy.use"),
                List.of("economy journal, schema-versioned, atomic replace"),
                List.of("src/test/java/com/platinum/core/economy/EconomyServiceTest.java"),
                List.of("buy/sell rollback and restart recovery pass"),
                gaps, buildRef, runtimeRef, ownerRef);
    }

    @Test
    void completeHonestRowPassesAndExitGateOpens() {
        FeatureEvidenceRecord honest = row(EvidenceLevel.IMPLEMENTED_UNVERIFIED,
                null, null, null, List.of("crash/concurrency/dupe tests outstanding"));
        assertTrue(ReconciliationRules.isRowComplete(honest));
        assertEquals(EvidenceLevel.IMPLEMENTED_UNVERIFIED,
                ReconciliationRules.effectiveLevel(honest));
        ReconciliationRules.Summary summary =
                ReconciliationRules.summarize(List.of(honest));
        assertTrue(summary.exitCriteriaMet());
        assertTrue(summary.mayStartV202C2());
    }

    @Test
    void inflatedClaimsAreDowngradedNeverUpgraded() {
        FeatureEvidenceRecord inflated = row(EvidenceLevel.RELEASE_READY,
                null, null, null, List.of("trade escrow acceptance outstanding"));
        assertFalse(ReconciliationRules.claimProblems(inflated).isEmpty());
        assertFalse(ReconciliationRules.isRowComplete(inflated));
        assertEquals(EvidenceLevel.CODE_REVIEWED,
                ReconciliationRules.effectiveLevel(inflated));
        FeatureEvidenceRecord buildOnly = row(EvidenceLevel.FEATURE_VERIFIED,
                "CI run 123, commit abc", null, null, List.of("none"));
        assertEquals(EvidenceLevel.BUILD_VERIFIED,
                ReconciliationRules.effectiveLevel(buildOnly));
        FeatureEvidenceRecord ready = row(EvidenceLevel.RELEASE_READY,
                "CI run 123, commit abc", "disposable Paper 26.1.2 restart log",
                "owner approval 2026-12-15", List.of("none"));
        assertTrue(ReconciliationRules.claimProblems(ready).isEmpty());
        assertEquals(EvidenceLevel.RELEASE_READY,
                ReconciliationRules.effectiveLevel(ready));
    }

    @Test
    void missingTraceAndDuplicatesBlockExit() {
        FeatureEvidenceRecord untraced = new FeatureEvidenceRecord(
                "CORE-00", "foundation", EvidenceLevel.IMPLEMENTED_UNVERIFIED,
                List.of(), List.of(), List.of(), List.of(), List.of(), List.of(),
                List.of(), List.of(), null, null, null);
        assertEquals(8, ReconciliationRules.missingTraceFields(untraced).size());
        assertEquals(EvidenceLevel.PLANNED, ReconciliationRules.effectiveLevel(untraced));
        FeatureEvidenceRecord honest = row(EvidenceLevel.IMPLEMENTED_UNVERIFIED,
                null, null, null, List.of("gap recorded"));
        ReconciliationRules.Summary dup =
                ReconciliationRules.summarize(List.of(honest, honest));
        assertEquals(List.of("ECON-01"), dup.duplicateFeatureIds());
        assertFalse(dup.exitCriteriaMet());
        assertFalse(ReconciliationRules.summarize(List.of()).exitCriteriaMet());
        assertFalse(ReconciliationRules.summarize(null).mayStartV202C2());
    }

    @Test
    void explicitNotApplicableCountsAsTraced() {
        FeatureEvidenceRecord na = new FeatureEvidenceRecord(
                "DEV-01", "developer platform", EvidenceLevel.PLANNED,
                List.of("n/a: no source yet, planned only"),
                List.of("n/a: no config surface"),
                List.of("n/a: no player route"),
                List.of("n/a: no capability"),
                List.of("n/a: no persistence"),
                List.of("n/a: nothing to test yet"),
                List.of("public API contract reviewed by owner"),
                List.of("stable versioned public API not implemented"),
                null, null, null);
        assertTrue(ReconciliationRules.missingTraceFields(na).isEmpty());
        assertTrue(ReconciliationRules.isRowComplete(na));
    }

    @Test
    void catalogueRecordsCountDiscrepancyAndSeedsIncompletePass() {
        assertEquals(29, V201bFamilyCatalogue.families().size());
        assertEquals(30, V201bFamilyCatalogue.DOCUMENTED_CLAIMED_FAMILIES);
        assertTrue(V201bFamilyCatalogue.hasCountDiscrepancy());
        long unique = V201bFamilyCatalogue.families().stream()
                .map(V201bFamilyCatalogue.Family::featureId).distinct().count();
        assertEquals(29, unique);
        ReconciliationRules.Summary seeds =
                ReconciliationRules.summarize(V201bFamilyCatalogue.seedRows());
        assertEquals(29, seeds.totalRows());
        assertEquals(0, seeds.completeRows());
        assertFalse(seeds.exitCriteriaMet());
        assertFalse(seeds.mayStartV202C2());
    }

    @Test
    void recordValidationFailsClosed() {
        assertThrows(IllegalArgumentException.class, () -> new FeatureEvidenceRecord(
                "not an id", "title", EvidenceLevel.PLANNED,
                List.of(), List.of(), List.of(), List.of(), List.of(), List.of(),
                List.of(), List.of(), null, null, null));
        assertThrows(IllegalArgumentException.class, () ->
                row(EvidenceLevel.PLANNED, " ", null, null, List.of("gap")));
    }
}
