# PlatinumBridge V2-08 B33 — server setup operator guide (2026-11-13)

Working branch: `work/batch-14-and-source-backlog-2026-11-12`

## Purpose and current status

This guide explains what an operator can safely do with the current server-setup work and what remains unavailable.

**The setup workflow is not an executable configuration-apply system.** The supported setup interaction is read-only planning and review, plus the separate owner-approval evidence workflow. The existing preview command can show proposed allowlisted differences and validation results. Individual approvals are tied to the configured owner identity and exact plan/snapshot evidence, but approval is not permission to write the configuration.

**There is no `/platinum setup apply` command. Do not try to construct or substitute one.** No production end-to-end executor currently connects the setup primitives to a live configuration change.

The source-only work described here has not been built or tested in this phase. Treat all implementation status as unverified until the Owner's later consolidated verification.

## What exists today

The current source contains separate foundations for:

- read-only setup snapshots, plans, fingerprints and preview validation;
- configured owner UUID identity and individual, time-bounded approval records;
- exact-byte configuration capture, with bounded reads and file-identity/change checks;
- capture-bound backup creation and independent backup integrity verification;
- isolated allowlisted candidate mutation and a final read-only execution gate;
- staged durable file replacement using a required atomic move and a lock for cooperating PlatinumBridge writers;
- post-save persisted-byte, reload-callback and runtime-snapshot verification primitives;
- exact-byte rollback/recovery that refuses to overwrite a live file whose bytes no longer match the expected failed save;
- terminal audit outcome mapping and bounded local audit storage.

These are separate building blocks, not a complete operator-facing transaction. Some components depend on caller-supplied parser, serializer, reload and runtime-reader callbacks. The production adapters and single orchestrator that must safely connect them are not complete.

## What is not implemented

Do not assume any of the following exists:

- a production parser/serializer integration that binds every operation to the exact captured bytes;
- one complete command-driven transaction executor;
- a durable, versioned transaction journal recording each phase before and after irreversible boundaries;
- a startup scanner or automatic crash/restart recovery service;
- a complete prepare/apply/rollback lifecycle for every settings-owning module;
- proof that every cached service, listener, scheduler or module has refreshed after a reload;
- automatic reconciliation of terminal transaction outcomes with audit records after a crash;
- transaction-aware backup pinning or retention.

The in-memory transaction coordinator is not a durable journal. A process restart can therefore leave the result ambiguous, particularly after atomic replacement but before reload verification or audit append. Never infer the outcome from a missing audit record alone.

## Normal operator workflow

1. Use the existing read-only setup preview/review path only where its permission checks allow it.
2. Read every proposed setting, current value, proposed value, validation result and blocker. Do not treat a profile name as an instruction to change unrelated settings.
3. Confirm that the configured owner identity is the intended owner. Operator status, OP status, display names and console names are not substitutes for the configured owner UUID.
4. Approve only individual changes that have been reviewed and are intended. Approval evidence is bound to the exact plan and snapshot and expires; a changed plan or source snapshot requires fresh review and approval.
5. Stop after review/approval. There is no supported apply step. Do not edit the live configuration as a workaround for the missing executor.

## Incident handling

### External edit or source mismatch

If a preview, capture, final check or recovery step reports changed source bytes, file identity or an external edit:

- stop the setup workflow;
- preserve the current configuration and all available evidence;
- do not overwrite the external edit or retry the operation blindly;
- have the owner/developer inspect the exact current file and transaction evidence before any further action.

The sibling lock used by the file writer coordinates cooperating PlatinumBridge writers only. It cannot prevent arbitrary editors or processes that ignore the lock.

### Missing, corrupt, truncated or mismatched backup

If a backup is missing, fails integrity verification, has the wrong source filename/digest, or does not match the original captured bytes:

- do not attempt a restore from that backup;
- do not replace it with a newly captured copy and pretend it is the original transaction backup;
- preserve the live configuration and the failed backup file for inspection;
- stop and escalate for manual review.

Recovery must verify the backup independently before restoring anything.

### Reload or runtime verification failure

A reload callback failure, runtime snapshot mismatch, or failure to read runtime state after restoration is a critical signal. The file may have been restored while runtime state remains uncertain.

