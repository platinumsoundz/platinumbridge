package com.platinum.core.review;

import com.platinum.core.review.OperatorReviewQueue.Entry;
import com.platinum.core.review.OperatorReviewQueue.Source;
import com.platinum.core.review.OperatorReviewResolution.Decision;
import com.platinum.core.review.OperatorReviewResolution.DecisionRequest;
import com.platinum.core.review.OperatorReviewResolution.Outcome;
import com.platinum.core.review.OperatorReviewResolution.Proposal;
import com.platinum.core.review.OperatorReviewResolution.ProposalKind;
import com.platinum.core.review.OperatorReviewResolution.Status;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Exactly-once ledger + append-only, checksum-chained audit for
 * {@link OperatorReviewResolution} decisions.
 *
 * <ul>
 *   <li>The first approved evidence-based resolution for an entry is
 *       terminal. An exact retry (same kind, state and evidence) is an
 *       idempotent no-op that appends nothing; a different resolution
 *       for the same entry is a conflict — the original stands, the
 *       attempt is audited, and nothing is applied twice.</li>
 *   <li>Rejections, rule refusals, keep-in-review and escalations are
 *       audited but never consume the terminal slot.</li>
 *   <li>The audit is bounded and never evicted: when it is full, new
 *       decisions fail closed rather than proceed unaudited.</li>
 *   <li>Every audit entry hash-chains to its predecessor
 *       ({@link #verifyChain}), so edits, gaps and reordering are
 *       detectable after the fact. {@link #restore} additionally
 *       re-validates the decision semantics derivable from the audit
 *       (a hash chain is not a MAC: a forged entry can carry a correct
 *       hash), and {@code OperatorReviewResolutionLedgerStore} is the
 *       file-persistence adapter over this core.</li>
 * </ul>
 *
 * <p>Pure Java, no Bukkit/Paper types, no 5 Sleeves coupling. The ledger
 * authorises the owning coordinator; it never replays a hand-off itself.
 */
public final class OperatorReviewResolutionLedger {

    public static final int DEFAULT_MAX_AUDIT_ENTRIES = 10_000;
    public static final int MAX_AUDIT_ENTRIES = 100_000;
    static final String GENESIS_HASH = "0".repeat(64);

    public record AuditEntry(long seq, Source source, UUID id, String expectedState,
                             ProposalKind kind, Decision decision, UUID proposerId,
                             UUID operatorId, String evidenceFingerprint,
                             Status status, String code, String reason,
                             long atMillis, String prevHash, String hash) {
        public AuditEntry {
            Objects.requireNonNull(source, "source");
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(expectedState, "expectedState");
            Objects.requireNonNull(kind, "kind");
            Objects.requireNonNull(decision, "decision");
            Objects.requireNonNull(proposerId, "proposerId");
            Objects.requireNonNull(operatorId, "operatorId");
            Objects.requireNonNull(status, "status");
            Objects.requireNonNull(code, "code");
            Objects.requireNonNull(reason, "reason");
            Objects.requireNonNull(prevHash, "prevHash");
            Objects.requireNonNull(hash, "hash");
            if (seq < 1L || atMillis < 0L) {
                throw new IllegalArgumentException("seq/atMillis out of bounds");
            }
        }

        String canonical() {
            return seq + "|" + source + "|" + id + "|" + expectedState + "|" + kind
                    + "|" + decision + "|" + proposerId + "|" + operatorId + "|"
                    + (evidenceFingerprint == null ? "none" : evidenceFingerprint)
                    + "|" + status + "|" + code + "|" + reason + "|" + atMillis
                    + "|" + prevHash;
        }
    }

    private final int maxAuditEntries;
    private final List<AuditEntry> audit = new ArrayList<>();
    private final Map<String, AuditEntry> terminalByKey = new HashMap<>();

    public OperatorReviewResolutionLedger() {
        this(DEFAULT_MAX_AUDIT_ENTRIES);
    }

    public OperatorReviewResolutionLedger(int maxAuditEntries) {
        if (maxAuditEntries < 1 || maxAuditEntries > MAX_AUDIT_ENTRIES) {
            throw new IllegalArgumentException(
                    "maxAuditEntries out of bounds: " + maxAuditEntries);
        }
        this.maxAuditEntries = maxAuditEntries;
    }

    /**
     * Evaluate and record one decision. The returned outcome is the only
     * authority the owning coordinator may act on, and only when
     * {@code coordinatorMustApply} is true.
     */
    public synchronized Outcome resolve(Entry entry, Proposal proposal,
                                        DecisionRequest request, long nowMillis) {
        Objects.requireNonNull(entry, "entry");
        Objects.requireNonNull(proposal, "proposal");
        Objects.requireNonNull(request, "request");

        AuditEntry terminal = terminalByKey.get(key(entry.source(), entry.id()));
        if (terminal != null) {
            boolean exactRetry = request.decision() == Decision.APPROVE
                    && proposal.kind() == terminal.kind()
                    && proposal.expectedState().equals(terminal.expectedState())
                    && Objects.equals(proposal.evidenceFingerprint(),
                            terminal.evidenceFingerprint());
            if (exactRetry) {
                // Exactly-once: already authorised; append nothing, apply
                // nothing a second time.
                return new Outcome(Status.ALREADY_RESOLVED_IDEMPOTENT,
                        "already-resolved", false, false, false, true);
            }
            Outcome conflict = new Outcome(
                    Status.CONFLICTING_RESOLUTION_FAIL_CLOSED,
                    "conflicting-resolution-original-stands",
                    false, false, false, false);
            append(entry, proposal, request, conflict);
            return conflict;
        }

        if (audit.size() >= maxAuditEntries) {
            // No audit room means no decision: fail closed, unaudited
            // approvals are never permitted.
            return OperatorReviewResolution.failClosed("audit-full-fail-closed");
        }
        Outcome outcome = OperatorReviewResolution.evaluate(
                entry, proposal, request, nowMillis);
        AuditEntry recorded = append(entry, proposal, request, outcome);
        if (outcome.terminalResolution()
                && outcome.status() == Status.APPROVED_FOR_COORDINATOR) {
            terminalByKey.put(key(entry.source(), entry.id()), recorded);
        }
        return outcome;
    }

    public synchronized List<AuditEntry> audit() {
        return List.copyOf(audit);
    }

    public int maxAuditEntries() {
        return maxAuditEntries;
    }

    /**
     * Rebuild a ledger from persisted audit entries, failing closed on
     * anything {@link #resolve} could not have produced: broken hash
     * chain, malformed fields, an approved {@code REPLAY_HANDOFF}, a
     * terminal resolution without evidence, a second terminal (or any
     * non-conflict decision) after an entry was resolved, a conflict
     * with no prior terminal, or a status/code/decision combination
     * the rules never emit (including the never-audited
     * {@code ALREADY_RESOLVED_IDEMPOTENT} and {@code audit-full}
     * outcomes). Severity is not part of the audit, so four-eyes for
     * AMBIGUOUS entries is enforced at resolve time, before the entry
     * is persisted, and cannot be re-derived here.
     */
    static OperatorReviewResolutionLedger restore(List<AuditEntry> persisted,
                                                  int maxAuditEntries) {
        Objects.requireNonNull(persisted, "persisted");
        OperatorReviewResolutionLedger ledger =
                new OperatorReviewResolutionLedger(maxAuditEntries);
        if (persisted.size() > maxAuditEntries) {
            throw new IllegalArgumentException(
                    "persisted audit exceeds cap: " + persisted.size());
        }
        if (!verifyChain(persisted)) {
            throw new IllegalArgumentException("audit hash chain failed verification");
        }
        for (AuditEntry entry : persisted) {
            validateRestored(entry, ledger.terminalByKey);
            ledger.audit.add(entry);
            if (isTerminal(entry)) {
                ledger.terminalByKey.put(key(entry.source(), entry.id()), entry);
            }
        }
        return ledger;
    }

    /** True only for the approved evidence resolution that consumes the slot. */
    static boolean isTerminal(AuditEntry entry) {
        return entry.status() == Status.APPROVED_FOR_COORDINATOR
                && (entry.kind() == ProposalKind.CONFIRM_APPLIED_FROM_EVIDENCE
                        || entry.kind() == ProposalKind.RETURN_TO_OWNER_FROM_EVIDENCE);
    }

    /** Field-shape validation shared by {@link #restore} and the file codec. */
    static void validateFields(AuditEntry entry) {
        Objects.requireNonNull(entry, "entry");
        String state = entry.expectedState();
        if (state.isBlank() || state.length() > 128 || state.indexOf('|') >= 0
                || state.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("expectedState is not a clean state label");
        }
        String reason = entry.reason();
        if (reason.length() < OperatorReviewResolution.MIN_REASON_LENGTH
                || reason.length() > OperatorReviewResolution.MAX_REASON_LENGTH
                || reason.indexOf('|') >= 0
                || reason.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("reason is not a clean audited reason");
        }
        if (entry.evidenceFingerprint() != null
                && !isSha256Hex(entry.evidenceFingerprint())) {
            throw new IllegalArgumentException(
                    "evidenceFingerprint must be lowercase SHA-256 hex");
        }
        if (!isSha256Hex(entry.prevHash()) || !isSha256Hex(entry.hash())) {
            throw new IllegalArgumentException("hashes must be lowercase SHA-256 hex");
        }
    }

    private static boolean isSha256Hex(String text) {
        return text != null && text.length() == 64
                && text.chars().allMatch(c ->
                        (c >= '0' && c <= '9') || (c >= 'a' && c <= 'f'));
    }

    private static void validateRestored(AuditEntry entry,
                                         Map<String, AuditEntry> terminalByKey) {
        validateFields(entry);
        AuditEntry terminal = terminalByKey.get(key(entry.source(), entry.id()));
        if (terminal != null && entry.status() != Status.CONFLICTING_RESOLUTION_FAIL_CLOSED) {
            // Once resolved, resolve() audits only conflicting attempts;
            // exact retries append nothing. Anything else is forged.
            throw new IllegalArgumentException(
                    "non-conflict audit entry after terminal resolution");
        }
        boolean evidenceKind = entry.kind() == ProposalKind.CONFIRM_APPLIED_FROM_EVIDENCE
                || entry.kind() == ProposalKind.RETURN_TO_OWNER_FROM_EVIDENCE;
        boolean approved = entry.decision() == Decision.APPROVE;
        switch (entry.status()) {
            case APPROVED_FOR_COORDINATOR -> {
                if (!approved) {
                    throw new IllegalArgumentException("approved status without APPROVE");
                }
                if (entry.kind() == ProposalKind.REPLAY_HANDOFF) {
                    throw new IllegalArgumentException(
                            "REPLAY_HANDOFF is never approved");
                }
                if (evidenceKind) {
                    if (!"approved-evidence-resolution".equals(entry.code())
                            || entry.evidenceFingerprint() == null) {
                        throw new IllegalArgumentException(
                                "terminal resolution without evidence/code");
                    }
                } else if (entry.kind() == ProposalKind.KEEP_IN_REVIEW) {
                    requireCode(entry, "kept-in-review");
                } else {
                    requireCode(entry, "escalated");
                }
            }
            case REJECTED_STAYS_IN_REVIEW -> {
                if (approved) {
                    throw new IllegalArgumentException("rejected status with APPROVE");
                }
                requireCode(entry, "operator-rejected");
            }
            case RULE_REJECTED_FAIL_CLOSED -> validateRuleRejection(entry, evidenceKind, approved);
            case CONFLICTING_RESOLUTION_FAIL_CLOSED -> {
                requireCode(entry, "conflicting-resolution-original-stands");
                if (terminal == null) {
                    throw new IllegalArgumentException(
                            "conflicting resolution with no prior terminal");
                }
                boolean exactRetry = approved
                        && entry.kind() == terminal.kind()
                        && entry.expectedState().equals(terminal.expectedState())
                        && Objects.equals(entry.evidenceFingerprint(),
                                terminal.evidenceFingerprint());
                if (exactRetry) {
                    throw new IllegalArgumentException(
                            "exact retry is idempotent and never audited");
                }
            }
            case ALREADY_RESOLVED_IDEMPOTENT -> throw new IllegalArgumentException(
                    "idempotent retry outcome is never audited");
        }
    }

    private static void validateRuleRejection(AuditEntry entry,
                                              boolean evidenceKind, boolean approved) {
        switch (entry.code()) {
            // Refused before the approve/reject branch: either decision.
            case "proposal-entry-mismatch", "stale-state", "clock-untrusted",
                    "proposal-expired" -> {
            }
            case "never-auto-replay-ambiguous" -> {
                if (!approved || entry.kind() != ProposalKind.REPLAY_HANDOFF) {
                    throw new IllegalArgumentException(
                            "never-auto-replay code on a non-replay entry");
                }
            }
            case "severity-not-resolvable-by-evidence" -> {
                if (!approved || !evidenceKind) {
                    throw new IllegalArgumentException(
                            "severity code on a non-evidence entry");
                }
            }
            case "evidence-required" -> {
                if (!approved || !evidenceKind || entry.evidenceFingerprint() != null) {
                    throw new IllegalArgumentException(
                            "evidence-required code with evidence present");
                }
            }
            case "four-eyes-required" -> {
                if (!approved || !evidenceKind || entry.evidenceFingerprint() == null
                        || !entry.proposerId().equals(entry.operatorId())) {
                    throw new IllegalArgumentException(
                            "four-eyes code without same proposer/operator");
                }
            }
            // "audit-full-fail-closed" is returned unaudited, so it can
            // never legitimately appear in a persisted audit.
            default -> throw new IllegalArgumentException(
                    "unknown rule-rejection code: " + entry.code());
        }
    }

    private static void requireCode(AuditEntry entry, String code) {
        if (!code.equals(entry.code())) {
            throw new IllegalArgumentException(
                    "status/code mismatch: " + entry.status() + "/" + entry.code());
        }
    }

    public synchronized Optional<AuditEntry> terminalResolution(Source source, UUID id) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(id, "id");
        return Optional.ofNullable(terminalByKey.get(key(source, id)));
    }

    /** Recompute sequence, links and hashes; any tamper fails the chain. */
    public static boolean verifyChain(List<AuditEntry> entries) {
        Objects.requireNonNull(entries, "entries");
        String prev = GENESIS_HASH;
        long expectedSeq = 1L;
        for (AuditEntry entry : entries) {
            if (entry == null || entry.seq() != expectedSeq
                    || !entry.prevHash().equals(prev)
                    || !entry.hash().equals(sha256Hex(entry.canonical()))) {
                return false;
            }
            prev = entry.hash();
            expectedSeq++;
        }
        return true;
    }

    private AuditEntry append(Entry entry, Proposal proposal,
                              DecisionRequest request, Outcome outcome) {
        if (audit.size() >= maxAuditEntries) {
            // Only reachable on the conflict path when the audit filled
            // after the terminal resolution; the original still stands
            // and the caller still gets the fail-closed outcome.
            return null;
        }
        long seq = audit.size() + 1L;
        String prev = audit.isEmpty() ? GENESIS_HASH : audit.get(audit.size() - 1).hash();
        AuditEntry unsigned = new AuditEntry(seq, entry.source(), entry.id(),
                proposal.expectedState(), proposal.kind(), request.decision(),
                proposal.proposerId(), request.operatorId(),
                proposal.evidenceFingerprint(), outcome.status(), outcome.code(),
                request.reason(), request.decidedAtMillis(), prev, GENESIS_HASH);
        AuditEntry signed = new AuditEntry(seq, entry.source(), entry.id(),
                proposal.expectedState(), proposal.kind(), request.decision(),
                proposal.proposerId(), request.operatorId(),
                proposal.evidenceFingerprint(), outcome.status(), outcome.code(),
                request.reason(), request.decidedAtMillis(), prev,
                sha256Hex(unsigned.canonical()));
        audit.add(signed);
        return signed;
    }

    private static String key(Source source, UUID id) {
        return source.name() + ":" + id;
    }

    static String sha256Hex(String text) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                hex.append(Character.forDigit((b >> 4) & 0xF, 16));
                hex.append(Character.forDigit(b & 0xF, 16));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
