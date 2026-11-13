# PlatinumBridge V2-07 Batch B20 — Final setup transaction preflight boundary (2026-11-13)

## Delivered

Added `ServerSetupTransactionPreflight`, the final read-only check that brings together the safeguards prepared in V2-07:

- configured in-game owner identity supplied by the authenticated owner resolver;
- current plan and freshly captured configuration snapshot;
- per-setting approvals from that owner, bound to exact plan and snapshot fingerprints;
- existing 15-minute approval expiry and spawn proposal validation;
- a pre-existing configuration backup that passes `ServerSetupConfigBackupStore.readVerified`;
- confirmation that the backup metadata names the expected live configuration file.

The result is an immutable report containing the plan/snapshot fingerprints, backup filename and backup digest, or a list of blockers. Unsafe or missing live config and backup verification errors fail closed. Symbolic-link live config paths are rejected. Added source tests for immutable result semantics and ready/blocker consistency.

## Important safety boundary

**This is not a configuration apply implementation.** The preflight deliberately does not create a backup, write or reload Bukkit configuration, restore bytes, append an audit outcome, or return an executable apply token. This avoids presenting a preflight pass as proof that a live mutation is safe.

A complete live transaction still needs a separately reviewed Paper-specific writer/reloader and rollback coordinator. In particular, it must close the time-of-check/time-of-use gap by capturing the exact source bytes and fresh snapshot in one controlled operation, compare the backup to the bytes being protected, apply only allowlisted approved scalar values, verify the persisted result, reload and validate runtime state, and restore the exact prior bytes if any stage fails. Rollback failure must be surfaced as a critical recovery failure. The audit store must record every outcome without masking the primary failure.

No apply command has been added or enabled. No existing setup command changes configuration.

## Verification

Source and test files were committed. Tests, Gradle builds, CI, Paper runtime, Java/Bedrock client checks and live-server actions were deliberately not run.

## Files

- `src/main/java/com/platinum/core/setup/ServerSetupTransactionPreflight.java`
- `src/test/java/com/platinum/core/setup/ServerSetupTransactionPreflightTest.java`
