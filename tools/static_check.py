#!/usr/bin/env python3
"""Static checks for the local PlatinumBridge copy (no JDK required).

This is NOT a build: it cannot compile Java or run JUnit. It verifies the
invariants that previously drifted between docs, build files and source:
JAR name agreement, accepted branches, no 5 Sleeves coupling in the new
recovery-mailbox package, balanced braces / package-path agreement for the
new sources, and that the local source tree's completeness is reported
honestly (the local copy is a partial download).
"""
import pathlib
import re
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
failures = []
notes = []


def check(label, ok, detail=""):
    print(("ok  - " if ok else "FAIL- ") + label + (f" ({detail})" if detail else ""))
    if not ok:
        failures.append(label)


build_gradle = (ROOT / "build.gradle").read_text()
build_sh = (ROOT / "build.sh").read_text()
check("Gradle archiveBaseName is PlatinumBridge",
      "archiveBaseName.set('PlatinumBridge')" in build_gradle)
check("build.sh expects PlatinumBridge-0.1.0-test.jar",
      'JAR_NAME="PlatinumBridge-0.1.0-test.jar"' in build_sh)
check("build.sh accepts master and feature/standalone-core",
      'BRANCHES="master feature/standalone-core"' in build_sh)
check("Java toolchain target is 25", "JavaLanguageVersion.of(25)" in build_gradle)

new_sources = sorted((ROOT / "src/main/java/com/platinum/core/tombstone/recovery").glob("*.java")) \
    + sorted((ROOT / "src/test/java/com/platinum/core/tombstone/recovery").glob("*.java"))
check("recovery-mailbox sources present", len(new_sources) == 15, f"{len(new_sources)} files")
for path in new_sources:
    text = path.read_text()
    rel = path.relative_to(ROOT)
    pkg = re.search(r"^package\s+([\w.]+);", text, re.M)
    # src/main/java/com/platinum/... -> com.platinum... ; src/test/java/... likewise
    expected = ".".join(rel.parts[3:-1])
    check(f"{rel.name}: package matches path", bool(pkg) and pkg.group(1) == expected,
          pkg.group(1) if pkg else "no package")
    check(f"{rel.name}: braces balanced", text.count("{") == text.count("}"))
    check(f"{rel.name}: no Bukkit/Paper coupling in model",
          "org.bukkit" not in text and "io.papermc" not in text)
    check(f"{rel.name}: no 5 Sleeves coupling",
          not re.search(r"sleeve", text, re.I) or "no 5 Sleeves" in text)

# 2026-12-15 slices: death capture/transfer, trade escrow, living
# population feasibility, V2-01B reconciliation prep. Same invariants as the
# recovery package: pure Java, package/path agreement, no Sleeves coupling.
slice_packages = {
    "tombstone/capture": 4,
    "trade/escrow": 12,
    "population": 4,
    "reconciliation": 4,
    "review": 39,
    "ui": 2,
}
for package, expected_count in slice_packages.items():
    main_dir = ROOT / "src/main/java/com/platinum/core" / package
    test_dir = ROOT / "src/test/java/com/platinum/core" / package
    slice_sources = sorted(main_dir.glob("*.java")) + sorted(test_dir.glob("*.java"))
    check(f"{package} sources present", len(slice_sources) == expected_count,
          f"{len(slice_sources)} files")
    for path in slice_sources:
        text = path.read_text()
        rel = path.relative_to(ROOT)
        pkg = re.search(r"^package\s+([\w.]+);", text, re.M)
        expected = ".".join(rel.parts[3:-1])
        check(f"{rel.name}: package matches path",
              bool(pkg) and pkg.group(1) == expected,
              pkg.group(1) if pkg else "no package")
        check(f"{rel.name}: braces balanced", text.count("{") == text.count("}"))
        check(f"{rel.name}: no Bukkit/Paper coupling in model",
              "org.bukkit" not in text and "io.papermc" not in text)
        check(f"{rel.name}: no 5 Sleeves coupling",
              not re.search(r"sleeve", text, re.I) or "no 5 Sleeves" in text)


