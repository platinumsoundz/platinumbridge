# PlatinumBridge V2-08 Batch B23 — Protected allowlisted configuration writer (2026-11-13)

## Delivered

Added \`ServerSetupConfigurationWriter\` as a two-stage, in-memory-only writer.

### Preparation

\`prepare(...)\`:
- checks the complete existing read-only setup readiness gate;
- requires the expected authenticated owner identifier supplied by the caller;
- requires every effective change to have its own recent approval bound to the exact plan and snapshot;
- rejects paths outside the eight-setting setup allowlist;
- verifies each planned current value still matches the captured snapshot;
- converts only the known supported value types: mode/respawn/world as strings and spawn coordinates/rotation as finite numeric values;
- returns either an immutable prepared write or explicit blockers, never both.

### Candidate mutation

\`applyToCandidate(...)\`:
- requires a prepared write that is still within the 15-minute preparation window;
- captures the candidate's current allowlisted snapshot and requires its fingerprint to match the approved snapshot;
- checks every target path and expected current value before the first in-memory mutation;
- changes only the individually approved allowlisted paths;
- returns an immutable result identifying the owner, plan/snapshot fingerprints and changed paths.

This API mutates only the supplied in-memory Bukkit ConfigurationSection. It does not save a file, reload the plugin, create a backup, issue an apply token or expose a command. The caller must supply an isolated candidate parsed from the exact B22 capture; a candidate that fails during mutation must be discarded, never persisted.

## Prerequisite source-tree repair

During B22 source review, the existing \`ServerSetupSnapshotReader\` and tests referenced \`ServerSetupSnapshot\`, but the model source was absent from the active branch tree. Restored the documented immutable snapshot model with the eight-setting allowlist, defensive immutable values, missing-key preservation and deterministic SHA-256 fingerprint. Added \`ServerSetupSnapshotTest\` regression coverage. This restores the prerequisite model needed by the existing reader, plan builder and readiness code.

## Tests authored

- \`ServerSetupSnapshotTest\`: defensive copying, immutable values, unsupported/null rejection, missing-key preservation and deterministic fingerprints.
- \`ServerSetupConfigurationWriterTest\`: approved in-memory write, missing approval, changed candidate rejection, expired/future prepared-write rejection, unsupported path, invalid numeric coordinate and no-op plan.

Tests have not been run.

## Safety boundary

The owner identifier is a trusted input from the existing authenticated owner resolver; this writer does not authenticate a player itself. Its prepared write is not a durable authorization token. B24 must repeat owner, plan, snapshot, approval-age and live-file checks immediately before any durable write. B25 must create a separate candidate from the B22-captured bytes and perform a safe durable save. No live configuration is written by this batch.

No Gradle build, tests, CI, Paper runtime, Java/Bedrock client test, deployment, merge or live-server action was performed.

## Files

- \`src/main/java/com/platinum/core/setup/ServerSetupSnapshot.java\` (restored prerequisite)
- \`src/main/java/com/platinum/core/setup/ServerSetupConfigurationWriter.java\`
- \`src/test/java/com/platinum/core/setup/ServerSetupSnapshotTest.java\`
- \`src/test/java/com/platinum/core/setup/ServerSetupConfigurationWriterTest.java\`

## Next batch

**B24 — Final execution gate:** bind authenticated owner, exact plan/snapshot, fresh individual approvals, exact captured source bytes and verified backup into a final check immediately before a future durable write. The gate must detect a live file that changed after preview, capture or backup.
