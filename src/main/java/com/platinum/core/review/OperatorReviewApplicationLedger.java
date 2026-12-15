package com.platinum.core.review;

import com.platinum.core.review.OperatorReviewApplicationPlan.Plan;
import com.platinum.core.review.OperatorReviewApplicationPlan.Step;
import com.platinum.core.review.OperatorReviewApplicationVerification.Finding;
import com.platinum.core.review.OperatorReviewApplicationVerification.Observation;
import com.platinum.core.review.OperatorReviewQueue.Source;
import com.platinum.core.review.OperatorReviewResolution.ProposalKind;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Exactly-once verification-receipt ledger for operator review
 * applications (slice 18): the durable counterpart of the read-only
 * {@link OperatorReviewApplicationVerification} check (slice 17).
 * Verification alone forgets its answer on restart, so without this
 * ledger a confirmed closure could be re-verified, re-reported, or
 * quietly contradicted by a later snapshot. This ledger records the
 * first confirmed closure as a terminal receipt and never lets a
 * later observation rewrite it.
 *
 * <ul>
 *   <li>The finding itself is computed by
 *       {@link OperatorReviewApplicationVerification#verify} on a
 *       one-step plan, so ledger and verification cannot drift: only
 *       off-queue with a moved state is {@code CLOSED_CONFIRMED}.</li>
 *   <li>First confirmed closure consumes the entry's exactly-once
 *       slot ({@code RECEIPT_RECORDED}). An exact re-verification
 *       (same kind, expected state, approval time and closed state)
 *       is an idempotent no-op that appends nothing. Anything else
 *       after a receipt — a different closed state, a different
 *       resolution, or the record reappearing in the queue — is a
 *       conflict: the original receipt stands, the attempt is
 *       audited, and a human reviews. Nothing is ever auto-retried
 *       or auto-replayed.</li>
 *   <li>Not-closed findings are audited but never consume the slot,
 *       so a later genuine closure can still receipt. The audit is
 *       bounded and never evicted; when it is full, new verifications
 *       fail closed ({@code AUDIT_FULL_FAIL_CLOSED}) rather than
 *       claim a closure nobody recorded.</li>
 *   <li>Every audit entry hash-chains to its predecessor
 *       ({@link #verifyChain}). {@link #restore} additionally
 *       re-validates the semantics derivable from the audit (a hash
 *       chain is not a MAC: a forged entry can carry a correct
 *       hash), and {@code OperatorReviewApplicationLedgerStore} is
 *       the file-persistence adapter over this core.</li>
 *   <li>Verification predating the approval, a backwards ledger
 *       clock, a step/observation mismatch, or a state label that is
 *       not a clean single-line token fail closed by throwing,
 *       before anything is appended.</li>
 * </ul>
 *
 * <p>Pure Java, no Bukkit/Paper types, no 5 Sleeves coupling. The
 * ledger records that a decided outcome closed; it applies, retries
 * and replays nothing itself. Trading stays disabled for public use
 * until full-tree acceptance.
 */
public final class OperatorReviewApplicationLedger {

    /** What recording one verification did. */
    public enum Status {
        RECEIPT_RECORDED,
        ALREADY_RECORDED_IDEMPOTENT,
        NOT_CLOSED_HUMAN_REVIEW,
        CONFLICTING_VERIFICATION_FAIL_CLOSED,
        AUDIT_FULL_FAIL_CLOSED
    }

    public static final int DEFAULT_MAX_AUDIT_ENTRIES = 10_000;
    public static final int MAX_AUDIT_ENTRIES = 100_000;
    static final String GENESIS_HASH = "0".repeat(64);

    /**
     * One audited verification. {@code closedState} is the observed
     * current state ({@code null} when the record was gone); only a
     * {@code RECEIPT_RECORDED} entry is a terminal receipt.
     */
    public record AuditEntry(long seq, Source source, UUID id,
                             ProposalKind kind, String expectedState,
                             String closedState, long approvedAtMillis,
                             long observedAtMillis, Status status,
                             Finding finding, String code, long atMillis,
                             String prevHash, String hash) {
        public AuditEntry {
            Objects.requireNonNull(source, "source");
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(kind, "kind");
            Objects.requireNonNull(expectedState, "expectedState");
            Objects.requireNonNull(status, "status");
            Objects.requireNonNull(finding, "finding");
            Objects.requireNonNull(code, "code");
            Objects.requireNonNull(prevHash, "prevHash");
            Objects.requireNonNull(hash, "hash");
            if (seq < 1L || approvedAtMillis < 0L
                    || observedAtMillis < 0L || atMillis < 0L) {
                throw new IllegalArgumentException(
                        "seq/times out of bounds");
            }
        }

        String canonical() {
            // Length-prefixed states: a state label can never blur
            // into the next field, and absent closed state is -1.
            return seq + "|" + source + "|" + id + "|" + kind + "|"
                    + expectedState.length() + ":" + expectedState + "|"
                    + (closedState == null
                            ? "-1:" : closedState.length() + ":"
                                    + closedState)
                    + "|" + approvedAtMillis + "|" + observedAtMillis
                    + "|" + status + "|" + finding + "|" + code + "|"
                    + atMillis + "|" + prevHash;
        }
    }

    /** Recording outcome; never a retry or replay instruction. */
    public record Outcome(Status status, Finding finding,
                          AuditEntry receipt,
                          boolean requiresHumanReview,
                          boolean mayAutoReplay, boolean mayAutoRetry) {
        public Outcome {
            Objects.requireNonNull(status, "status");
            Objects.requireNonNull(finding, "finding");
            boolean closedReceipt = status == Status.RECEIPT_RECORDED
                    || status == Status.ALREADY_RECORDED_IDEMPOTENT;
            if (closedReceipt && (finding != Finding.CLOSED_CONFIRMED
                    || receipt == null
                    || receipt.status() != Status.RECEIPT_RECORDED
                    || requiresHumanReview)) {
                throw new IllegalArgumentException(
                        "a recorded receipt needs a confirmed closure,"
                                + " the terminal entry, and no human"
                                + " review");
            }
            if (status == Status.NOT_CLOSED_HUMAN_REVIEW
                    && (finding == Finding.CLOSED_CONFIRMED
                            || receipt != null
                            || !requiresHumanReview)) {
                throw new IllegalArgumentException(
                        "not-closed stays with a human and receipts"
                                + " nothing");
            }
            if (status == Status.CONFLICTING_VERIFICATION_FAIL_CLOSED
                    && (receipt == null
                            || receipt.status()
                                    != Status.RECEIPT_RECORDED
                            || !requiresHumanReview)) {
                throw new IllegalArgumentException(
                        "a conflict keeps the original receipt standing"
                                + " and needs a human");
            }
            if (status == Status.AUDIT_FULL_FAIL_CLOSED
                    && (receipt != null || !requiresHumanReview)) {
                throw new IllegalArgumentException(
                        "audit-full records nothing and needs a human");
            }
            if (mayAutoReplay || mayAutoRetry) {
                throw new IllegalArgumentException(
                        "application ledger never auto-replays or"
                                + " auto-retries ambiguous hand-offs");
            }
        }
    }

    private final int maxAuditEntries;
    private final List<AuditEntry> audit = new ArrayList<>();
    private final Map<String, AuditEntry> receiptByKey = new HashMap<>();

    public OperatorReviewApplicationLedger() {
        this(DEFAULT_MAX_AUDIT_ENTRIES);
    }

    public OperatorReviewApplicationLedger(int maxAuditEntries) {
        if (maxAuditEntries < 1 || maxAuditEntries > MAX_AUDIT_ENTRIES) {
            throw new IllegalArgumentException(
                    "maxAuditEntries out of bounds: " + maxAuditEntries);
        }
        this.maxAuditEntries = maxAuditEntries;
    }

    /**
     * Verify {@code step} against {@code observation} and record the
     * result exactly once. Inconsistent input (mismatched entry,
     * verification before approval, future-dated observation,
     * backwards ledger clock, unclean state label) throws before
     * anything is appended.
     */
    public synchronized Outcome recordVerification(Step step,
                                                   Observation observation,
                                                   long nowMillis) {
        Objects.requireNonNull(step, "step");
        Objects.requireNonNull(observation, "observation");
        if (nowMillis < 0L) {
            throw new IllegalArgumentException("now must be >= 0");
        }
        if (step.source() != observation.source()
                || !step.id().equals(observation.id())) {
            throw new IllegalArgumentException(
                    "observation does not match the plan step");
        }
        if (observation.observedAtMillis() < step.approvedAtMillis()) {
            throw new IllegalArgumentException(
                    "verification predates the approval it verifies");
        }
        if (!audit.isEmpty()
                && nowMillis < audit.get(audit.size() - 1).atMillis()) {
            throw new IllegalArgumentException(
                    "ledger clock went backwards; refusing to append");
        }
        requireCleanState(step.expectedState(), "expectedState");
        if (observation.currentState() != null) {
            requireCleanState(observation.currentState(), "closedState");
        }
        // Single source of truth for the finding (slice 17 rules,
        // including the future-dated observation check).
        Finding finding = OperatorReviewApplicationVerification.verify(
                new Plan(List.of(step), List.of(), 0, 0, false, false),
                List.of(observation), nowMillis)
                .outcomes().get(0).finding();

        AuditEntry receipt = receiptByKey.get(key(step.source(), step.id()));
        if (receipt != null) {
            boolean exactRetry = finding == Finding.CLOSED_CONFIRMED
                    && step.kind() == receipt.kind()
                    && step.expectedState().equals(receipt.expectedState())
                    && step.approvedAtMillis() == receipt.approvedAtMillis()
                    && Objects.equals(observation.currentState(),
                            receipt.closedState());
            if (exactRetry) {
                return new Outcome(Status.ALREADY_RECORDED_IDEMPOTENT,
                        finding, receipt, false, false, false);
            }
            append(step, observation, finding,
                    Status.CONFLICTING_VERIFICATION_FAIL_CLOSED,
                    "conflicting-verification-original-stands", nowMillis);
            return new Outcome(
                    Status.CONFLICTING_VERIFICATION_FAIL_CLOSED, finding,
                    receipt, true, false, false);
        }
        if (audit.size() >= maxAuditEntries) {
            // No audit room means no receipt: an unrecorded closure
            // must never be reported as closed.
            return new Outcome(Status.AUDIT_FULL_FAIL_CLOSED, finding,
                    null, true, false, false);
        }
        if (finding == Finding.CLOSED_CONFIRMED) {
            AuditEntry recorded = append(step, observation, finding,
                    Status.RECEIPT_RECORDED, "closed-confirmed-receipt",
                    nowMillis);
            receiptByKey.put(key(step.source(), step.id()), recorded);
            return new Outcome(Status.RECEIPT_RECORDED, finding, recorded,
                    false, false, false);
        }
        append(step, observation, finding,
                Status.NOT_CLOSED_HUMAN_REVIEW,
                "not-closed-human-review", nowMillis);
        return new Outcome(Status.NOT_CLOSED_HUMAN_REVIEW, finding, null,
                true, false, false);
    }

    public synchronized List<AuditEntry> audit() {
        return List.copyOf(audit);
    }

    public int maxAuditEntries() {
        return maxAuditEntries;
    }

    /** The terminal receipt for an entry, if its closure confirmed. */
    public synchronized Optional<AuditEntry> receipt(Source source, UUID id) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(id, "id");
        return Optional.ofNullable(receiptByKey.get(key(source, id)));
    }

    /**
     * Rebuild a ledger from persisted audit entries, failing closed
     * on anything {@link #recordVerification} could not have
     * produced: broken hash chain, malformed fields, a receipt
     * without a confirmed closure, a second receipt (or any
     * non-conflict entry) after an entry receipted, a conflict with
     * no prior receipt or disguised exact retry, backwards times,
     * or the never-audited idempotent/audit-full outcomes.
     */
    static OperatorReviewApplicationLedger restore(
            List<AuditEntry> persisted, int maxAuditEntries) {
        Objects.requireNonNull(persisted, "persisted");
        OperatorReviewApplicationLedger ledger =
                new OperatorReviewApplicationLedger(maxAuditEntries);
        if (persisted.size() > maxAuditEntries) {
            throw new IllegalArgumentException(
                    "persisted audit exceeds cap: " + persisted.size());
        }
        if (!verifyChain(persisted)) {
            throw new IllegalArgumentException(
                    "audit hash chain failed verification");
        }
        long previousAt = -1L;
        for (AuditEntry entry : persisted) {
            validateRestored(entry, ledger.receiptByKey, previousAt);
            previousAt = entry.atMillis();
            ledger.audit.add(entry);
            if (entry.status() == Status.RECEIPT_RECORDED) {
                ledger.receiptByKey.put(key(entry.source(), entry.id()),
                        entry);
            }
        }
        return ledger;
    }

    /** Field-shape validation shared by {@link #restore} and the codec. */
    static void validateFields(AuditEntry entry) {
        Objects.requireNonNull(entry, "entry");
        requireCleanState(entry.expectedState(), "expectedState");
        if (entry.closedState() != null) {
            requireCleanState(entry.closedState(), "closedState");
        }
        if (entry.kind() != ProposalKind.CONFIRM_APPLIED_FROM_EVIDENCE
                && entry.kind()
                        != ProposalKind.RETURN_TO_OWNER_FROM_EVIDENCE) {
            throw new IllegalArgumentException(
                    "only evidence-based resolutions become steps: "
                            + entry.kind());
        }
        String expectedCode = switch (entry.status()) {
            case RECEIPT_RECORDED -> "closed-confirmed-receipt";
            case NOT_CLOSED_HUMAN_REVIEW -> "not-closed-human-review";
            case CONFLICTING_VERIFICATION_FAIL_CLOSED ->
                    "conflicting-verification-original-stands";
            case ALREADY_RECORDED_IDEMPOTENT, AUDIT_FULL_FAIL_CLOSED ->
                    throw new IllegalArgumentException(
                            "idempotent/audit-full outcome is never audited");
        };
        if (!expectedCode.equals(entry.code())) {
            throw new IllegalArgumentException(
                    "status/code mismatch: " + entry.status() + "/"
                            + entry.code());
        }
        if (!isSha256Hex(entry.prevHash()) || !isSha256Hex(entry.hash())) {
            throw new IllegalArgumentException(
                    "hashes must be lowercase SHA-256 hex");
        }
    }

    private static void validateRestored(
            AuditEntry entry, Map<String, AuditEntry> receiptByKey,
            long previousAtMillis) {
        validateFields(entry);
        if (entry.atMillis() < previousAtMillis) {
            throw new IllegalArgumentException(
                    "audit times go backwards");
        }
        if (entry.observedAtMillis() < entry.approvedAtMillis()
                || entry.observedAtMillis() > entry.atMillis()
                        + OperatorReviewApplicationVerification
                                .MAX_CLOCK_SKEW_MILLIS) {
            throw new IllegalArgumentException(
                    "verification time is untrustworthy");
        }
        validateFindingShape(entry);
        AuditEntry receipt = receiptByKey.get(key(entry.source(), entry.id()));
        switch (entry.status()) {
            case RECEIPT_RECORDED -> {
                if (receipt != null) {
                    throw new IllegalArgumentException(
                            "second receipt for one entry");
                }
                if (entry.finding() != Finding.CLOSED_CONFIRMED) {
                    throw new IllegalArgumentException(
                            "receipt without a confirmed closure");
                }
            }
            case NOT_CLOSED_HUMAN_REVIEW -> {
                if (receipt != null) {
                    throw new IllegalArgumentException(
                            "non-conflict audit entry after receipt");
                }
                if (entry.finding() == Finding.CLOSED_CONFIRMED) {
                    throw new IllegalArgumentException(
                            "confirmed closure audited as not-closed");
                }
            }
            case CONFLICTING_VERIFICATION_FAIL_CLOSED -> {
                if (receipt == null) {
                    throw new IllegalArgumentException(
                            "conflicting verification with no prior receipt");
                }
                boolean exactRetry =
                        entry.finding() == Finding.CLOSED_CONFIRMED
                                && entry.kind() == receipt.kind()
                                && entry.expectedState()
                                        .equals(receipt.expectedState())
                                && entry.approvedAtMillis()
                                        == receipt.approvedAtMillis()
                                && Objects.equals(entry.closedState(),
                                        receipt.closedState());
                if (exactRetry) {
                    throw new IllegalArgumentException(
                            "exact retry is idempotent and never audited");
                }
            }
            case ALREADY_RECORDED_IDEMPOTENT, AUDIT_FULL_FAIL_CLOSED ->
                    throw new IllegalArgumentException(
                            "idempotent/audit-full outcome is never audited");
        }
    }

    /** Closed-state shape each finding could actually have produced. */
    private static void validateFindingShape(AuditEntry entry) {
        String closed = entry.closedState();
        boolean ok = switch (entry.finding()) {
            case CLOSED_CONFIRMED -> closed != null
                    && !closed.equals(entry.expectedState());
            case STILL_QUEUED -> true;
            case RECORD_MISSING_UNCONFIRMED -> closed == null;
            case STATE_UNCHANGED_NOT_QUEUED ->
                    entry.expectedState().equals(closed);
            // recordVerification always has an observation.
            case NOT_OBSERVED -> false;
        };
        if (!ok) {
            throw new IllegalArgumentException(
                    "finding/closed-state shape is impossible: "
                            + entry.finding());
        }
    }

    private static void requireCleanState(String state, String field) {
        if (state.isBlank() || state.length() > 128
                || state.indexOf('|') >= 0
                || state.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException(
                    field + " is not a clean state label");
        }
    }

    private static boolean isSha256Hex(String text) {
        return text != null && text.length() == 64
                && text.chars().allMatch(c ->
                        (c >= '0' && c <= '9') || (c >= 'a' && c <= 'f'));
    }

    /** Recompute sequence, links and hashes; any tamper fails the chain. */
    public static boolean verifyChain(List<AuditEntry> entries) {
        Objects.requireNonNull(entries, "entries");
        String prev = GENESIS_HASH;
        long expectedSeq = 1L;
        for (AuditEntry entry : entries) {
            if (entry == null || entry.seq() != expectedSeq
                    || !entry.prevHash().equals(prev)
                    || !entry.hash().equals(
                            OperatorReviewResolutionLedger
                                    .sha256Hex(entry.canonical()))) {
                return false;
            }
            prev = entry.hash();
            expectedSeq++;
        }
        return true;
    }

    /** Append one entry; null only when full on the conflict path. */
    private AuditEntry append(Step step, Observation observation,
                              Finding finding, Status status, String code,
                              long nowMillis) {
        if (audit.size() >= maxAuditEntries) {
            // Only reachable for a conflict after the audit filled:
            // the original receipt still stands and the caller still
            // gets the fail-closed outcome.
            return null;
        }
        long seq = audit.size() + 1L;
        String prev = audit.isEmpty()
                ? GENESIS_HASH : audit.get(audit.size() - 1).hash();
        AuditEntry unsigned = new AuditEntry(seq, step.source(), step.id(),
                step.kind(), step.expectedState(),
                observation.currentState(), step.approvedAtMillis(),
                observation.observedAtMillis(), status, finding, code,
                nowMillis, prev, GENESIS_HASH);
        AuditEntry signed = new AuditEntry(seq, step.source(), step.id(),
                step.kind(), step.expectedState(),
                observation.currentState(), step.approvedAtMillis(),
                observation.observedAtMillis(), status, finding, code,
                nowMillis, prev,
                OperatorReviewResolutionLedger.sha256Hex(
                        unsigned.canonical()));
        audit.add(signed);
        return signed;
    }

    private static String key(Source source, UUID id) {
        return source.name() + ":" + id;
    }
}
