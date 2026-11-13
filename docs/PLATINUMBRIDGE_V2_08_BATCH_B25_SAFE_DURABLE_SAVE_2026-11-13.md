# PlatinumBridge V2-08 Batch B25 — Safe durable configuration save (2026-11-13)

## Delivered

Added `ServerSetupDurableConfigWriter`, a bounded same-directory atomic replacement primitive for a prepared setup candidate.

Before writing, it:
- requires a ready final-gate result whose owner, plan fingerprint, snapshot fingerprint and original source digest match the prepared write and exact capture;
- independently rereads and verifies the backup, requiring its source filename, digest and bytes to match the original captured configuration and the gate's backup evidence;
- enforces the prepared-write 15-minute time limit;
- parses the serialized candidate from the exact supplied bytes and compares its complete allowlisted snapshot with the exact expected post-write snapshot recorded by the prepared write.

During the save, it:
- obtains an OS file lock on a persistent sibling lock file to coordinate cooperating setup writers;
- writes a bounded temporary file in the same directory;
- flushes and forces the temporary file to storage;
- rereads the staged bytes and re-parses them, checking exact bytes and the expected snapshot;
- freshly captures the live source again while holding the lock and requires file identity, metadata, digest, snapshot and bytes to remain identical to the approved original;
- uses atomic replacement only. If atomic move is unsupported, it fails closed and does not fall back to a non-atomic replacement.

The prepared writer now exposes an immutable `expectedResultSnapshot()` derived from the captured allowlisted values plus the prepared writes. The durable writer uses this to reject a serialized candidate that contains extra or altered setup values.

## Tests authored

Added `ServerSetupDurableConfigWriterTest` covering:
- successful atomic save of the exact prepared candidate with a verified backup;
- refusal when the live source changed after capture, preserving the external edit;
- refusal when serialized candidate values differ from the approved result, preserving the original file.

Tests are authored only and have not been run.

## Safety boundary and remaining work

- This batch performs a durable config-file replacement when called; it is not wired to a command, plugin startup or live server workflow.
- It does not reload Bukkit, verify runtime state, restore original bytes, or write transaction audit events. Those are later batches.
- The sibling lock coordinates cooperating writers only. It cannot stop an unrelated process that ignores the lock from changing the file in the tiny interval between final capture and atomic replacement; filesystem metadata checks are not a universal lock.
- Atomic replacement is mandatory; there is no non-atomic fallback.
- The writer does not claim the server is successfully configured after the file replacement. B26 must reload and verify persisted/runtime state; B27 must handle exact-byte rollback and critical recovery failure.
- No Gradle build, tests, CI, Paper runtime, Java/Bedrock client tests, deployment, merge or live-server action was performed.

## Files

- `src/main/java/com/platinum/core/setup/ServerSetupDurableConfigWriter.java`
- `src/main/java/com/platinum/core/setup/ServerSetupConfigurationWriter.java` (expected-result snapshot evidence)
- `src/test/java/com/platinum/core/setup/ServerSetupDurableConfigWriterTest.java`

## Next batch

**B26 — Reload and persisted/runtime verification:** add an explicit verifier that checks the newly saved file parses back to the exact expected snapshot, then coordinates Paper reload and checks the live runtime state. Any post-write failure must be routed to rollback rather than reported as success.
