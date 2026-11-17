# PlatinumBridge V2-08 B32 — recovery-focused tests (2026-11-13)

Working branch: `work/batch-14-and-source-backlog-2026-11-12`

## Scope and safety boundary

B32 extends tests for the recovery primitives that currently exist. It does not implement or simulate a production startup recovery service.

**There is no durable transaction journal, journal codec/store, startup scanner, or restart recovery orchestrator in the current source.** The B21 coordinator is in-memory only. Consequently, crash/restart classification cannot honestly be exercised as a working integration test yet. The restart cases below are recorded as blocked acceptance scenarios, not passing tests.

## Tests added

File: `src/test/java/com/platinum/core/setup/ServerSetupRollbackRecoveryTest.java`

Three isolated temporary-directory cases were added:

1. **Missing backup:** delete the transaction's backup before recovery. Recovery must fail before restore and leave the current failed-save bytes untouched.
2. **Truncated backup:** replace the backup with a truncated header. Independent backup verification must fail before restore and leave the current file untouched.
3. **Runtime reader failure:** allow exact backup restoration and reload callback to complete, then throw while reading runtime state. The result must be critical recovery failure, while the restored original file remains intact.

These complement existing coverage for exact restore, external-edit refusal, wrong backup digest, reload failure and runtime snapshot mismatch. All tests use temporary files and fake callbacks; no live server configuration is involved.

## Restart scenarios — blocked until a durable journal exists

The following cases are required by B30 but cannot be executed against current production code:

| Restart point | Required future classification | Current status |
|---|---|---|
| Journal not yet created / before first write | No transaction mutation; safely report no started transaction | No journal implementation |
| CAPTURED / backup creation in progress | Pre-write transaction; verify or discard only known transaction-owned temporary artifacts | No durable phase record |
| BACKUP_VERIFIED / PREFLIGHTED | No config write should have occurred; preserve verified backup until transaction reconciliation | No durable phase record |
| Immediately before atomic config replacement | Original file should remain; compare exact source digest and transaction evidence | No restart scanner |
| Immediately after atomic replacement, before reload | Ambiguous without a durable write boundary; classify using journal, candidate digest and verified backup; never guess | No journal or classifier |
| During module reload | Determine whether config is candidate or original and require module health checks before any next action | No module lifecycle orchestration |
| During rollback atomic replacement | Reinspect exact live bytes and backup; do not retry if external changes are present | No journal-driven recovery |
| After verified rollback, before audit append | Preserve terminal rollback outcome and reconcile pending audit without replaying restore | No pending-audit journal |
| After apply verification, before audit append | Preserve applied outcome and reconcile audit; do not reapply | No pending-audit journal |
| Journal missing, malformed, truncated or digest mismatch | Stop automatic recovery and require operator intervention | No journal codec/store |
| Multiple unresolved entries or concurrent startup | Refuse new setup execution until each entry is reconciled | No startup gate |

## Additional design risks carried forward

- The current backup store enforces a general maximum of ten backups. It does not know which backups are pinned by unresolved transactions. A future journal/orchestrator must prevent retention cleanup from deleting a transaction's required backup before reconciliation. Do not treat the current retention policy as transaction-aware.
- The coordinator's UUID and phase exist only in memory. Reconstructing a new state from guessed values after restart is unsafe.
- The audit store cannot independently establish whether a missing terminal audit record means the transaction never completed or completed immediately before a crash.
- Atomic config replacement alone does not make config, runtime module state and audit history one atomic transaction.

## B32 outcome

- Added three recovery primitive tests: missing backup, truncated backup and runtime-reader exception after restoration.
- Existing rollback tests already cover successful exact restore, external-edit refusal, wrong expected digest, reload callback failure and runtime snapshot mismatch.
- Restart/journal tests remain explicitly blocked because their production subject does not exist. No placeholder tests are represented as passing coverage.
- Tests authored only; **not run**.
- No production source, journal, command or live configuration changed.
- No build, Gradle task, CI, Paper runtime, Java/Bedrock client test, merge, release, deployment or live-server action was performed.
- B29 remains blocked and the owner apply command stays disabled.

## Next

B33 — operator documentation. Explain current read-only setup planning, existing recovery primitives, the missing durable journal/startup recovery, backup retention caveat, and the precise operator response to ambiguous or critical recovery outcomes. Do not describe setup apply as available.
