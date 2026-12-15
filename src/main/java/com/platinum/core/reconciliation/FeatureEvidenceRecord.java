package com.platinum.core.reconciliation;

import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * One traceable V2-01B feature row: what is claimed, and the exact source,
 * config, route, capability, persistence, test and acceptance evidence
 * behind the claim.
 *
 * <p>Evidence levels are the AGENTS.md levels verbatim. A row is only as
 * strong as its references: {@link ReconciliationRules} downgrades claims
 * whose build/runtime/owner-approval references are missing, so a row can
 * never silently inflate source completion into build or runtime proof.
 * Explicit {@code "n/a: <reason>"} entries count as traced; blank or absent
 * fields do not. Gaps must be recorded explicitly ({@code "none"} when
 * there are none) so an empty gap list cannot masquerade as "no gaps".
 *
 * <p>Pure Java model, no Bukkit/Paper types, no 5 Sleeves coupling.
 */
public record FeatureEvidenceRecord(
        String featureId,
        String title,
        EvidenceLevel claimedLevel,
        List<String> sourcePaths,
        List<String> configKeys,
        List<String> routes,
        List<String> capabilities,
        List<String> persistence,
        List<String> testPaths,
        List<String> acceptanceCriteria,
        List<String> gaps,
        String buildRef,
        String runtimeRef,
        String ownerApprovalRef) {

    /** AGENTS.md evidence levels, in increasing strength order. */
    public enum EvidenceLevel {
        PLANNED,
        IMPLEMENTED_UNVERIFIED,
        CODE_REVIEWED,
        BUILD_VERIFIED,
        RUNTIME_VERIFIED,
        FEATURE_VERIFIED,
        RELEASE_READY
    }

    public static final int MAX_ENTRIES_PER_FIELD = 64;
    public static final int MAX_ENTRY_CHARS = 256;
    private static final Pattern FEATURE_ID =
            Pattern.compile("[A-Z][A-Z0-9]*-[0-9]{2}[A-Z]?");

    public FeatureEvidenceRecord {
        if (featureId == null || !FEATURE_ID.matcher(featureId).matches()) {
            throw new IllegalArgumentException("featureId malformed: " + featureId);
        }
        if (title == null || title.isBlank() || title.length() > MAX_ENTRY_CHARS) {
            throw new IllegalArgumentException("title must be present and bounded");
        }
        Objects.requireNonNull(claimedLevel, "claimedLevel");
        sourcePaths = checked(sourcePaths, "sourcePaths");
        configKeys = checked(configKeys, "configKeys");
        routes = checked(routes, "routes");
        capabilities = checked(capabilities, "capabilities");
        persistence = checked(persistence, "persistence");
        testPaths = checked(testPaths, "testPaths");
        acceptanceCriteria = checked(acceptanceCriteria, "acceptanceCriteria");
        gaps = checked(gaps, "gaps");
        buildRef = checkedRef(buildRef, "buildRef");
        runtimeRef = checkedRef(runtimeRef, "runtimeRef");
        ownerApprovalRef = checkedRef(ownerApprovalRef, "ownerApprovalRef");
    }

    private static List<String> checked(List<String> entries, String label) {
        Objects.requireNonNull(entries, label);
        if (entries.size() > MAX_ENTRIES_PER_FIELD) {
            throw new IllegalArgumentException(label + " exceeds bound");
        }
        for (String entry : entries) {
            if (entry == null || entry.isBlank() || entry.length() > MAX_ENTRY_CHARS) {
                throw new IllegalArgumentException(label + " entry blank or oversized");
            }
        }
        return List.copyOf(entries);
    }

    private static String checkedRef(String ref, String label) {
        if (ref != null && (ref.isBlank() || ref.length() > MAX_ENTRY_CHARS)) {
            throw new IllegalArgumentException(label + " blank or oversized");
        }
        return ref;
    }

    /** True when gaps were explicitly recorded as none. */
    public boolean gapsExplicitlyNone() {
        return gaps.size() == 1 && gaps.get(0).equalsIgnoreCase("none");
    }
}
