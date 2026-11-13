# PlatinumBridge V2-08 Batch B22 — Exact configuration capture and backup binding (2026-11-13)

## Delivered

Added \`ServerSetupConfigCapture\`, a bounded, read-only capture operation that:
- resolves and normalizes the live configuration path;
- rejects symbolic-link path components and non-regular sources;
- requires a filesystem file identity to be available;
- enforces the existing 8 MiB configuration limit;
- opens the file without following symbolic links and reads one bounded byte sequence;
- checks file identity, size and modification metadata before and after the read;
- computes SHA-256 over the captured bytes;
- derives the setup snapshot through a parser callback supplied with a defensive copy of those exact bytes;
- requires a valid SHA-256 fingerprint for the parsed snapshot;
- returns an immutable capture record with defensive byte-array access.

The parser contract is explicit: parse the provided byte array; do not reopen the live configuration file. The capture record binds the snapshot fingerprint and original-byte digest together.

Updated \`ServerSetupConfigBackupStore\` with an overload that consumes a \`ServerSetupConfigCapture.Capture\`. It validates that the live path still has the captured file identity, size and modification time, validates the captured payload digest, then writes the backup from the captured byte array. It does not reread the live configuration to create this backup. The original path-based backup method remains available for existing callers.

## Source tests authored

- \`ServerSetupConfigCaptureTest\`: exact parser input, digest binding, defensive copies, missing/non-regular source rejection, invalid snapshot digest, parser failure and symbolic-link rejection.
- \`ServerSetupConfigBackupStoreTest\`: backup content and digest match the capture; a live file changed after capture is rejected before a backup is created.

Tests are authored but have not been run.

## Safety boundaries and remaining work

This batch closes the split-read problem for callers that use the capture API and the new capture-based backup overload. It does not yet wire the API into the owner command or an executable transaction.

The capture fails closed on filesystems that do not provide a stable file identity. Metadata checks are a race detector, not a universal lock against hostile concurrent writers. Before any future write, B24 must perform a fresh final capture and compare the source identity, byte digest, snapshot fingerprint, plan fingerprint and individual approvals. B23/B25 must also ensure the actual writer operates only on allowlisted scalar settings and uses a safe durable write.

The parser is a supplied callback so the capture primitive remains independent of Bukkit. Production wiring must use a parser that constructs the supported setup snapshot from the supplied bytes only.

No configuration was changed. No Gradle build, tests, CI, Paper runtime, Java/Bedrock client test, deployment, merge or live-server action was performed.

## Files

- \`src/main/java/com/platinum/core/setup/ServerSetupConfigCapture.java\`
- \`src/main/java/com/platinum/core/setup/ServerSetupConfigBackupStore.java\`
- \`src/test/java/com/platinum/core/setup/ServerSetupConfigCaptureTest.java\`
- \`src/test/java/com/platinum/core/setup/ServerSetupConfigBackupStoreTest.java\`

## Next batch

**B23 — Protected configuration writer:** define a narrow writer that accepts only allowlisted, individually approved scalar changes, and that cannot silently apply an entire profile or arbitrary configuration paths.
