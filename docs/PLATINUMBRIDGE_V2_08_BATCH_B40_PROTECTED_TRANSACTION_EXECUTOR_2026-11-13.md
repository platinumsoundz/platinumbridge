# PlatinumBridge V2-08 B40 — protected setup transaction wiring and journal hardening

**Date:** 2026-11-13  
**Branch:** `work/batch-14-and-source-backlog-2026-11-12`

## Purpose

Complete the source implementation that was previously blocking the B29 owner setup-apply workflow. This batch connects the exact-byte setup primitives into one owner-gated transaction path and hardens the durable journal around failure boundaries.

## Production source changes

- Added the strict exact-byte YAML codec. It parses only the supplied byte array, rejects malformed UTF-8/YAML and schema-invalid configuration, serializes an isolated candidate, then reparses it and checks the exact expected setup snapshot.
- Added the narrow setup reload lifecycle in `ConfigurationEngine`. It runs only on the Paper primary thread, compares changed paths against the same exact captured YAML bytes, refuses anything outside the setup allowlist, loads those exact bytes into the active configuration, validates the result and compares the active runtime snapshot. It does not reopen the file between verification and activation.
- Added `ServerSetupTransactionExecutor` to own configured-owner validation, individual approval checks, exact config capture, backup creation and independent verification, final execution gate, candidate serialization, durable atomic save, persisted/runtime verification, guarded exact-byte rollback, durable journal progression and terminal audit reconciliation.
- Added the configured-owner-only `/platinum setup apply <profile> <spawn-mode> <respawn-mode>` route. The command reports APPLIED, ROLLED_BACK, FAILED_BEFORE_WRITE, RECOVERY_FAILED and audit-pending outcomes separately.
- Added read-only startup journal classification and configured-owner `/platinum setup journal` inspection. Startup does not automatically overwrite the config; interrupted or ambiguous states are left for manual review.
- Hardened journal writes with monotonic phase transitions, immutable transaction identity and candidate/source digests, immutable verified backup evidence, required backup evidence after capture, and a durable audit-reconciliation marker.
- Added a distinct `WRITE_NOT_APPLIED` terminal state for a save invocation that leaves the exact original bytes unchanged. It maps to a FAILED audit record and is only considered closed after the journal records audit reconciliation.
- Added a cross-process file lock for audit-store appends so concurrent writers cannot silently overwrite one another.
- Corrected the executor's backup-evidence handoff so backup identity is attached once at BACKUP_VERIFIED and retained by the state machine, rather than being reattached at every later transition.
- Added focused journal and auditor regression cases for immutable evidence, missing backup refusal, rollback reconciliation, no-write terminal classification and audit mapping.

## Safety boundaries

- Every effective setup setting still requires its own valid owner approval.
- The transaction refuses a stale or changed source, invalid candidate, missing or mismatched backup, unreadable audit history, invalid owner, unresolved previous journal, unsafe configured spawn destination, or out-of-allowlist reload.
- The durable writer requires atomic replacement; there is no non-atomic fallback.
- Rollback restores only while the live file still exactly matches the failed candidate. External edits are not overwritten.
- Startup classifies and reports interrupted states but does not perform automatic recovery. Ambiguous states block another apply.
- An audit-pending state remains blocked until the configured owner runs `/platinum setup reconcile`; reconciliation verifies the terminal phase and backup evidence, reuses an existing matching audit event rather than duplicating it, and writes the journal marker. It never restores or changes `config.yml`. A RECOVERY_FAILED transaction remains blocked even after its audit is reconciled.

## Remaining constraints and verification

- Tests are authored but **not run**. No Gradle/build/test/CI/Paper runtime/Java or Bedrock client checks were performed.
- No command was executed against a live server; no live config, permissions, player data or server state changed.
- No merge, release or deployment was performed.
- The local audit store remains bounded and does not yet provide a tamper-evident hash chain. Backup retention is bounded and not transaction-pinned. These are documented limitations, not claimed as solved.
- The owner must run the consolidated build/tests and Paper/Java/Bedrock verification before this path can be considered operationally verified or release-ready.

## Result

The source-level B29 implementation path is now connected. This is completion of the implementation batch, **not** certification that the command is safe to use on a live server. Keep the release gate closed until owner-run verification succeeds.

## Next

B42 — final source/readiness audit of V2-08, reconcile the roadmap/checkpoint documents, and record the exact owner-run verification items that remain.
