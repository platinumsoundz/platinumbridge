# Batch 19 — Persistence, economy and legacy coexistence drills

**Status:** SOURCE REVIEW COMPLETE for the audited persistence/economy/community scope; crash/restart and runtime drills remain paused.  
**Latest source checkpoint:** current working branch `work/batch-14-and-source-backlog-2026-11-12` (see GitHub branch head).  
**Branch:** `work/batch-14-and-source-backlog-2026-11-12`  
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

## Additional source work completed — 2026-11-12

- Guild treasury deposits/withdrawals now use a short-window deterministic action key to prevent accidental repeat-click transfers from creating separate journal entries. This is a guard, not a permanent user transaction receipt; identical intentional actions inside the window can be suppressed.
- Community YAML now loads through strict validated primary/backup recovery, rejects files over 16 MiB and uses staged, forced writes with an atomic replacement path. The recovery copy is aligned to the candidate committed state. Tests include oversized-primary recovery and remain source-only.
- Report submission cooldowns are persisted and checked at form-start and submit time.
- Mail messages have immutable UUIDs; legacy rows use deterministic fallback identities. Read-state writes now target message IDs rather than mutable list indexes. Legacy fallback IDs rely on append-only ordering until a future migration before deletion/reordering.
- Marketplace recovery backup is updated to the same candidate state as the primary transaction, and a test covers restoration of an interrupted SETTLING reservation. Cross-file economy-journal recovery still requires staging drills.
- Player trade escrow has additional verification-gate checks on requests, acceptance and active trade actions; it remains disabled until the Owner accepts the full recovery test plan.
- Detailed source findings and remaining risks are recorded in `BATCH_19_SOURCE_AUDIT.md`.

**Verification:** none of these source changes have been built or tested on the current head. No runtime or live-server acceptance is claimed.

## Remaining acceptance work and explicit dispositions

1. **Guild treasury:** source path and short-window repeat-click guard are reviewed; restart reload and non-zero balance reconciliation are paused acceptance tasks.
2. **Moderation records:** strict backup recovery and action-time capability/target checks are source-reviewed; expiry and restart acceptance are paused.
3. **Mailbox and teleport requests:** message-ID read state, persisted report cooldowns and ephemeral request expiry/disconnect rules are source-reviewed; offline delivery/restart acceptance remains.
4. **Marketplace settlement:** candidate-state recovery backup and SETTLING recovery tests are added; cross-file interruption drills remain paused.
5. **Profile/economy coupling:** atomic profile reward claims and economy journal are source-reviewed; save/notification/retry fault injection remains acceptance work.
6. **Legacy coexistence:** source inventory is observational only; installed plugin metadata and ownership must be checked on disposable Paper before migration.
7. **Recovery evidence:** missing/corrupt/oversized primary/backup, interrupted temporary files and known-good backup preservation require the paused recovery test phase.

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

## Source-scope disposition — 2026-11-12

The source audit and selected fixes are complete for the current scope. Remaining items are explicit limitations or runtime acceptance tasks, not unreviewed feature code. See [Batch 19 Source Audit](BATCH_19_SOURCE_AUDIT.md). The build/test/JAR/Paper phase remains on hold by Owner instruction.
