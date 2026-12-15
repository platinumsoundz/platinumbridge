package com.platinum.core.tombstone.capture;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Death-capture planning rules (spec: V1_EMERGENCY_RESPAWN_TOMBSTONES).
 *
 * <p>Crash-safety contract, in order: snapshot the eligible items, persist
 * the tombstone record, journal the capture intent, and only then suppress
 * the vanilla death drops. A failed save therefore leaves the vanilla drops
 * intact rather than deleting the only copy (spec safety rule 3), and the
 * same item can never exist both in the tombstone and in the drops (rule 2).
 * If no safe physical marker can be placed (lava, void, claimed area,
 * unloaded chunk: the caller must not force-load), the persisted record is
 * exposed through the recovery route instead of discarding items (rule 8).
 *
 * <p>Pure decisions only: the Paper adapter executes the steps, off the tick
 * thread where the event lifecycle permits. Standalone model, no 5 Sleeves
 * coupling.
 */
public final class DeathCaptureRules {

    public enum Decision {
        /** Persisted record plus a safe physical chest/sign marker. */
        CAPTURE_WITH_MARKER,
        /** Persisted record, no safe marker: recovery route only. */
        CAPTURE_RECOVERY_ONLY,
        /** Capture not durably persisted: vanilla drops stay untouched. */
        LEAVE_VANILLA_DROPS,
        /** Nothing eligible to capture. */
        NO_CAPTURE_EMPTY,
        /** Keep-inventory is on: items stay with the player, no tombstone. */
        NO_CAPTURE_KEEP_INVENTORY,
        /** Emergency Respawn was not confirmed: no death, no capture. */
        REJECT_UNCONFIRMED_EMERGENCY,
        /** Inputs are unusable: human review, change nothing. */
        REVIEW_REQUIRED
    }

    /** Execution steps for the Paper adapter, in mandatory order. */
    public enum Step {
        SNAPSHOT_ELIGIBLE_ITEMS,
        PERSIST_TOMBSTONE_RECORD,
        JOURNAL_CAPTURE_INTENT,
        SUPPRESS_VANILLA_DROPS,
        PLACE_PHYSICAL_MARKER,
        EXPOSE_RECOVERY_ROUTE,
        RECONCILE_ON_RESTART
    }

    /** Immutable plan: decision, ordered steps and the suppression gate. */
    public record Plan(Decision decision, List<Step> steps,
                       boolean maySuppressVanillaDrops, String reason) {
        public Plan {
            if (decision == null || steps == null || reason == null || reason.isBlank()) {
                throw new IllegalArgumentException("plan fields must be present");
            }
            steps = List.copyOf(steps);
            if (maySuppressVanillaDrops
                    && decision != Decision.CAPTURE_WITH_MARKER
                    && decision != Decision.CAPTURE_RECOVERY_ONLY) {
                throw new IllegalArgumentException(
                        "vanilla drops may only be suppressed for a persisted capture");
            }
        }
    }

    private DeathCaptureRules() { }

