package com.platinum.core.review;

import com.platinum.core.review.OperatorReviewQueue.Entry;
import com.platinum.core.review.OperatorReviewQueue.Queue;
import com.platinum.core.review.OperatorReviewQueue.Source;
import com.platinum.core.review.OperatorReviewResolution.ProposalKind;
import com.platinum.core.review.OperatorReviewResolutionLedger.AuditEntry;
import com.platinum.core.tombstone.recovery.RecoveryDeliveryCoordinator;
import com.platinum.core.tombstone.recovery.RecoveryJournalStore;
import com.platinum.core.tombstone.recovery.RecoveryMailboxReceipt;
import com.platinum.core.tombstone.recovery.RecoveryReceiptStore;
import com.platinum.core.trade.escrow.TradeEscrowCoordinator;
import com.platinum.core.trade.escrow.TradeEscrowJournalStore;
import com.platinum.core.trade.escrow.TradeEscrowRecord;
import com.platinum.core.trade.escrow.TradeEscrowRules;
import com.platinum.core.trade.escrow.TradeEscrowStore;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * One startup reconciliation pass over every ambiguous-outcome store, in a
 * fixed order, so a restart produces a single operator report instead of
 * three subsystems each quietly doing their own thing:
 *
 * <ol>
 *   <li>tombstone recovery journal vs receipt store (deterministic crash
 *       repairs only, via {@link RecoveryDeliveryCoordinator});</li>
 *   <li>trade escrow journal vs record store (one-step catch-ups and
 *       REVIEW_REQUIRED flagging only, via {@link TradeEscrowCoordinator});
 *       OPEN escrows are reported for return to owners, never
 *       auto-committed;</li>
 *   <li>the operator review queue rebuilt from the reconciled snapshots;</li>
 *   <li>cross-check against the persisted resolution ledger: a queue entry
 *       with an approved terminal resolution is a pending coordinator
 *       application (the human already decided; the owning coordinator
 *       must record that outcome, never replay the hand-off), a terminal
 *       resolution whose record has left the queue is closed, a terminal
 *       resolution with no matching record at all is orphaned and must
 *       never be applied blindly, and a resolution recorded against a
 *       state the record no longer shows is stale.</li>
 * </ol>
 *
 * <p>This class delivers, returns and replays nothing itself:
 * {@code mayAutoReplay} is enforced false in the report. It also makes no
 * server-open policy decision; {@code requiresOperatorAttention} tells the
 * caller an operator must look before trusting the affected systems. If a
 * sub-reconciliation throws, the pass aborts (fail-fast): repairs already
 * persisted by that subsystem are idempotent, so re-running after fixing
 * the cause is safe, and nothing later in the order has run.
 *
 * <p>Pure Java over the file stores; no Bukkit/Paper types and no 5 Sleeves coupling. Callers must keep file I/O off the server tick
 * thread. Trading stays disabled for public use until full-tree
 * acceptance.
 */
public final class OperatorStartupReconciliation {

    /** An approved resolution the owning coordinator still must record. */
    public record PendingApplication(Source source, UUID id, ProposalKind kind,
                                     String expectedState, long approvedAtMillis) {
        public PendingApplication {
            Objects.requireNonNull(source, "source");
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(kind, "kind");
            Objects.requireNonNull(expectedState, "expectedState");
            if (kind == ProposalKind.REPLAY_HANDOFF
                    || kind == ProposalKind.KEEP_IN_REVIEW
                    || kind == ProposalKind.ESCALATE) {
                throw new IllegalArgumentException(
                        "only evidence-based resolutions are pending applications: " + kind);
            }
        }
    }

    public record Report(
            int recoveryRepaired,
            List<RecoveryJournalStore.Divergence> recoveryRemaining,
            Map<UUID, TradeEscrowRules.RecoveryAction> escrowActions,
            List<TradeEscrowJournalStore.Divergence> escrowDivergences,
            Queue queue,
            List<Entry> awaitingHuman,
            List<PendingApplication> pendingApplications,
            List<PendingApplication> staleResolutions,
            List<PendingApplication> orphanedResolutions,
            int closedResolutions,
            boolean requiresOperatorAttention,
            boolean mayAutoReplay) {
        public Report {
            recoveryRemaining = List.copyOf(recoveryRemaining);
            escrowActions = Map.copyOf(escrowActions);
            escrowDivergences = List.copyOf(escrowDivergences);
            Objects.requireNonNull(queue, "queue");
            awaitingHuman = List.copyOf(awaitingHuman);
            pendingApplications = List.copyOf(pendingApplications);
            staleResolutions = List.copyOf(staleResolutions);
            orphanedResolutions = List.copyOf(orphanedResolutions);
            if (mayAutoReplay) {
                throw new IllegalArgumentException(
                        "startup reconciliation never auto-replays ambiguous hand-offs");
            }
            boolean attention = !recoveryRemaining.isEmpty()
                    || !escrowDivergences.isEmpty()
                    || !queue.isEmpty()
                    || !pendingApplications.isEmpty()
                    || !staleResolutions.isEmpty()
                    || !orphanedResolutions.isEmpty()
                    || escrowActions.containsValue(
                            TradeEscrowRules.RecoveryAction.REVIEW_REQUIRED)
                    || escrowActions.containsValue(
                            TradeEscrowRules.RecoveryAction.RETURN_ESCROW_TO_OWNERS);
            if (requiresOperatorAttention != attention) {
                throw new IllegalArgumentException(
                        "requiresOperatorAttention must match the report contents");
            }
        }
    }

