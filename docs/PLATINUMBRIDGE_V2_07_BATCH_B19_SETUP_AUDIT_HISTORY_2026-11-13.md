# PlatinumBridge V2-07 Batch B19 — Setup audit history foundation (2026-11-13)

## Delivered

Added `ServerSetupAuditStore`, a bounded local audit-history component intended to support a future protected setup transaction. It records immutable events containing:

- timestamp and outcome (`PREPARED`, `APPLIED`, `ROLLED_BACK` or `FAILED`);
- configured owner identifier;
- exact plan and snapshot SHA-256 fingerprints;
- associated backup filename, when one exists;
- a bounded plain-text detail field.

The store validates records, rejects unsupported/corrupt/truncated/trailing data and symbolic-link path components, caps history at 1,000 records and the file at 2 MiB, and persists updates through a synced same-directory temporary file followed by a required atomic replacement. If atomic replacement is unavailable, the write fails closed. Oldest records are removed from the retained history only after the replacement file is successfully written.

Added source tests for ordered persistence, missing/corrupt files, invalid record data and symbolic-link rejection.

## Safety boundary

This batch adds audit evidence storage only. It does **not** write or reload server configuration, restore backups, issue approvals, authenticate an owner, or execute a setup transaction. The audit store is not yet wired into plugin lifecycle or commands. A future transaction must record and verify each stage, preserve the pre-change configuration, recheck the fresh snapshot and owner approvals immediately before writing, and restore the exact backup if validation or reload fails. Recovery failure must be reported distinctly and must never be represented as a successful rollback.

## Verification

Source and test files were committed. Tests, Gradle builds, CI, Paper runtime, Java/Bedrock clients and live-server checks were deliberately not run, consistent with the current development freeze on execution.

## Files

- `src/main/java/com/platinum/core/setup/ServerSetupAuditStore.java`
- `src/test/java/com/platinum/core/setup/ServerSetupAuditStoreTest.java`
