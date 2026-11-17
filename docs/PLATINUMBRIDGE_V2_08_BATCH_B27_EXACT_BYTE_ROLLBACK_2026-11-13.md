# PlatinumBridge V2-08 B27 — Exact-byte rollback and recovery

Date: 2026-11-13  
Branch: `work/batch-14-and-source-backlog-2026-11-12`

## Purpose

B25 introduced atomic durable configuration replacement. B26 verifies the persisted file and delegates a settings-safe reload/runtime check. B27 adds an explicit recovery primitive for cases where the durable save or a later verification stage has failed.

## Delivered

- Added `ServerSetupRollbackRecovery`.
- Independently reads the supplied backup through `ServerSetupConfigBackupStore.readVerified`.
- Requires the backup source filename, expected backup digest and B25 pre-save digest to agree.
- Parses the backup's exact bytes and requires the original transaction snapshot fingerprint supplied by the caller.
- Takes the same persistent sibling lock used by the durable writer.
- Re-captures the live file and restores only when its exact digest and byte count still match B25's saved result. External edits are not overwritten.
- Stages the original bytes in the same directory, forces the staged file, verifies exact bytes/digest and parsed snapshot, then requires atomic replacement. No non-atomic fallback is attempted.
- Re-captures the restored file and verifies exact bytes, original digest and original snapshot fingerprint.
- Delegates reload and active-runtime inspection to caller-supplied actions. Runtime must match the original snapshot.
- Returns distinct evidence for backup verification, live-save match, restore attempt, file restoration, restored-file verification, reload and runtime verification.
- Any incomplete recovery reports `recoveryFailed=true`; the caller must treat it as a critical recovery failure.
- Added five source tests for successful recovery, external-edit refusal, wrong backup digest, reload failure and runtime mismatch.

## Safety boundaries

- This class does not automatically run after B26. The future transaction orchestrator must call it when post-write verification fails.
- It does not issue commands, authenticate an owner, or change the plugin lifecycle.
- The caller must provide the original snapshot fingerprint from the original exact capture/transaction evidence; it must not derive approval evidence from the backup being restored.
- The caller must run Bukkit/Paper reload and runtime inspection on the correct server thread.
- A matching runtime setup snapshot does not prove every module's cached service state has refreshed. Module-specific safe reload lifecycles remain a prerequisite before enabling owner execution.
- The sibling file lock coordinates cooperating PlatinumBridge writers only. The fresh source recheck prevents overwriting ordinary external edits detected before replacement, but cannot provide a universal lock against arbitrary processes racing in the final filesystem interval.
- Atomic replacement unavailable => recovery fails closed. No non-atomic fallback is used.

## Verification status

Tests are authored but not run, per the project testing hold. No Gradle task, build, CI, Paper runtime, client test, deployment, merge, release or live-server operation was performed.

## Next

B28: integrate transaction audit records for every terminal outcome, including successful apply, successful rollback, ordinary failure and critical recovery failure. Audit failure must not be mistaken for a successful transaction or conceal a recovery failure.
