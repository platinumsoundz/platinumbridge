# Batch 19 — Persistence, economy and legacy coexistence drills

**Status:** source audit started; recovery and runtime drills remain open.  
**Latest source checkpoint:** `e40540ccb0b74a32e8da9c4bc7380d56d782d2a9`  
**Branch:** `feature/standalone-core`  
**Start date:** 2026-11-10

## Objective

Prove that high-risk player and server state survives ordinary restart, interrupted writes, duplicate requests, recovery and coexistence with the current legacy plugin stack. This batch is evidence-driven: do not enable player trading, remove legacy plugins or migrate live data as part of these checks.

## Source work completed

### Moderation backup recovery

Added `ModerationStore` and integrated it into `CommunityService`.

- Loads moderation records through the strict YAML parser rather than silently accepting an empty configuration after a parse failure.
- Recovers a missing or damaged primary `moderation.yml` from a valid `.bak` file and restores the primary before continuing.
- Refuses to rotate an invalid primary over the existing backup.
- Writes new moderation state to a temporary file, forces the file contents, then replaces the primary atomically where supported; temporary files are cleaned up after success or failure.
- If both primary and backup are invalid, fails closed and logs the condition rather than overwriting either file.
- Rejects non-regular files and symbolic links for moderation data.
- Startup mute loading and later moderation actions now share the same validated recovery path.

Added eight focused `ModerationStoreTest` cases for valid primary loading, corrupt-primary recovery, missing-primary recovery, backup preservation, both-files-invalid refusal and empty initial state.

**Execution status:** these tests and the full suite have not been run on the current branch head. No compile, restart or Paper recovery pass is claimed.

## Initial source/test inventory

The current branch already contains meaningful persistence foundations and focused test suites:

| System | Existing source protections | Existing focused tests |
|---|---|---|
| Player profiles | Schema-aware load, primary/backup recovery, bounded migration, temporary write and replacement path | Schema round-trip, damaged-primary recovery, backup preservation, future schema rejection, backup rotation failure, exact counters |
| Economy journal | Forced append records, checksum validation, transaction transition validation, atomic multi-account transfer records | Ordered reload, idempotent duplicate, torn final line, checksum corruption, invalid transitions, negative balance rejection, three-account restart and fee conservation |
| Marketplace | Bounded YAML ledger, backup recovery, forced temporary write, settlement reservation and mailbox/receipt state | Settlement, offers, duplicate IDs, cancellation, duplicate reservation, concurrent buyer race, corrupt-primary recovery, mailbox restart |
| Event Director | Forced temporary write, validated backup, atomic replacement and primary/backup recovery | Paused event round-trip, invalid-primary recovery, empty-store behaviour |
| Community | Guild role rules, moderation target protection, mailbox paging and teleport-request rules | Role least privilege, staff hierarchy, page bounds and teleport request rules |

This inventory is a source/test inspection only. It is not evidence that those tests ran on the current head or that crash/restart behaviour has passed on Paper.

## Priority gaps to inspect and close

1. **Guild treasury:** trace the full deposit/withdrawal path, transaction journal coupling, last-member departure guard, restart reload and non-zero balance reconciliation.
2. **Moderation records:** verify warnings, mutes, kicks, tempbans and report resolution persist with actor/target/reason/timestamps; check expiry and restart behaviour.
3. **Mailbox and teleport requests:** verify duplicate/retry handling, offline recipients, expiry, disconnect/reconnect and capacity limits.
4. **Marketplace settlement:** exercise every interruption point between item escrow, buyer debit, seller credit, fee burn, receipt and mailbox delivery.
5. **Profile/economy coupling:** verify rewards and claims cannot duplicate when a save succeeds but a response/notification fails.
6. **Legacy coexistence:** inventory installed plugin metadata and registered services; confirm observation/adapters never disable or override unknown plugins and that ownership remains per feature.
7. **Recovery evidence:** test missing primary + valid backup, corrupt primary + corrupt backup, interrupted temporary files, oversized files and refusal to overwrite a known-good backup.

## Safety gates

- Player trade escrow remains disabled until restart and duplication acceptance is explicitly complete.
- No live player data migration, economy reset, legacy-plugin removal or MineKeep config change.
- Preserve the existing MineKeep worlds and plugin files.
- Test against disposable Paper first; capture server version, Java version, test setup, exact result and recovery procedure.
- A test passing in source is not a runtime pass; a runtime pass on disposable Paper is not MineKeep acceptance.

## Exit criteria

- Focused automated tests pass on the current source head.
- Disposable Paper restart/crash/retry/recovery drills pass for each stateful system.
- Economy balances, journal sequence and mailbox/receipt state reconcile exactly.
- Guild treasury and moderation history survive restart with least-privilege checks.
- Legacy ownership/adapters are documented per feature; no unknown plugin is auto-disabled.
- Backup restore and rollback procedures are repeatable and documented.