    /**
     * Decide one capture.
     *
     * @param recordPersisted true only when the tombstone record (identity,
     *        owner, world, coordinates, timestamp, cause, payload, schema)
     *        has been durably committed; an in-memory record is not enough
     * @param markerSafe true only when the placement planner found a loaded,
     *        border-safe, unclaimed spot with solid support and a clear
     *        chest/sign footprint near the death point
     */
    public static Plan decide(DeathCaptureRequest request, boolean recordPersisted,
                              boolean markerSafe) {
        if (request == null) {
            return new Plan(Decision.REVIEW_REQUIRED, List.of(), false,
                    "missing death capture request");
        }
        if (request.isEmergency() && !request.emergencyConfirmed()) {
            return new Plan(Decision.REJECT_UNCONFIRMED_EMERGENCY, List.of(), false,
                    "emergency respawn requires explicit confirmation; cancelling "
                            + "causes no death and no inventory change");
        }
        if (request.keepInventory()) {
            return new Plan(Decision.NO_CAPTURE_KEEP_INVENTORY, List.of(), false,
                    "keep-inventory is on; the global rule is never changed as a side effect");
        }
        if (request.eligibleStacks() == 0) {
            return new Plan(Decision.NO_CAPTURE_EMPTY, List.of(), false,
                    "no eligible items to capture");
        }
        if (!recordPersisted) {
            return new Plan(Decision.LEAVE_VANILLA_DROPS,
                    List.of(Step.SNAPSHOT_ELIGIBLE_ITEMS, Step.PERSIST_TOMBSTONE_RECORD),
                    false,
                    "tombstone record not durably persisted; vanilla drops remain "
                            + "the only copy and must stay intact");
        }
        if (markerSafe) {
            return new Plan(Decision.CAPTURE_WITH_MARKER,
                    List.of(Step.SNAPSHOT_ELIGIBLE_ITEMS, Step.PERSIST_TOMBSTONE_RECORD,
                            Step.JOURNAL_CAPTURE_INTENT, Step.SUPPRESS_VANILLA_DROPS,
                            Step.PLACE_PHYSICAL_MARKER, Step.RECONCILE_ON_RESTART),
                    true, "record persisted and a safe marker location is available");
        }
        return new Plan(Decision.CAPTURE_RECOVERY_ONLY,
                List.of(Step.SNAPSHOT_ELIGIBLE_ITEMS, Step.PERSIST_TOMBSTONE_RECORD,
                        Step.JOURNAL_CAPTURE_INTENT, Step.SUPPRESS_VANILLA_DROPS,
                        Step.EXPOSE_RECOVERY_ROUTE, Step.RECONCILE_ON_RESTART),
                true,
                "record persisted but no safe marker location; items are retained "
                        + "in durable recovery storage, never discarded");
    }

    /**
     * The single gate the death listener must check before clearing drops:
     * suppression is allowed only for a capture decision whose record is
     * already persisted. Anything else leaves vanilla behaviour untouched.
     */
    public static boolean maySuppressVanillaDrops(Plan plan, boolean recordPersisted) {
        return plan != null && recordPersisted && plan.maySuppressVanillaDrops();
    }

    /**
     * Validate an executed/planned step sequence: snapshot first, persist and
     * journal before suppression, marker/recovery only after suppression, no
     * duplicates, restart reconciliation last. Empty sequences are valid
     * (no-capture decisions).
     */
    public static boolean isStepOrderValid(List<Step> steps) {
        if (steps == null) {
            return false;
        }
        Set<Step> seen = new HashSet<>();
        for (Step step : steps) {
            if (step == null || !seen.add(step)) {
                return false;
            }
        }
        if (!steps.isEmpty() && steps.get(0) != Step.SNAPSHOT_ELIGIBLE_ITEMS) {
            return false;
        }
        int suppress = steps.indexOf(Step.SUPPRESS_VANILLA_DROPS);
        if (suppress >= 0) {
            if (!seen.contains(Step.PERSIST_TOMBSTONE_RECORD)
                    || !seen.contains(Step.JOURNAL_CAPTURE_INTENT)
                    || steps.indexOf(Step.PERSIST_TOMBSTONE_RECORD) > suppress
                    || steps.indexOf(Step.JOURNAL_CAPTURE_INTENT) > suppress) {
                return false;
            }
        }
        for (Step after : List.of(Step.PLACE_PHYSICAL_MARKER, Step.EXPOSE_RECOVERY_ROUTE)) {
            int at = steps.indexOf(after);
            if (at >= 0 && (suppress < 0 || at < suppress)) {
                return false;
            }
        }
        int reconcile = steps.indexOf(Step.RECONCILE_ON_RESTART);
        return reconcile < 0 || reconcile == steps.size() - 1;
    }
}
