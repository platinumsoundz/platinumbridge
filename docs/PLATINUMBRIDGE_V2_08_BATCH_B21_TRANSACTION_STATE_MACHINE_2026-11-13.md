# PlatinumBridge V2-08 Batch B21 — Protected setup transaction state machine (2026-11-13)

## Delivered

Added `ServerSetupTransactionCoordinator` as a pure, immutable transaction state-machine contract.

The state records:
- a unique transaction ID;
- current phase and monotonically increasing update timestamp;
- configured owner identifier;
- exact plan and snapshot fingerprints;
- SHA-256 digest of the exact original configuration bytes;
- verified backup filename and digest once available;
- bounded operator-readable detail.

The permitted success path is:

`CAPTURED → BACKUP_VERIFIED → PREFLIGHTED → WRITE_ATTEMPTED → RELOAD_ATTEMPTED → VERIFIED`

The recovery path after a write attempt is:

`WRITE_ATTEMPTED / RELOAD_ATTEMPTED → ROLLBACK_ATTEMPTED → ROLLED_BACK`

If restoration or reload cannot be confirmed, the terminal state is `RECOVERY_FAILED`, which represents a critical operator-intervention condition. Before any write attempt, a transaction may terminate as `FAILED`. After a write attempt, it cannot skip the rollback path.

Transitions reject out-of-order steps, non-increasing timestamps, missing or malformed backup evidence, invalid SHA-256 fingerprints and attempts to resume terminal transactions. Backup evidence is attached only at `BACKUP_VERIFIED` and is retained in subsequent states.

Added `ServerSetupTransactionCoordinatorTest` source coverage for initial capture, backup evidence, successful ordering, gate skipping, mandatory rollback, critical recovery failure, timestamp ordering, terminal states and fingerprint validation.

## Safety boundary

This batch is deliberately a state-machine contract, **not an executable transaction engine**. It does not:
- read or write configuration files;
- create or restore backups;
- authenticate players or validate approvals itself;
- call Bukkit/Paper reload APIs;
- issue an apply token or add an execution command;
- append audit records or claim a transaction succeeded.

Later batches must connect real operations to these transitions and must not advance the state merely because an operation was attempted. In particular, `VERIFIED` must only follow independent persisted-file and runtime-state verification; `ROLLED_BACK` must only follow byte-for-byte restoration and successful reload verification. An unconfirmed rollback must be recorded as `RECOVERY_FAILED`.

## Verification and restrictions

Source and test files were committed. Tests, Gradle builds, CI, Paper runtime, Java/Bedrock client checks and live-server actions were not run. No merge, release or deployment occurred.

## Files

- `src/main/java/com/platinum/core/setup/ServerSetupTransactionCoordinator.java`
- `src/test/java/com/platinum/core/setup/ServerSetupTransactionCoordinatorTest.java`

## Next batch

**B22 — Exact configuration capture:** create one controlled capture result that binds the exact source bytes, their SHA-256 digest, the live file identity and the fresh allowlisted setup snapshot. The later backup operation must consume those captured bytes rather than independently rereading the live file.
