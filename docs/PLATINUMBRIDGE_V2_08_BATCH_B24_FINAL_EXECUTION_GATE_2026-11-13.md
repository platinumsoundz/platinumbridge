# PlatinumBridge V2-08 Batch B24 — Final read-only execution gate (2026-11-13)

## Delivered

Added `ServerSetupFinalExecutionGate` as the final read-only evidence and approval check before a future durable configuration write.

The gate requires:
- a `ServerSetupOwnerIdentity` resolved by the existing authenticated-player/configured-UUID mechanism;
- the exact approved plan and individual approval set;
- the original configuration capture associated with the approval;
- a freshly recaptured live configuration, parsed from the exact bytes in that fresh capture;
- the already-created backup and its verifier.

It rechecks the 15-minute individual approvals against the fresh parsed snapshot and expected authenticated owner. It then compares the original and fresh captures across normalized source path, file identity, size, modification time, exact source SHA-256, snapshot SHA-256, parsed snapshot fingerprint and byte-for-byte source content.

The gate independently reads the backup through `ServerSetupConfigBackupStore.readVerified`. It requires the backup source filename to match the live configuration filename and requires both its SHA-256 and payload bytes to match the exact original approved capture.

The result is immutable and reports blockers plus owner, plan, snapshot, source and backup evidence. A mismatch blocks readiness.

## Tests authored

Added `ServerSetupFinalExecutionGateTest` for ready/blocker consistency and defensive result copying. Tests are authored only and have not been run.

## Safety boundary and remaining limitations

- This batch does not create a backup, save or mutate configuration, reload Bukkit, restore files, write audit events or expose an execution command.
- The caller must perform the fresh capture immediately before the future durable write and must parse only the supplied captured byte array.
- The capture mechanism detects common replacement/change races using file identity and metadata checks, but does not provide a universal filesystem lock. The future writer must keep the gap between this gate and the durable replacement as small and controlled as possible, and must revalidate source identity immediately before replacement.
- This is not an executable apply token. It is a read-only result only.
- No Gradle build, tests, CI, Paper runtime, Java/Bedrock client tests, deployment, merge or live-server action was performed.

## Files

- `src/main/java/com/platinum/core/setup/ServerSetupFinalExecutionGate.java`
- `src/test/java/com/platinum/core/setup/ServerSetupFinalExecutionGateTest.java`

## Next batch

**B25 — Safe durable configuration save:** create a disposable candidate from the exact captured bytes, apply only the prepared allowlisted values, serialize to a bounded same-directory temporary file, sync it, verify the serialized candidate and atomically replace the live file only after the final evidence checks. If atomic replacement is unavailable, fail closed.
