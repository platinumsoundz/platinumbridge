# PlatinumBridge V2-08 — Protected setup execution progress

Working branch: `work/batch-14-and-source-backlog-2026-11-12`

This document tracks V2-08 source work separately from the completed V2-07 setup foundation. It does not authorise configuration changes on a live server.

## Batch status

| Batch | Scope | Status |
|---|---|---|
| B21 | Protected transaction state-machine contract | Source and test files committed; verification deferred |
| B22 | Exact configuration byte capture bound to fresh snapshot | Source, tests and backup binding committed; verification deferred |
| B23 | Protected allowlisted configuration writer | Not started |
| B24 | Final execution gate and concurrent-change recheck | Not started |
| B25 | Safe durable configuration save | Not started |
| B26 | Reload and persisted/runtime verification | Not started |
| B27 | Exact-byte rollback and critical recovery failure | Not started |
| B28 | Audit integration for every transaction outcome | Not started |
| B29 | Explicit owner execution command | Not started |

## B22 checkpoint

- Source: `src/main/java/com/platinum/core/setup/ServerSetupConfigCapture.java`
- Backup integration: `src/main/java/com/platinum/core/setup/ServerSetupConfigBackupStore.java` now accepts a capture and writes its exact bytes without rereading the live file.
- Tests: `src/test/java/com/platinum/core/setup/ServerSetupConfigCaptureTest.java` and expanded `ServerSetupConfigBackupStoreTest.java`.
- Batch notes: [B22 exact configuration capture](PLATINUMBRIDGE_V2_08_BATCH_B22_EXACT_CONFIG_CAPTURE_2026-11-13.md)
- Capture source commit: `821a2f03938556e5a32dc5a82b3fc73ae9bad0cd`
- Digest-validation correction: `02aab34e00eb66145b5505550896cf2da452c828`
- Capture tests commit: `60dc74e14cab8529ef607d8319f844dca22593be`
- Test string correction: `9fd255e901c20b108cee9f8b557312654c6b5d0d`
- Backup integration commit: `4ca8b206f94b571f5f0b795273b3266e58cb34ea`
- Backup tests commit: `e295c3dfab2462c68857b779b2dba930d21252b3`
- Documentation commit: `ae4ccee2c5b93bd79b3268d6fcfe42412bf54aaf`

The capture reads a bounded source byte sequence, checks file identity/metadata before and after, hashes those exact bytes, and requires the supplied snapshot parser to parse that byte array. The backup overload consumes the capture payload and refuses if the live path identity/metadata changed before backup creation. The parser callback is a production wiring contract: it must parse only the provided bytes, never reopen the live file.

## B21 checkpoint

- Source: `src/main/java/com/platinum/core/setup/ServerSetupTransactionCoordinator.java`
- Tests: `src/test/java/com/platinum/core/setup/ServerSetupTransactionCoordinatorTest.java`
- Batch notes: [B21 transaction state machine](PLATINUMBRIDGE_V2_08_BATCH_B21_TRANSACTION_STATE_MACHINE_2026-11-13.md)
- Source commit: `2737f5e1f030a2d1d311d280cc79a1022cddc184`
- Test commit: `0e501a6308d733642764a5cfca4cd8ccb7a4537f`
- Documentation commit: `26bfcf8b0dbe7125d80bd0b1c9f1ff89bae9b95b`

The state machine requires capture, verified backup and preflight before a write attempt. Any failure after a write attempt must pass through rollback; an unconfirmed rollback has its own critical terminal state, `RECOVERY_FAILED`.

## Verification boundary

Tests are authored but have not been run. No Gradle build, CI, Paper runtime, Java/Bedrock client test, deployment, merge or live-server change has been performed. The owner will run consolidated testing after the source batches are complete.

## Next

B22 must capture exact configuration bytes and parse the snapshot from those same bytes, with bounded reads and file-identity/change checks. The backup store must subsequently consume that captured payload rather than independently rereading the live file.