for label, token in [
    ("universal menu converges on Nether Star GUI owner",
     'EXISTING_MENU_OWNER = "Nether Star GUI"'
     in (ROOT / "src/main/java/com/platinum/core/ui/UniversalMenuRules.java").read_text()),
    ("universal menu descriptor executes nothing",
     "descriptor executes nothing"
     in (ROOT / "src/main/java/com/platinum/core/ui/UniversalMenuRules.java").read_text()),
    ("universal menu touch floor is 44px",
     "MIN_TOUCH_TARGET_PX = 44"
     in (ROOT / "src/main/java/com/platinum/core/ui/UniversalMenuRules.java").read_text()),
]:
    check(label, token)


def slice_text(package, name):
    return (ROOT / "src/main/java/com/platinum/core" / package / name).read_text()


for label, token in [
    ("death capture leaves vanilla drops on failed save",
     "LEAVE_VANILLA_DROPS" in slice_text("tombstone/capture", "DeathCaptureRules.java")),
    ("death capture suppression gated on persistence",
     "maySuppressVanillaDrops(Plan plan, boolean recordPersisted)"
     in slice_text("tombstone/capture", "DeathCaptureRules.java")),
    ("transfer respects owner protection window",
     "TombstoneAccessRules.mayAccess"
     in slice_text("tombstone/capture", "TombstoneTransferRules.java")),
    ("transfer retrieved marking needs confirmed delivery",
     "mayMarkTombstoneRetrieved"
     in slice_text("tombstone/capture", "TombstoneTransferRules.java")),
    ("trade escrow rejects currency offers",
     "currencyMinorUnits != 0L" in slice_text("trade/escrow", "TradeEscrowRecord.java")),
    ("trade escrow ambiguous crash goes to review",
     "RecoveryAction.REVIEW_REQUIRED" in slice_text("trade/escrow", "TradeEscrowRules.java")),
    ("trade escrow journal requires both confirmations",
     "state.confirmed.size() != 2" in slice_text("trade/escrow", "TradeEscrowJournal.java")),
    ("trade escrow store persists before reporting with rollback",
     "records.remove(presented.tradeId())" in slice_text("trade/escrow", "TradeEscrowStore.java")
     and '".bak"' in slice_text("trade/escrow", "TradeEscrowStore.java")),
    ("trade escrow store terminal records immutable",
     "stored.isTerminal()" in slice_text("trade/escrow", "TradeEscrowStore.java")),
    ("trade escrow store reconcile flags ambiguous for review",
     "reconcileAll" in slice_text("trade/escrow", "TradeEscrowStore.java")
     and "flagForReview" in slice_text("trade/escrow", "TradeEscrowStore.java")),
    ("trade escrow codec is PB-TESC/1",
     '"PB-TESC/1"' in slice_text("trade/escrow", "TradeEscrowCodec.java")),
    ("trade escrow journal store is PB-TESC-JRNL/1 with backup recovery",
     '"PB-TESC-JRNL/1"' in slice_text("trade/escrow", "TradeEscrowJournalStore.java")
     and '".bak"' in slice_text("trade/escrow", "TradeEscrowJournalStore.java")),
    ("trade escrow journal store appends before reporting with rollback",
     "TradeEscrowJournal.restore(before)" in slice_text("trade/escrow", "TradeEscrowJournalStore.java")),
    ("trade escrow journal store reconciles read-only vs record store",
     "reconcileWith(TradeEscrowStore recordStore)" in slice_text("trade/escrow", "TradeEscrowJournalStore.java")
     and "MISSING_RECORD" in slice_text("trade/escrow", "TradeEscrowJournalStore.java")),
    ("trade escrow coordinator journals before record projection",
     "ensureJournalled(tradeId, TradeEscrowJournal.Phase.COMMIT_INTENT"
     in slice_text("trade/escrow", "TradeEscrowCoordinator.java")
     and "mayRemoveFromInventory" in slice_text("trade/escrow", "TradeEscrowCoordinator.java")),
    ("trade escrow coordinator startup never replays ambiguous intent",
     "reconcileOnStartup" in slice_text("trade/escrow", "TradeEscrowCoordinator.java")
     and "REVIEW_REQUIRED" in slice_text("trade/escrow", "TradeEscrowCoordinator.java")),
    ("population hostile group / solo rules enforced",
     "hostile NPCs roam in groups" in slice_text("population", "PopulationNpc.java")),
    ("population packet illusion rejected",
     "PACKET_ONLY_ILLUSION" in slice_text("population", "PopulationFeasibility.java")
     and "Verdict.REJECTED" in slice_text("population", "PopulationFeasibility.java")),
    ("companion defeat is recoverable",
     "companionDefeated" in slice_text("population", "PopulationRules.java")),
    ("reconciliation downgrades inflated claims",
     "effectiveLevel" in slice_text("reconciliation", "ReconciliationRules.java")),
    ("reconciliation exit gates V2-02C2",
     "mayStartV202C2" in slice_text("reconciliation", "ReconciliationRules.java")),
    ("operator review queue is human-review-only and bounded",
     "HUMAN_REVIEW_ONLY" in slice_text("review", "OperatorReviewQueue.java")
     and "MAX_ENTRIES = 200" in slice_text("review", "OperatorReviewQueue.java")
     and "overflowCount" in slice_text("review", "OperatorReviewQueue.java")),
    ("operator review resolution never auto-replays ambiguous hand-offs",
     "never-auto-replay-ambiguous" in slice_text("review", "OperatorReviewResolution.java")
     and "ambiguous hand-offs are never auto-replayed"
     in slice_text("review", "OperatorReviewResolution.java")),
    ("operator review resolution requires four eyes + evidence for ambiguous",
     "four-eyes-required" in slice_text("review", "OperatorReviewResolution.java")
     and "evidence-required" in slice_text("review", "OperatorReviewResolution.java")
     and "severity-not-resolvable-by-evidence"
     in slice_text("review", "OperatorReviewResolution.java")),
    ("operator review ledger is exactly-once with chained audit, fail-closed when full",
     "ALREADY_RESOLVED_IDEMPOTENT" in slice_text("review", "OperatorReviewResolutionLedger.java")
     and "conflicting-resolution-original-stands"
     in slice_text("review", "OperatorReviewResolutionLedger.java")
     and "audit-full-fail-closed" in slice_text("review", "OperatorReviewResolutionLedger.java")
     and "verifyChain" in slice_text("review", "OperatorReviewResolutionLedger.java")),
    ("operator review ledger restore re-validates semantics, not just hashes",
     "static OperatorReviewResolutionLedger restore("
     in slice_text("review", "OperatorReviewResolutionLedger.java")
     and "REPLAY_HANDOFF is never approved"
     in slice_text("review", "OperatorReviewResolutionLedger.java")
     and "non-conflict audit entry after terminal resolution"
     in slice_text("review", "OperatorReviewResolutionLedger.java")
     and "idempotent retry outcome is never audited"
     in slice_text("review", "OperatorReviewResolutionLedger.java")),
    ("operator review ledger store is PB-ORRL/1 with backup recovery",
     '"PB-ORRL/1"' in slice_text("review", "OperatorReviewResolutionLedgerStore.java")
     and '".bak"' in slice_text("review", "OperatorReviewResolutionLedgerStore.java")
     and "32L * 1024L * 1024L"
     in slice_text("review", "OperatorReviewResolutionLedgerStore.java")),
    ("operator review ledger store persists before reporting with rollback",
     "OperatorReviewResolutionLedger.restore(before, maxAuditEntries)"
     in slice_text("review", "OperatorReviewResolutionLedgerStore.java")
     and "ATOMIC_MOVE"
     in slice_text("review", "OperatorReviewResolutionLedgerStore.java")
     and "isSymbolicLink"
     in slice_text("review", "OperatorReviewResolutionLedgerStore.java")),
    ("operator review ledger store recovers missing/rolled-back primary, divergence fails closed",
     "resolution ledger and backup diverge"
     in slice_text("review", "OperatorReviewResolutionLedgerStore.java")
     and "backupMayBeOverwritten"
     in slice_text("review", "OperatorReviewResolutionLedgerStore.java")
     and "Deleted primary must not resurrect resolved entries"
     in slice_text("review", "OperatorReviewResolutionLedgerStore.java")),
    ("startup reconciliation runs recovery then escrow then ledger cross-check",
     "recovery.reconcileJournal(nowMillis)" in slice_text("review", "OperatorStartupReconciliation.java")
     and "escrow.reconcileOnStartup(nowMillis)" in slice_text("review", "OperatorStartupReconciliation.java")
     and "orphanedResolutions" in slice_text("review", "OperatorStartupReconciliation.java")
     and "pendingApplications" in slice_text("review", "OperatorStartupReconciliation.java")),
    ("startup reconciliation never auto-replays and flags attention honestly",
     "startup reconciliation never auto-replays ambiguous hand-offs"
     in slice_text("review", "OperatorStartupReconciliation.java")
     and "requiresOperatorAttention must match the report contents"
     in slice_text("review", "OperatorStartupReconciliation.java")
     and "only evidence-based resolutions are pending applications"
     in slice_text("review", "OperatorStartupReconciliation.java")),
    ("operator report is bounded, human-only, never auto-replays",
     "MAX_LINES = 64" in slice_text("review", "OperatorReviewReport.java")
     and "operator report never auto-replays ambiguous hand-offs"
     in slice_text("review", "OperatorReviewReport.java")
     and "HUMAN_REVIEW_ONLY" in slice_text("review", "OperatorReviewReport.java")
     and "omittedLines" in slice_text("review", "OperatorReviewReport.java")),
    ("operator escalation is plan-only, human-only, never replays or notifies",
     "MAX_ITEMS = 200" in slice_text("review", "OperatorReviewEscalation.java")
     and "escalation never auto-replays ambiguous hand-offs"
     in slice_text("review", "OperatorReviewEscalation.java")
     and "escalation is a plan only; wiring decides any channel"
     in slice_text("review", "OperatorReviewEscalation.java")
     and "HUMAN_REVIEW_ONLY" in slice_text("review", "OperatorReviewEscalation.java")),
    ("operator acknowledgement is seen-only, capped, never resolves or replays",
     "MAX_ESCALATE_ACK_MILLIS" in slice_text("review", "OperatorReviewAcknowledgement.java")
     and "acknowledgement is seen-only; it never resolves"
     in slice_text("review", "OperatorReviewAcknowledgement.java")
     and "acknowledgement never auto-replays ambiguous"
     in slice_text("review", "OperatorReviewAcknowledgement.java")
     and "staleAcks" in slice_text("review", "OperatorReviewAcknowledgement.java")),
    ("operator acknowledgement store is PB-ORACK/1 with backup recovery",
     '"PB-ORACK/1"' in slice_text("review", "OperatorReviewAcknowledgementStore.java")
     and '".bak"' in slice_text("review", "OperatorReviewAcknowledgementStore.java")
     and "recoveredFromBackup" in slice_text("review", "OperatorReviewAcknowledgementStore.java")
     and "isSymbolicLink" in slice_text("review", "OperatorReviewAcknowledgementStore.java")),
    ("operator acknowledgement store validates via view, persists before reporting",
     "OperatorReviewAcknowledgement.view" in slice_text("review", "OperatorReviewAcknowledgementStore.java")
     and "only the acking operator may release" in slice_text("review", "OperatorReviewAcknowledgementStore.java")
     and "acks = before" in slice_text("review", "OperatorReviewAcknowledgementStore.java")
     and "pruneExpired" in slice_text("review", "OperatorReviewAcknowledgementStore.java")),
    ("operator application plan is record-only, plan-only, never replays",
     "RECORD_DECIDED_OUTCOME_ONLY"
     in slice_text("review", "OperatorReviewApplicationPlan.java")
     and "executesApplication"
     in slice_text("review", "OperatorReviewApplicationPlan.java")
     and "BLOCKED_STATE_MOVED"
     in slice_text("review", "OperatorReviewApplicationPlan.java")
     and "ORPHANED_NO_RECORD"
     in slice_text("review", "OperatorReviewApplicationPlan.java")),
    ("operator application verification confirms closure only off-queue with moved state, never retries",
     "CLOSED_CONFIRMED"
     in slice_text("review", "OperatorReviewApplicationVerification.java")
     and "RECORD_MISSING_UNCONFIRMED"
     in slice_text("review", "OperatorReviewApplicationVerification.java")
     and "mayAutoRetry"
     in slice_text("review", "OperatorReviewApplicationVerification.java")
     and "HUMAN_REVIEW_ONLY"
     in slice_text("review", "OperatorReviewApplicationVerification.java")),
    ("operator application ledger receipts closure exactly once, never retries",
     "RECEIPT_RECORDED" in slice_text("review", "OperatorReviewApplicationLedger.java")
     and "ALREADY_RECORDED_IDEMPOTENT" in slice_text("review", "OperatorReviewApplicationLedger.java")
     and "conflicting-verification-original-stands" in slice_text("review", "OperatorReviewApplicationLedger.java")
     and "OperatorReviewApplicationVerification.verify" in slice_text("review", "OperatorReviewApplicationLedger.java")
     and "mayAutoRetry" in slice_text("review", "OperatorReviewApplicationLedger.java")),
    ("operator application ledger store is PB-ORAL/1, persists before reporting",
     '"PB-ORAL/1"' in slice_text("review", "OperatorReviewApplicationLedgerStore.java")
     and '".bak"' in slice_text("review", "OperatorReviewApplicationLedgerStore.java")
     and "OperatorReviewApplicationLedger.restore(before," in slice_text("review", "OperatorReviewApplicationLedgerStore.java")
     and "application ledger and backup diverge" in slice_text("review", "OperatorReviewApplicationLedgerStore.java")
     and "isSymbolicLink" in slice_text("review", "OperatorReviewApplicationLedgerStore.java")),
    ("operator receipt export is plan-only, re-validates, never prunes or replays",
     "OperatorReviewApplicationLedger.restore(audit, maxAuditEntries)"
     in slice_text("review", "OperatorReviewApplicationReceiptExport.java")
     and "executesPruning" in slice_text("review", "OperatorReviewApplicationReceiptExport.java")
     and "archive-eligible" in slice_text("review", "OperatorReviewApplicationReceiptExport.java")
     and "omittedDetailLines" in slice_text("review", "OperatorReviewApplicationReceiptExport.java")
     and "fingerprint" in slice_text("review", "OperatorReviewApplicationReceiptExport.java")),
    ("operator receipt archive plan is verified, plan-only, never auto-deletes",
     "ARCHIVE_THEN_COMPACT"
     in slice_text("review", "OperatorReviewApplicationReceiptArchivePlan.java")
     and "stale export fails closed"
     in slice_text("review", "OperatorReviewApplicationReceiptArchivePlan.java")
     and "unresolved entries block archive planning"
     in slice_text("review", "OperatorReviewApplicationReceiptArchivePlan.java")
     and "empty archive plan"
     in slice_text("review", "OperatorReviewApplicationReceiptArchivePlan.java")
     and "mayAutoDelete"
     in slice_text("review", "OperatorReviewApplicationReceiptArchivePlan.java")
     and "editsChainInPlace"
     in slice_text("review", "OperatorReviewApplicationReceiptArchivePlan.java")),
    ("operator receipt archive verification is exact, verification-only, never auto-deletes",
     "archive drift fails closed"
     in slice_text("review", "OperatorReviewApplicationReceiptArchiveVerification.java")
     and "receipts and conflicts"
     in slice_text("review", "OperatorReviewApplicationReceiptArchiveVerification.java")
     and "OperatorReviewApplicationLedger.restore(audit, maxAuditEntries)"
     in slice_text("review", "OperatorReviewApplicationReceiptArchiveVerification.java")
     and "mayAutoDelete"
     in slice_text("review", "OperatorReviewApplicationReceiptArchiveVerification.java")
     and "editsChainInPlace"
     in slice_text("review", "OperatorReviewApplicationReceiptArchiveVerification.java")),
    ("operator receipt compaction plan is plan-bound, plan-only, never auto-deletes",
     "PB-ORAL-COMPACT/1"
     in slice_text("review", "OperatorReviewApplicationReceiptCompactionPlan.java")
     and "stale verification fails closed"
     in slice_text("review", "OperatorReviewApplicationReceiptCompactionPlan.java")
     and "receipts and conflicts are always retained"
     in slice_text("review", "OperatorReviewApplicationReceiptCompactionPlan.java")
     and "empty compaction plan"
     in slice_text("review", "OperatorReviewApplicationReceiptCompactionPlan.java")
     and "mayAutoDelete"
     in slice_text("review", "OperatorReviewApplicationReceiptCompactionPlan.java")
     and "editsChainInPlace"
     in slice_text("review", "OperatorReviewApplicationReceiptCompactionPlan.java")),
    ("operator receipt compaction verification is exact, verification-only, never auto-retires",
     "stale compaction plan fails closed"
     in slice_text("review", "OperatorReviewApplicationReceiptCompactionVerification.java")
     and "compaction drift fails closed"
     in slice_text("review", "OperatorReviewApplicationReceiptCompactionVerification.java")
     and "receipts and conflicts are always retained"
     in slice_text("review", "OperatorReviewApplicationReceiptCompactionVerification.java")
     and "mayAutoRetire"
     in slice_text("review", "OperatorReviewApplicationReceiptCompactionVerification.java")
     and "editsChainInPlace"
     in slice_text("review", "OperatorReviewApplicationReceiptCompactionVerification.java")),
    ("operator receipt restore plan is a dry run, plan-only, never auto-deletes",
     "stale compaction plan fails closed"
     in slice_text("review", "OperatorReviewApplicationReceiptRestorePlan.java")
     and "dry run only HUMAN_REVIEW_ONLY"
     in slice_text("review", "OperatorReviewApplicationReceiptRestorePlan.java")
     and "receipts and conflicts are never"
     in slice_text("review", "OperatorReviewApplicationReceiptRestorePlan.java")
     and "empty restore plan"
     in slice_text("review", "OperatorReviewApplicationReceiptRestorePlan.java")
     and "mayAutoDelete"
     in slice_text("review", "OperatorReviewApplicationReceiptRestorePlan.java")
     and "editsChainInPlace"
     in slice_text("review", "OperatorReviewApplicationReceiptRestorePlan.java")),
    ("operator receipt retirement plan is four-eyes, plan-only, never auto-retires",
     "evidence fails closed"
     in slice_text("review", "OperatorReviewApplicationReceiptRetirementPlan.java")
     and "plan only HUMAN_REVIEW_ONLY"
     in slice_text("review", "OperatorReviewApplicationReceiptRetirementPlan.java")
     and "no-retirement-needed"
     in slice_text("review", "OperatorReviewApplicationReceiptRetirementPlan.java")
     and "four-eyes"
     in slice_text("review", "OperatorReviewApplicationReceiptRetirementPlan.java")
     and "mayAutoRetire"
     in slice_text("review", "OperatorReviewApplicationReceiptRetirementPlan.java")
     and "editsChainInPlace"
     in slice_text("review", "OperatorReviewApplicationReceiptRetirementPlan.java")),
    ("catalogue records 29-vs-30 family discrepancy",
     "DOCUMENTED_CLAIMED_FAMILIES = 30"
     in slice_text("reconciliation", "V201bFamilyCatalogue.java")
     and "hasCountDiscrepancy" in slice_text("reconciliation", "V201bFamilyCatalogue.java")),
]:
    check(label, token)

