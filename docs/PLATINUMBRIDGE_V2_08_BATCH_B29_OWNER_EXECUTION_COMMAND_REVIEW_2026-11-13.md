> **Historical decision — superseded by B40/B41 (2026-11-13):** This review correctly withheld the apply command at the time it was written. B40 subsequently implemented the production codec, scoped reload, transaction executor, journal, startup classification and owner command; B41 audited the resulting workflow. Use the B40 and B41 records for current status. The operational verification gate remains open.

# PlatinumBridge V2-08 B29 — owner execution command integration review (2026-11-13)

Working branch: `work/batch-14-and-source-backlog-2026-11-12`

## Decision

**B29 is not safe to mark complete. No executable `/platinum setup apply` command was added.**

The owner-facing command must not be exposed until the entire protected workflow is wired to production callbacks and can guarantee recovery and audit reporting. The current repository has strong isolated primitives, but the production lifecycle does not yet provide a verified safe reload for all settings-owning modules.

This is a deliberate fail-closed decision, not a successful execution implementation.

## What was inspected

- `ServerSetupOwnerIdentity`: authenticates an online Bukkit player against the explicitly configured owner UUID.
- `ServerSetupApprovalWorkflow` / `ServerSetupApprovalStore`: stores individual owner approvals bound to one exact plan and snapshot.
- `ServerSetupPlanReadiness`: rechecks effective changes and recent per-setting approvals.
- `ServerSetupConfigCapture`: captures bounded exact source bytes, verifies file identity/metadata, and derives a snapshot through a supplied byte parser.
- `ServerSetupConfigBackupStore`: verifies backup contents and supports capture-bound backup creation.
- `ServerSetupConfigurationWriter`: prepares approved allowlisted changes in an isolated in-memory candidate.
- `ServerSetupFinalExecutionGate`: checks owner, plan, approvals, original/fresh capture and verified backup evidence.
- `ServerSetupDurableConfigWriter`: writes a serialized candidate using a staged, verified, mandatory atomic replacement.
- `ServerSetupPostSaveVerifier`: checks persisted bytes, invokes a supplied reload action, and compares a supplied active runtime snapshot.
- `ServerSetupRollbackRecovery`: restores exact backup bytes only when the live file still matches the failed save, then invokes supplied reload/runtime checks.
- `ServerSetupTransactionCoordinator` and `ServerSetupTransactionAuditor`: define terminal transaction phases and append distinct terminal outcomes.
- `PlatinumCommand`: currently exposes owner identity, preview, individual approval, approval listing and read-only review only. There is no apply branch.
- `Platinum` lifecycle: startup registers the existing command; shutdown calls the configuration engine save path. No setup execution service or settings-safe reload lifecycle is registered.

## Blocking gaps before a safe command

1. **No production exact-byte parser/serializer adapter.** Capture, candidate preparation and durable save require callbacks that parse the exact byte arrays and serialize the isolated candidate without reopening or mutating the live configuration. The command's current snapshot reader reads the in-memory Bukkit config object; that is not a substitute for the byte-bound parser required by B22–B25.
2. **No settings-safe runtime reload implementation.** B26 deliberately requires a caller-supplied reload action and runtime snapshot reader. Existing configuration reload validation refuses changed settings until their owning modules have safe prepare/apply/rollback lifecycles. A plain `JavaPlugin.reloadConfig()` or generic config reload would not establish that constructor-cached services and module state were refreshed.
3. **No complete transaction orchestrator.** The coordinator is a state-machine contract, not an executor. The writer, verifier, rollback and auditor are not currently called as one indivisible workflow. Every phase transition and failure boundary must be persisted/recorded consistently, including failures before a write, failures after a write, and audit-store failure.
4. **No production backup lifecycle.** The eventual command must create the backup from the exact captured bytes, independently verify it, and bind the exact backup evidence into the final gate and all terminal records. It must not accept a user-supplied arbitrary backup path.
5. **No safe command completion/reporting contract.** The command must distinguish applied, safely rolled back, ordinary pre-write failure, critical recovery failure, and audit persistence failure. It must never report success merely because the file write succeeded.

## Required execution order

1. Authenticate the configured owner from the live Bukkit player UUID.
2. Rebuild the exact current plan and snapshot; recheck each recent individual approval.
3. Capture the live configuration bytes once and parse the snapshot from those same bytes.
4. Create the backup from that capture and independently verify its filename, digest and exact bytes.
5. Run the final read-only execution gate immediately before the write.
6. Prepare the allowlisted change against an isolated candidate; serialize and verify the exact expected result snapshot.
7. Advance the transaction coordinator and perform the mandatory atomic durable save.
8. Verify persisted bytes before invoking the settings-safe reload.
9. Reload affected settings through owning-module lifecycle callbacks and verify the active runtime snapshot.
10. On any post-write verification failure, attempt exact-byte rollback only if the live file still matches the failed save; then reload and verify the original runtime state.
11. Append exactly one terminal audit outcome. An audit persistence failure must be surfaced as a separate critical result and must never be presented as a successful audited transaction.
12. Return a concise owner-facing result that states what happened and whether manual intervention is required.

## B29 outcome

- Source review completed.
- No unsafe apply command or partial execution path added.
- No source configuration was changed by this review.
- B29 remains **blocked**, not complete.
- No build, test, CI, Paper runtime, Java/Bedrock client test, merge, release, deployment or live-server action was performed.

## Exact work needed to unblock B29

Implement and review the settings-safe reload lifecycle for the settings in the current setup allowlist, including prepare/apply/rollback behavior for each owning module. Then add production byte parser/serializer adapters and a single transaction orchestrator that owns the full sequence above. Only after those dependencies are present should the owner command be wired to execute. If any required callback is missing or fails to initialize, the command must refuse before the first write.

## Next

B30 — transaction safety review: inspect the complete B21–B29 workflow as one system, enumerate failure windows and crash/restart behavior, and define acceptance criteria for the missing reload/orchestration work. Do not enable execution during that review.