- do not report the server as fully recovered;
- do not repeat reload or rollback attempts blindly;
- preserve the exact live config, backup, logs and any available transaction/audit evidence;
- keep the affected setup workflow stopped until the module owners and operator establish the actual file and runtime state.

A matching configuration snapshot alone does not prove every module's cached state has refreshed.

### Rollback refuses because the live file changed

This is a safety refusal, not permission to force the backup over the file. Preserve the external change. Do not retry rollback against a different digest or manually rename files to bypass the check. Escalate with the current file, expected saved digest, backup metadata and logs.

### Audit append failure

Audit persistence failure and transaction outcome are separate facts.

- An audit append error does not, by itself, prove that the configuration was not saved or that rollback did not occur.
- Do not repeat the configuration write or rollback merely to obtain an audit record.
- Preserve the transaction UUID, phase/result, plan and snapshot fingerprints, backup filename/digest, exception details and current config digest where available.
- Mark the audit outcome as unresolved for manual reconciliation. Do not describe the result as fully audited.

The current audit store is bounded local history, not a tamper-proof ledger. It has no complete crash-reconciliation mechanism.

### Ambiguous state after restart or shutdown

There is no durable transaction journal or automatic startup recovery scanner. If an operator encounters a configuration state that may have been changed by an interrupted setup attempt:

- do not infer the transaction phase from timestamps or filenames;
- do not delete temporary files or backups merely because they look old;
- do not automatically restore the newest backup;
- preserve the live file, all plausible backups/temp files and logs;
- stop further setup changes and request manual review.

The correct future behaviour is to classify a durable journal entry against exact config and backup evidence. That facility is not implemented yet.

## Backup retention warning

The current backup store has a maximum of ten backups. It is not transaction-aware and cannot pin a backup for an unresolved transaction. Until a durable journal and retention integration exist, operators must not assume an unresolved transaction's backup is protected from ordinary retention cleanup. Do not manually prune or rotate setup backups during an incident; preserve available evidence and escalate.

## Evidence to preserve for escalation

Where available, collect without modifying the files:

- current configuration file and its exact byte copy/digest;
- the relevant backup file and its metadata/digest;
- any staged temporary file (do not delete it);
- owner UUID, plan fingerprint and snapshot fingerprint;
- transaction UUID and last known in-memory phase, if still available;
- command output, plugin/server logs and full exception details;
- audit history before and after the incident;
- a short timeline of operator actions and any external edits/restarts.

Treat these as sensitive server configuration evidence. Share them only through the project's approved private channels.

## Do not do these things

- Do not invent or invoke `/platinum setup apply`.
- Do not edit or restore the live configuration to work around a failed guard.
- Do not overwrite an external edit.
- Do not retry rollback or reload blindly.
- Do not delete backups, staged files or audit evidence during an incident.
- Do not assume a missing audit record means no configuration change occurred.
- Do not claim crash recovery, module-safe reload, or production transaction readiness.

## Readiness gate before an apply command can be considered

The owner apply workflow remains blocked until all B30 acceptance criteria are met: exact-byte production parser and serializer; capture-bound independently verified backup retention; durable write-ahead journal and safe startup classification; module-safe prepare/apply/rollback and runtime health checks on the Paper thread; one orchestrator for the complete transaction; exact guarded rollback; reconciled terminal audit; distinct operator-visible outcomes; and fail-closed behaviour for every missing or mismatched dependency.

See [B30 transaction safety review](PLATINUMBRIDGE_V2_08_BATCH_B30_TRANSACTION_SAFETY_REVIEW_2026-11-13.md) and [B32 recovery tests](PLATINUMBRIDGE_V2_08_BATCH_B32_RECOVERY_TESTS_2026-11-13.md).

## B33 outcome

- Added this plain-language operator guide covering the current read-only workflow, existing primitives, missing production pieces and incident handling.
- Explicitly kept `/platinum setup apply` unavailable.
- Documented backup retention and audit/restart ambiguity limitations.
- No production source or live configuration changed.
- No tests/build/Gradle/CI/Paper runtime/client test, merge, release, deployment or live-server action was performed.

## Next

B34 — owner onboarding: explain the setup preview, approval evidence, safety boundaries and current unavailable apply step in owner-facing onboarding material. Keep the workflow read-only.