journal_store = (ROOT / "src/main/java/com/platinum/core/tombstone/recovery"
                 / "RecoveryJournalStore.java").read_text()
for label, token in [
    ("journal store uses PB-JRNL/1 records", '"PB-JRNL/1"' in journal_store),
    ("journal store re-verifies chain on load", "RecoveryJournal.restore" in journal_store),
    ("journal store persists before reporting with rollback",
     "appendAndPersist" in journal_store and "RecoveryJournal.restore(before)" in journal_store),
    ("journal store keeps .bak backup", '".bak"' in journal_store),
    ("journal store bounded at 32 MiB", "32L * 1024L * 1024L" in journal_store),
    ("journal store reconciles with receipt store", "reconcileWith" in journal_store),
]:
    check(label, token)

coordinator = (ROOT / "src/main/java/com/platinum/core/tombstone/recovery"
               / "RecoveryDeliveryCoordinator.java").read_text()
for label, token in [
    ("coordinator has journalled constructor",
     "RecoveryDeliveryCoordinator(RecoveryReceiptStore store,\n"
     "                                       RecoveryJournalStore journal," in coordinator),
    ("coordinator keeps legacy unjournalled constructor",
     "RecoveryDeliveryCoordinator(RecoveryReceiptStore store, HandOff handOff)"
     in coordinator),
    ("coordinator backfills journal deposit for pending receipts",
     "journal.appendDeposit(operationId, nowMillis)" in coordinator),
    ("coordinator commits transitions journal-first",
     "journal.appendTransition(stored.operationId()," in coordinator
     and "catchUpReceipt(stored.operationId()" in coordinator),
    ("coordinator blocks journalled op with missing receipt",
     "journal.lastState(presented.operationId()) != null" in coordinator),
    ("coordinator repairs divergences deterministically",
     "reconcileJournal" in coordinator and "UNREPAIRABLE" in coordinator),
    ("coordinator rejects backwards clock vs journal",
     "journal.lastAtMillis()" in coordinator),
]:
    check(label, token)