    private final RecoveryDeliveryCoordinator recovery;
    private final RecoveryReceiptStore receiptStore;
    private final TradeEscrowCoordinator escrow;
    private final TradeEscrowStore escrowStore;
    private final OperatorReviewResolutionLedgerStore ledgerStore;

    public OperatorStartupReconciliation(RecoveryDeliveryCoordinator recovery,
                                         RecoveryReceiptStore receiptStore,
                                         TradeEscrowCoordinator escrow,
                                         TradeEscrowStore escrowStore,
                                         OperatorReviewResolutionLedgerStore ledgerStore) {
        this.recovery = Objects.requireNonNull(recovery, "recovery");
        this.receiptStore = Objects.requireNonNull(receiptStore, "receiptStore");
        this.escrow = Objects.requireNonNull(escrow, "escrow");
        this.escrowStore = Objects.requireNonNull(escrowStore, "escrowStore");
        this.ledgerStore = Objects.requireNonNull(ledgerStore, "ledgerStore");
    }

    public synchronized Report reconcileOnStartup(long nowMillis) throws IOException {
        if (nowMillis < 0L) {
            throw new IllegalArgumentException("nowMillis must be >= 0");
        }
        // Fixed order, fail-fast: recovery, then escrow, then classify.
        RecoveryDeliveryCoordinator.JournalReconciliation recoveryResult =
                recovery.reconcileJournal(nowMillis);
        TradeEscrowCoordinator.StartupReport escrowResult =
                escrow.reconcileOnStartup(nowMillis);

        List<RecoveryMailboxReceipt> receipts = receiptStore.receipts();
        List<TradeEscrowRecord> escrows = escrowStore.records();
        Queue queue = OperatorReviewQueue.build(receipts, escrows, nowMillis);

        Map<String, Entry> queuedByKey = new HashMap<>();
        for (Entry entry : queue.entries()) {
            queuedByKey.put(key(entry.source(), entry.id()), entry);
        }
        Set<String> presentKeys = new HashSet<>();
        for (RecoveryMailboxReceipt receipt : receipts) {
            presentKeys.add(key(Source.TOMBSTONE_RECOVERY, receipt.operationId()));
        }
        for (TradeEscrowRecord record : escrows) {
            presentKeys.add(key(Source.TRADE_ESCROW, record.tradeId()));
        }

        List<PendingApplication> pending = new ArrayList<>();
        List<PendingApplication> stale = new ArrayList<>();
        List<PendingApplication> orphaned = new ArrayList<>();
        int closed = 0;
        Set<String> resolvedKeys = new HashSet<>();
        for (AuditEntry audit : ledgerStore.audit()) {
            if (audit.status()
                    != OperatorReviewResolution.Status.APPROVED_FOR_COORDINATOR) {
                continue; // only terminal approvals can be pending/orphaned
            }
            String key = key(audit.source(), audit.id());
            if (!resolvedKeys.add(key)) {
                continue; // ledger guarantees one terminal; defensive only
            }
            PendingApplication application = new PendingApplication(
                    audit.source(), audit.id(), audit.kind(),
                    audit.expectedState(), audit.atMillis());
            Entry queued = queuedByKey.get(key);
            if (queued == null) {
                if (presentKeys.contains(key)) {
                    closed++; // record left the queue: outcome was recorded
                } else {
                    orphaned.add(application); // never apply blindly
                }
            } else if (queued.state().equals(audit.expectedState())) {
                pending.add(application);
            } else {
                stale.add(application); // record moved since the decision
            }
        }

        List<Entry> awaiting = new ArrayList<>();
        for (Entry entry : queue.entries()) {
            if (!resolvedKeys.contains(key(entry.source(), entry.id()))) {
                awaiting.add(entry);
            }
        }
        Comparator<PendingApplication> order = Comparator
                .comparing(PendingApplication::source)
                .thenComparing(PendingApplication::id);
        pending.sort(order);
        stale.sort(order);
        orphaned.sort(order);

        boolean attention = !recoveryResult.remaining().isEmpty()
                || !escrowResult.divergences().isEmpty()
                || !queue.isEmpty()
                || !pending.isEmpty() || !stale.isEmpty() || !orphaned.isEmpty()
                || escrowResult.actions().containsValue(
                        TradeEscrowRules.RecoveryAction.REVIEW_REQUIRED)
                || escrowResult.actions().containsValue(
                        TradeEscrowRules.RecoveryAction.RETURN_ESCROW_TO_OWNERS);
        return new Report(recoveryResult.repaired(), recoveryResult.remaining(),
                escrowResult.actions(), escrowResult.divergences(), queue,
                awaiting, pending, stale, orphaned, closed, attention, false);
    }

    private static String key(Source source, UUID id) {
        return source.name() + ":" + id;
    }
}