receipt_store = (ROOT / "src/main/java/com/platinum/core/tombstone/recovery"
                 / "RecoveryReceiptStore.java").read_text()
check("receipt store journalled-transition path is package-private",
      "synchronized TransitionResult applyJournalledTransition(" in receipt_store
      and "public synchronized TransitionResult applyJournalledTransition"
      not in receipt_store)

main_java = list((ROOT / "src/main/java").rglob("*.java"))
test_java = list((ROOT / "src/test/java").rglob("*.java")) if (ROOT / "src/test").exists() else []
resources = list((ROOT / "src/main/resources").rglob("*")) if (ROOT / "src/main/resources").exists() else []
notes.append(f"local tree: {len(main_java)} main Java files, {len(test_java)} test files, "
             f"{len([r for r in resources if r.is_file()])} resource files "
             "(partial download: packages after core/explorer, resources and the "
             "pre-existing test tree are absent locally, so a full Gradle build "
             "cannot be proven from this copy)")
check("gradle wrapper jar present", (ROOT / "gradle/wrapper/gradle-wrapper.jar").exists())
if not (ROOT / "gradlew").exists():
    notes.append("gradlew script absent in this local copy: build.sh/CI invoke "
                 "./gradlew, so it must come from the full repo before any build")

for note in notes:
    print("note- " + note)
print(f"{'FAIL' if failures else 'ok'} - static check: {len(failures)} failure(s)")
sys.exit(1 if failures else 0)
