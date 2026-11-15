> **CI verification limitation — 2026-11-15:** Latest observed build workflow failed before any job steps ran (no runner assigned; run [43693040904](https://github.com/platinumsoundz/platinumbridge/actions/runs/43693040904)). This is not a code-level test result. Later persistence commits were intentionally marked `[skip ci]` and remain unverified until a runner is available.

> **Moderation recovery — 2026-11-15:** Restore candidate is now forced and parsed before damaged-primary archival; regression test checks primary/backup byte equality. Commits: `16db1ca`/`1aba040`. Tests unexecuted.

> **Dungeon return-point recovery — 2026-11-15:** Restore candidate is now forced and decoded before a damaged primary is archived; verified backup retained. Added byte-for-byte recovery assertions. Commits: `7c0d5bb`/`7a5a218`. Tests not executed.

> **Marketplace/Community recovery candidate verification — 2026-11-15:** Backup restores are now copied to a temp file, forced, parsed and validated before any damaged primary is archived; the validated backup is retained. Regression assertions verify primary/backup byte equality after restore. Commits: Marketplace `f8daf07`/`f7ba279`; Community `8f51ac0`/`e7afb2e`. Tests not executed.

> **Dungeon corrupt-primary save guard — 2026-11-15:** Run and lease stores now require validated backup recovery before saving over a corrupt primary. Regression tests preserve both original files when recovery was skipped. Commits: `80d7e8f`, `38b6d52`, `ed2396e`, `0d42fab`. Tests unexecuted.

> **Dungeon return-point backup-only guard — 2026-11-15:** Save requires primary recovery/repair to run first when only a backup exists; temp writes use NOFOLLOW_LINKS. Added regression test. Commits: `1923b46`, `af55c0e`. Tests unexecuted.

> **Dungeon instance backup-only guard — 2026-11-15:** Missing-primary saves now require validated recovery load; temp writes use NOFOLLOW_LINKS. Added regression test. Commits: `7cae07c`, `dedcdec`. Tests unexecuted.

> **Dungeon run backup-only guard — 2026-11-15:** Backup-only history must be loaded/validated before saving; temp writes now use NOFOLLOW_LINKS and forced channels. Added regression coverage. Commits: `43b1f4a`, `2363a95`. Tests unexecuted.

> **Atomic config no-follow writes — 2026-11-15:** Temporary config bytes are now written via a forced NOFOLLOW_LINKS FileChannel and strictly parsed before promotion. Commit `11a219e`. Tests unexecuted.

> **Property backup-only protection — 2026-11-15:** Recovery backup is revalidated before save; new temp is validated before damaged-primary archival; backup-only saves require load() first. Added regression test. Commits: `a5240b5`, `1032c15`. Tests unexecuted.

> **Persistence validation follow-ups — 2026-11-15:** Population identity archives now reject directories/special files. Shop sale snapshots reject fractional/duplicate inventory slots and quantities; tests added. Commits: `7597734`, `caa8b89`, `d845d8e`, `c1e08de`, `dd41c7c`, `0c597fb`, `ad20f1b`. Tests unexecuted.

> **Atomic config backup rotation — 2026-11-15:** Config backups now rotate through a forced, validated temp with atomic promotion and symlink checks. Added regression coverage. Commits: `5202a4e`, `b89aac3`. Tests unexecuted.

> **Population persistence follow-up — 2026-11-15:** Unsafe primaries now require a semantically valid backup before archival; schedule value equality added for snapshot round-trip checks. Commits: `66ecb3c`, `af0702b`, `bcafd21`, `5d33f15`, `8f81a73`, `d203368`. Tests unexecuted.

> **NPC behaviour persistence — 2026-11-15:** Atomic validated backup rotation, damaged-primary archival and backup-only save guard added with regression tests. Commits: `d6e7e27`, `ee246b5`. Tests unexecuted.

> **NPC inventory persistence — 2026-11-15:** Atomic validated backup rotation, damaged-primary archival and backup-only save guard added with tests. Commits: `7d7f284`, `57a6306`. Tests unexecuted.

> **NPC life-state persistence — 2026-11-15:** Atomic validated backup rotation, damaged-primary archival and backup-only save guard added with tests. Commits: `0e2c5d6`, `df68782`, `fcbef11`. Tests unexecuted.

> **Living Population identity persistence — 2026-11-15:** Atomic validated backup rotation, damaged-primary archival, and backup-only save guard added with regression tests. Commits: `9c412cc`, `707ed1a`, `9cd58a6`. Tests unexecuted.

> **Atlas backup-only guard — 2026-11-15:** Saving now requires backup-only history to be loaded and validated first; prevents accidental overwrite from an uninitialized store. Regression test added. Commits: `3dedfbe`, `31805d5`. Tests unexecuted.

> **Atlas semantic recovery — 2026-11-15:** Atlas waypoint/discovery persistence now validates domain schemas on primary, backup and replacement snapshots, and recovers semantic corruption only from a validated backup. Added integration tests and exact archive checks. See active work/snapshot for commits. Tests unexecuted.

> **Shop ledger recovery tests — 2026-11-15:** Added end-to-end purchase/sale tests for syntactically valid but semantically invalid primary snapshots, validated backup recovery, subsequent state transitions and exact damaged-byte archives. Commit `45bcdee`. Tests unexecuted.

> **Shop ledger semantic recovery — 2026-11-15:** Persistence now validates ledger schema on primary, backup and replacement snapshots; semantic corruption can recover only from a semantically valid backup. Atomic temp/backup promotion and corrupt-primary archival are enforced. Shop sale data now validates transaction, amount, unique slots and root structure. Regression tests added. See active work/snapshot for commit SHAs. Tests unexecuted.

> **Atlas discovery validation — 2026-11-15:** Non-section discovery entries now fail closed rather than being silently dropped. Added preservation regression test. Commits: `c63f86f`, `61b9bfb`. Tests unexecuted.

> **Atlas waypoint overflow — 2026-11-15:** Oversized waypoint histories now fail closed rather than truncating and risking data loss. Added a 100,001-record regression test. Commits: `f64c59d`, `40e464f`. Tests unexecuted.

> **Marketplace recovery hardening — 2026-11-15:** Storage paths are rechecked after directory creation and damaged primary preservation now uses atomic move. Existing archive test covers exact bytes. Commit `e1e04c3`. Verification pending.

> **Community backup rotation — 2026-11-15:** Rotation now forces and validates a temporary copy before atomic promotion, with cleanup and regression coverage. Commits: `d01c93c`, `7746ba0`. Tests unexecuted.

> **Tombstone record cap — 2026-11-15:** Record limits now count unique IDs across primary and backup files, including backup-only records. Added unit coverage. Commits: `fa35734`, `f9da3c7`, `e21e4ca`. Tests unexecuted.

> **Configuration backup source-race protection — 2026-11-15:** Backup capture now uses NOFOLLOW_LINKS and verifies source metadata/identity did not change during reading. Commit `16af6ac`. Verification pending.

> **No-follow force channels — 2026-11-15:** Added NOFOLLOW_LINKS to force/durability FileChannel opens across economy, profile, moderation, reward, Spawn Village, dungeon run/lease/return and Event Director stores. Commits: `f92ec45`, `a608655`, `cfd69f0`, `843f6a5`, `e884843`, `4dc98e0`, `d0bf1e1`, `65eeeb5`, `5fd6dff`. Not run.

> **No-follow temp writes — 2026-11-15:** Added NOFOLLOW_LINKS on temp snapshot writes across economy, profile, property, community, Spawn Village and tombstones. Tombstone serialization is now bounded before writing and fully read back before promotion. Commits: `5a09538`, `29adc6b`, `2081a12`, `01b48d2`, `2cc3121`, `d8451c7`, `64ba22d`, `c3cc152`. Tests not run.

> **Economy journal path safety — 2026-11-15:** Added post-directory-creation path recheck and NOFOLLOW_LINKS file channels; tests cover symlinked parents and journal files. Commits: `acf4fad`, `cfb5e40`. Not run.

> **Spawn Village backup-temp path test — 2026-11-15:** Added rejection coverage for symlinked backup temp files before primary creation. Test commit `865fa50`. Not run.

> **Economy path-preflight test — 2026-11-15:** Added coverage that a symlinked backup-temp path blocks recovery before primary archival or external-target changes. Test commit `26eb573`. Not run.

> **Spawn Village path test — 2026-11-15:** Added non-directory ancestor rejection coverage. Test commit `e204bab`. Not run.

> **Tombstone path test — 2026-11-15:** Added coverage for rejecting non-directory ancestor components. Test commit `fd41416`. Not run.

> **Event Director archive guard — 2026-11-15:** Corrupt-primary archive now accepts only regular files or symlinks, never directories/non-regular objects. Source commit `454e7f6`.

> **Journal compatibility test — 2026-11-15:** Added coverage for non-zero opening balances from pre-journal snapshots; later transitions must remain contiguous. Test commit `97fbaff`. Not run.

> **Economy recovery fail-closed tests — 2026-11-15:** Added tests for corrupt primary with no backup and for both snapshots invalid; both original files must remain byte-for-byte unchanged. Commits: `0ca1c54`, `f8ef929`. Tests unexecuted.

> **Profile candidate validation — 2026-11-15:** Normal save and import temp profiles are now read back and validated against the expected player UUID before atomic promotion. Source commit `8f20532`.

> **Tombstone candidate validation — 2026-11-15:** New record temp files are now forced and fully decoded/identity-checked before any backup rotation or primary replacement. Source commit `0eba756`.

> **Event Director recovery — 2026-11-15:** Corrupt primary is now atomically archived before a backup-restored state is saved; added a regression assertion. Commits: `87a3742`, `0561159`. Tests unexecuted.

> **Tombstone archive accounting — 2026-11-15:** Corrupt archives are included in aggregate byte/file-count limits; source commit `b3089c7`.

> **Tombstone missing-primary recovery — 2026-11-15:** Save now recreates a missing primary from a validated backup without attempting to archive a nonexistent file. Source commit `ef349b3`.

> **Blueprint metadata validation — 2026-11-15:** SpawnVillageBlueprintStorage now rejects malformed latest-version types and orphaned version history; tests added. Commits: `db847fa`, `8225c1d`. Tests remain unexecuted.

> **Economy backup validation — 2026-11-15:** Backup candidates are now forced, size/path-checked, parsed and balance-validated before atomic promotion; temp files are cleaned after failure. Startup validates all primary/backup/temp paths before recovery. Commits: `79fd4f0`, `17600ec`, `80c21c8`. No tests added in this follow-up.

> **Native economy damaged-primary preservation — 2026-11-15:** Corrupt snapshots are now archived by atomic move only after a verified backup is confirmed; without a verified backup the original primary remains untouched. Replacement candidates are parsed and balance-validated before promotion. Commits: `befcf90`, `667f9fa`, `339e049`. Tests unexecuted.

> **Property/profile backup durability — 2026-11-15:** PropertyDataStore archives damaged primaries via atomic move and validates temp snapshots before promotion. PlayerProfileStore now rotates backups through forced/validated backup temp files for saves and imports, and archives corrupt regular primaries. Commits: Property `04b181a`/`79d6243`; Profile `dcf330f`/`52d380d`. Tests remain unexecuted.

> **Dungeon store recovery preservation — 2026-11-15:** DungeonRunStore, DungeonInstanceLeaseStore and DungeonInstanceReturnStore now atomically archive damaged primaries before validated backup repair. Added recovery assertions. Commits: Run `276867e`/`fc734df`; Lease `fefe030`/`7f053dd`; Return-point `323991c`/`bd47acb`. Tests unexecuted.

> **Community/moderation recovery preservation — 2026-11-15:** Both stores now preserve corrupt primary files under unique archive names before backup restore; symlink primaries are moved as links, never followed. Tests cover archive presence and symlink recovery. Commits: Community `4b9b856`, `e335b4a`, `f597c66`; Moderation `3234c5e`, `12e596a`, `4b27571`, `068d4e1`. Tests not executed.

> **Tombstone recovery preservation — 2026-11-15:** Validates primary identity, preserves corrupt primary to a unique archive via atomic move, and retains the verified backup before writing a recovered record. Source commit `a84b4dd`. Test/build verification remains pending.

> **Tombstone backup durability — 2026-11-15:** Previous tombstone records are now copied to a dedicated temp, forced, validated and atomically promoted to backup; corrupt-primary replacement requires a validated backup. Backup temp files are included in aggregate accounting. Source commit `0c04d7d`. No build/test verification yet.

> **Reward ledger recovery preservation — 2026-11-15:** Corrupt regular primaries are now atomically archived before backup-based replacement; added a regression assertion. Commits: `3ff8bb8`, `e5367c7`. Tests unexecuted due runner allocation blocker.

> **Ledger persistence hardening — 2026-11-15:** ModerationStore and RewardTransactionLedger now use forced temporary snapshots/backup candidates and atomic-only replacement; non-atomic fallbacks removed. Moderation backup rotation no longer copies directly over the good backup. Tests added for symlinked moderation/reward backup-temp paths. Commits: `dcaf8ad`, `8f11465`, `03b2fb9`, `93fbfb9`, `f6572ef`. Tests not run due GitHub runner allocation failure.

> **Atlas YAML persistence — 2026-11-15:** Replaced non-atomic move fallback with fail-closed atomic-only replacement, forced primary/backup temporary files, rechecked parent safety after creation and archived damaged primaries via atomic move. Commits: `5848ff4`, `c37aa46`. Existing Atlas persistence tests remain unexecuted due runner startup failure.

> **Spawn Village blueprint persistence — 2026-11-15:** Replaced silent empty-config loading and non-atomic fallback writes with bounded, validated primary/backup recovery and atomic-only persistence. Corrupt primaries no longer overwrite good backups; missing primary can restore from backup; both invalid fail closed. Added storage tests. Details: `SpawnVillageBlueprintStorage`; source/test commits `173d00c`, `9103138`, `2984363`, `f1e35df`, `d886b1b`, `2f008a4`, `5913bec`. Tests authored, not run due CI runner allocation failure.

> **Tombstone path safety — 2026-11-15:** Added ancestor-wide no-follow validation for tombstone directories and record/backup/temp paths. Tests cover symlinked ancestors/files and non-regular record targets. Commits: `61bc975`, `87200d4`, `f090cb2`. Tests authored, not executed due runner startup failure.

> **Economy storage path hardening — 2026-11-15:** Added ancestor-wide symlink/non-directory checks before native economy directory creation and no-follow snapshot file validation. Test confirms a symlinked parent is rejected without creating files under its target. Commits: `cc67956`, `07a220b`. Tests authored, not run due GitHub runner startup failure.

> **Journal chain enforcement — 2026-11-15:** Journal append now rejects non-contiguous account before-balances before disk write; recovery validates full history before tail repair. Tests cover no-write rejection and persisted chain corruption. Commits: `e6bbe55`, `d72e6fc`. Tests authored, not executed due runner startup blocker.

> **Economy journal integrity update — 2026-11-15:** Startup now validates per-account transition continuity across the complete journal before replay; concurrent-deposit integration coverage verifies serialised writes and restart recovery. Commits: `d8234b9`, `50a4eab`, `bec7acb`, `965e93c`, `e26aa21`. Tests authored, not executed due GitHub runner allocation blocker.

> **Native economy provider recovery coverage — 2026-11-15:** Added integration tests for replaying journal entries into a missing snapshot, fail-closed snapshot/journal balance conflicts, and backup restore plus journal-tail replay. Source/test commits: `3beb30b`, `df3739e`. Tests are authored but unexecuted because GitHub Actions runner allocation is failing before job steps.

> **Task registry cleanup — 2026-11-15:** `ModuleContext.cancelTask(BukkitTask)` now releases registrations immediately when module-owned repeating work is cancelled early; Spawn Village and Survival callers updated. Added cancellation/failure lifecycle tests. See module audit commit `e58c41e1c9e9850d68aa79d2a10a44146a4a20e4`. Build/test verification remains blocked by GitHub runner startup failure.

> **Service scheduler ownership — 2026-11-15:** Corrected direct Bukkit scheduler bypasses in five module-owned services by routing delayed/sync work through ModuleContext. Details and commits: `docs/V1_MODULE_DEPENDENCY_TASK_OWNERSHIP_REVIEW_2026-11-15.md` (commit `5a3e59ccda89ef166cc21f3e307daaf200764ecb`). Targeted scan only; not a complete 446-file scheduler search. CI runner startup blocker remains; no build/test result available.

> **Module audit update — 2026-11-15:** Scheduler call sites in all 38 module entry classes route through `ModuleContext`; direct scheduler bypasses in service/helper classes outside those entry classes remain to be scanned. Optional service lookups were reviewed; no new required dependency edge identified. See `V1_MODULE_DEPENDENCY_TASK_OWNERSHIP_REVIEW_2026-11-15.md`, commit `4fc5723e8fde23254519d79acddac38bb3d3a881`.
>
> **Verification blocker:** Recent GitHub Actions runs fail before steps/runner assignment (`runner_id: 0`, no logs). This does not establish source compile/test failure; build verification remains pending runner availability.

> **Module lifecycle reliability — 2026-11-15:** Completed one-shot scheduled tasks now release their cleanup handles from `ModuleContext`, preventing completed delayed tasks from accumulating until plugin shutdown. Pending tasks remain module-owned and are cancelled on shutdown. Commits: `fd62db8`, `044dfff`, `4e9d7bc`. MockBukkit tests authored, not executed.

> **Reliability batch — 2026-11-15:** Tombstone inventory-fit simulation extracted and covered by focused unit tests. Native economy balance/mutation access now shares the transfer monitor. Startup now verifies snapshot balances against final journal balances for all touched accounts. Commits: `10bdea1`, `1973889`, `b590988`, `00fd21f`, `cb76d10`, `abafcb4`, `9ed12ae`, `599d05f`, `773b422`. Tests authored only; not executed. Full service-level tombstone persistence/claim/restart harness and provider restart/failure-injection integration tests remain open.

> **Module dependency inventory update — 2026-11-15:** Completed the declared required-module dependency table for all 38 modules registered in the current bootstrap. Audit commit `f975b203dd7249040a0ec0af454295d0dad84de0`. Remaining: compare direct module/service lookups against the graph and perform a repository-wide scheduler ownership scan; no dependency declarations were changed.

> **Module task ownership checkpoint — 2026-11-15:** Fixed Trade escrow cancellation retries to use the owning `ModuleContext` rather than scheduling directly through Bukkit. Commits: `e0f6bf466da52b814d96e44182c9cec06ba24715`, `01b63f11403b46392693df529ec6269d17118290`. Added focused dependency/task ownership review `docs/V1_MODULE_DEPENDENCY_TASK_OWNERSHIP_REVIEW_2026-11-15.md` (commit `614374a9079f3efac66542b12a1d52d8ce8c29ce`). Full module inventory remains open; Trade stays gated off.

> **Economy journal compaction design — 2026-11-15:** Added crash-safe checkpoint/compaction design at `docs/V1_ECONOMY_JOURNAL_CHECKPOINT_COMPACTION_DESIGN_2026-11-15.md` (commit `7c832671d7bd4ba27ec2cba0e5273c14608325ee`). Design only; current journal remains append-only and fail-closed at 64 MiB. No truncation, rotation, data migration or production operation. Implementation is explicitly gated on generation/sequence format, durable idempotency preservation, checkpoint digests and crash-injection acceptance.

> **Economy journal strict-decoding update — 2026-11-15:** Added strict UTF-8 decoding for transaction IDs and transfer-change payloads; malformed encoded data now fails closed. Added a checksum-valid malformed-UTF-8 recovery regression that asserts no file mutation. Commits: source `9c840f6fa754f0ea1c7e4a50bb3da1e8c9ec287d`, test `05e85a8711b184638d1e6e01e879f0eaa63d6e05`. Authored only; not run. No journal format change or compaction introduced.

> **Journal recovery regression update — 2026-11-15:** Added coverage proving complete checksum corruption followed by a torn tail fails closed without truncating the original bytes. Commit: `4fe581065dd05b6a96754625b6e5cdfbfd4fde60`. Authored only; not run. Native economy provider integration tests and safe journal checkpoint/compaction remain open.

> **Source-session checkpoint — 2026-11-15:** Added tombstone access boundary/extreme-clock regression tests and economy journal duplicate/conflicting replay recovery tests. Commits: `c9f95b2de85047939f76b0eb9139e96acb2069c9`, `255a023b9441a9379d9f1cd6ac56fa9a157f7fe7`. Authored only; not executed. Service-level tombstone storage/claim/restart tests and native economy provider integration tests remain open. See [Active Work](ACTIVE_WORK.md) and [Platinum Core V1 Snapshot](PLATINUM_CORE_V1_SNAPSHOT_2026-11-15.md). Latest documentation checkpoint before this backlog update: `f792a62d00acf48839ccb1d717e52f7404203e32`.

> **Reliability queue rebaseline — 2026-11-15:** The V1 reliability repair batch is merged into `feature/standalone-core` at source baseline `807329afc82a640aad16f29045f2f2d519f61917`. Follow [Platinum Core V1 Snapshot](PLATINUM_CORE_V1_SNAPSHOT_2026-11-15.md) for the current priority order: tombstone service/recovery tests; native economy provider integration tests; safe journal checkpoint/compaction design; module dependency/task ownership review; persistence consistency across Community/Property/Marketplace/Shop/Trade; command/menu/cross-system tests; remaining subsystem audits; gradual large-class extraction. Do not create new branches. Build/test verification remains unverified; do not enable gated features or deploy.

> **Current execution authority — 2026-11-14:** Follow [Overnight Source-Build Roadmap](OVERNIGHT_BUILD_ROADMAP_2026-11-14.md) for the current phased/batched order and uninterrupted source-session rules. The immediate next approved work is Emergency Respawn and Permanent Tombstones: only the tombstone owner can retrieve contents for 10 minutes, public retrieval is allowed after that, and tombstones do not automatically expire. Consolidated JAR verification is deferred until the Owner reopens that gate. Existing minigame/dungeon expansion remains on hold.

# PlatinumBridge Implementation Backlog

This backlog translates the product specification into dependency-aware work packages. Batch 0 repository navigation/hygiene and the current Batch 1 diagnostics safety tranche are complete in source. Continue remaining work in dependency order; risky data changes, merges, releases and live operations still require Owner approval.

## Priority legend

- **P0 — Foundation blocker:** required before dependent feature work.
- **P1 — First product slice:** required for a reliable initial playable platform.
- **P2 — Expansion:** builds on stable shared services.
- **P3 — Future/optional:** advanced systems or separate content.

## EPIC 0 — Existing project audit (P0)

### PB-0001 — Repository and source inventory
**Depends on:** none.  
**Tasks:** map source packages/classes, commands, permissions, listeners, tasks, mechanics, integrations, resources and tests.  
**Acceptance:** inventory links every current source area to a responsibility and identifies unknowns.

### PB-0002 — Build and runtime baseline
**Depends on:** PB-0001.  
**Tasks:** compare Gradle/Maven, wrapper, dependencies, Java, Paper API, plugin descriptor and CI workflow.  
**Acceptance:** one reproducible baseline command and captured output; target matrix proposal; no unapproved build-file deletion.

### PB-0003 — Dependency, JAR and licence register
**Depends on:** PB-0001.  
**Tasks:** inventory `libs/`, identify origins, licences, versions, compile/runtime use and redistribution conditions; inspect third-party reference repositories.  
**Acceptance:** every artefact marked verified, restricted, unknown or unused; no unclear artefact bundled/copied.

### PB-0004 — Configuration, player-data and server-folder audit
**Depends on:** PB-0001.  
**Tasks:** map config keys, reload semantics, file/database writes, tracked `server/` content, backups and migration risks.  
**Acceptance:** data/config ownership and retention map; no data modified.

### PB-0005 — Integration and feature-parity matrix
**Depends on:** PB-0001, PB-0003.  
**Tasks:** inspect actual adapters and live plugin inventory; map capabilities to native modules; mark optional/required and migration order.  
**Acceptance:** no assumption that a repository JAR equals an installed plugin; every migration has parity and rollback criteria.

### PB-0006 — HUD/UI channel ownership audit
**Depends on:** PB-0001, PB-0005.  
**Tasks:** inspect SimpleScore, AuraSkills, EliteMobs, CelestCombat, menus, chat formatters, holograms, tab/nametag and Java/Bedrock output.  
**Acceptance:** channel matrix names current owner, contributors, collision, desired coordinator and migration gate for every channel.

### PB-0007 — Phase 0 architecture report
**Depends on:** PB-0002 through PB-0006.  
**Tasks:** consolidate service dependency graph, source reuse plan, risk list, target runtime and first vertical slice.  
**Status:** completed for the current repository audit pass; retained assets and unresolved provenance are documented.

## EPIC 1 — Platform foundation (P0)

### PB-0101 — Deterministic bootstrap and lifecycle
**Status:** source implementation present; focused tests added; build/runtime evidence pending.
- Ordered service construction and readiness.
- Dependency validation and cycle detection.
- Safe partial failure and reverse-order shutdown.
- Listener/task/command/provider cleanup.
- Startup summary with optional adapter status.
**Acceptance:** repeated enable/disable and missing-dependency tests pass; no duplicate registration.

### PB-0102 — Configuration schemas and settings registry
**Status:** safety-critical schema and typed developer settings implemented in source; versioned migrations and full UI editor remain open.
- Typed keys, defaults, descriptions, bounds, category, reload policy and permission.
- Versioned migrations and validation.
- File/UI edits share one source of truth.
- Preview/apply/cancel/reset and conflict detection.
**Acceptance:** invalid settings cannot apply; migration/rollback tests pass.

### PB-0103 — Module and service registry
**Status:** module lifecycle, dependency checks and cycle detection implemented in source; versioned service contracts remain open.
- Module manifests, required/optional dependencies, capabilities and versioned service contracts.
- Explicit lifecycle scopes.
- No circular dependency or private cross-module storage access.
**Acceptance:** module dependency graph is validated and diagnostics explain unavailable capabilities.

### PB-0104 — Scheduler, threading and internal events
**Status:** module task ownership and guarded listener boundaries implemented in source; broader async/threading policy remains open.
- Main-thread versus async boundaries.
- Bounded queues, cancellation, timeout and lifecycle ownership.
- Typed events with controlled dispatch.
**Acceptance:** no blocking storage/network I/O on tick thread; shutdown cancels module work.

### PB-0105 — Player profile and persistence
- UUID identity and profile lifecycle.
- Repository interfaces and schema migrations.
- Cache consistency and safe writes.
- Backup/export/restore.
**Acceptance:** restart, migration, backup and restore tests pass without profile loss.

### PB-0106 — Permissions and security policy
**Status:** named admin/developer capability registry implemented in source; full role matrix and negative runtime tests remain open.
- Role/capability permissions and contexts.
- Owner/admin/developer/moderator/player scopes.
- Sensitive action confirmation and reason capture.
**Acceptance:** negative permission tests prove developers/moderators cannot exceed grants.

### PB-0107 — Audit and diagnostics
**Status:** initial diagnostics, health monitoring, audit-failure reporting and operator dashboard implemented in source; tests added, execution pending.
- Actor/target/reason/before-after/action ID/outcome.
- Structured logs, redaction, health and diagnostics.
**Acceptance:** sensitive actions are traceable; secrets are not logged.

## EPIC 2 — First playable vertical slice (P1)

### PB-0201 — Progression and reward contracts
- XP/level curves, reward calculation, eligibility, cooldown and idempotency.
- Integration providers use shared contracts.
**Acceptance:** one action grants progression/reward exactly once, including retry/restart test.

### PB-0202 — Item registry
- Namespaced stable IDs, definitions, metadata, validation and serialization.
**Acceptance:** registered item survives restart and resolves correctly after content schema validation.

### PB-0203 — First player UI integration
- Player status/profile view, contextual notification and one HUD contribution.
- UI requests route through coordinator contract.
**Acceptance:** no module sends directly to a managed HUD channel.

### PB-0204 — Vertical slice integration
- Profile → action → progression → reward → item → UI → persistence → audit.
**Acceptance:** full staging test and recovery evidence.

## EPIC 3 — Economy and commerce (P1)

### PB-0301 — Wallet/currency/ledger.
### PB-0302 — Atomic transaction service and idempotency.
### PB-0303 — Shop catalogue and buy/sell flows.
### PB-0304 — Player trade/escrow and auction lifecycle.
### PB-0305 — Admin economy inspection and audited adjustment.

**Epic acceptance:** no duplicate money/items under retry, disconnect, concurrent purchase or restart; ledger reconciles.

## EPIC 4 — Unified UI/HUD (P0 foundation, P1 delivery)

### PB-0401 — Channel ownership and contribution manifest
Every module declares channel, priority, context, expiry, audience and fallback. Coordinator owns renderer lifecycle.

### PB-0402 — HUD arbitration and composition
Single sidebar renderer, action-bar composer, boss-bar coordinator, title queue, tab/nametag policy, chat pipeline and world-display registry. No last-writer-wins.

### PB-0403 — Menu/session framework
Shared navigation, session state, input validation, pagination, search, permissions and close/back behaviour.

### PB-0404 — Preferences, themes and accessibility
Presets, per-element visibility, safe layout limits, localisation, reduced effects and Java/Bedrock fallback.

**Epic acceptance:** each managed channel has one effective owner; collision diagnostics, priority and expiry tests pass; migration is reversible.

## EPIC 5 — Gameplay modules (P2)

- PB-0501 Gathering and resource regions.
- PB-0502 Skills, jobs, attributes and specialisations.
- PB-0503 Combat, abilities and player protection.
- PB-0504 Equipment, enchantments, crafting and upgrades.
- PB-0505 Entities, elites, bosses and loot.
- PB-0506 Quests, dialogue, achievements and collections.
- PB-0507 Pets, companions and mounts.
- PB-0508 Parties, guilds, friends and reputation.
- PB-0509 Dungeons, arenas, bounties and dynamic events.
- PB-0510 Housing, towns, claims and world rules.
- PB-0511 Moderation, reports, appeals and staff tooling.
- PB-0512 Optional survival systems and seasons.

Every module must declare dependencies, content IDs, permissions, settings, persistence, events, HUD/menu contributions, performance budget, tests and rollback.

## EPIC 6 — Content packs and multi-server (P2/P3)

- PB-0601 Server profile schema and validation.
- PB-0602 Namespaced content registry and content schemas.
- PB-0603 Content pack manifest, dependency resolution and preview.
- PB-0604 Harmless test pack and disabled-by-default isolation tests.
- PB-0605 Separate profile/data namespace and backup/restore.
- PB-0606 Safe disable/re-enable and pack version migration.
- PB-0607 The 5 Sleeves canon source register and approved content plan.
- PB-0608 Dedicated 5 Sleeves staging profile and content pack.

**Acceptance:** normal Platinum profile loads no Sleeves player-facing content; separate server loads approved content without forking core code; disable/re-enable preserves pack-owned data.

## EPIC 7 — Release and migration (P0 controls, P3 execution)

- PB-0701 Feature-parity matrix and data migration plan per replaced plugin.
- PB-0702 Performance, security, exploit and compatibility testing.
- PB-0703 Restore and rollback rehearsal.
- PB-0704 Release artifact, checksums, release notes and operator guide.
- PB-0705 Owner-approved staged plugin retirement and deployment.

**Acceptance:** explicit release sign-off, tested rollback and no unapproved production change.

## Work package template

For each task record:
- Goal and non-goals.
- Dependencies and service contracts.
- Exact files/classes/config/data touched.
- Permissions and security impact.
- UI/HUD channel contribution.
- Migration/compatibility impact.
- Tests and acceptance evidence.
- Performance considerations.
- Rollback/recovery.
- Branch and commit.

Do not start dependent gameplay modules until their shared contracts and test harness exist.
## Immediate active work — private test candidate stabilisation (2026-11-09)

The older epics remain useful for expansion, but they are not the immediate work order. The current branch already contains source implementations for several systems. Follow this evidence-first sequence before adding another large feature.

### PB-RC01 — Build and package verification (release evidence)
- Run the clean Gradle test/build against the declared Java/Paper target when a build environment is available.
- Inspect test reports, plugin descriptor, packaged resources, dependency contents and SHA-256.
- Record the exact source commit associated with the artifact.
- **Acceptance:** successful clean build, passing test reports, retrievable JAR and checksum. This is a release gate, not a prerequisite for continuing source implementation.

### PB-RC02 — Bootstrap and module readiness (P0)
- Audit construction, registration order, required services and shutdown.
- Add readiness states and reason strings: ENABLED, DISABLED_BY_CONFIG, UNAVAILABLE_DEPENDENCY, FAILED_STARTUP.
- Keep independent modules available when an optional module fails.
- **Acceptance:** startup smoke tests, null/dependency guards and deterministic shutdown.

### PB-RC03 — Nether Star menu release audit (P0)
- Inventory each menu page, slot, handler, permission and destination.
- Preserve current layout; route routine player actions through the Nether Star.
- Replace incomplete actions with non-clickable Coming soon/Disabled states.
- Verify item recovery, drop/death/respawn, drag/click boundaries and full inventory.
- **Acceptance:** no dead click, empty destination, permission bypass or menu-item duplication in the acceptance checklist.

### PB-RC04 — Core data and progression hardening (P1)
- Test profile create/load/save/quit/restart and corrupt-file behaviour.
- Add XP event cooldowns/anti-farm and validate progression bounds.
- **Acceptance:** restart and repeat-event tests pass; no lost or duplicated progression.

### PB-RC05 — Economy and shop transaction hardening (P1)
- Add durable transaction IDs/journal and idempotent buy/sell flows.
- Verify item delivery, inventory capacity, rollback, Auto-Sell Chest ownership and spawner anti-farm.
- Add quantity/confirmation and receipts to the player GUI.
- **Acceptance:** retry, disconnect and restart cannot duplicate currency or items.

### PB-RC06 — Durable player trade (P1; feature disabled until complete)
- Persist escrow before acknowledging an offer change.
- Recover/cancel/refund in-progress trades after restart.
- Add atomic two-account currency transfer only after transaction gateway is durable.
- **Acceptance:** two-player tests for accept/decline/cancel/modify/confirm/disconnect/restart/overflow; no lost or duplicated items.

### PB-RC07 — Survival and combat verification (P1)
- Test thirst/stamina/temperature/injury/medical treatment and event lifecycle.
- Add jump/swing stamina costs only with configurable safe handling.
- Verify Blood Moon/Acid Rain damage, armour protection, cleanup and restart state.
- **Acceptance:** reproducible tests and documented balance defaults; unimplemented hordes/supply drops remain Coming soon.

### PB-RC08 — Private candidate handover (P1)
- Produce release notes, checksum, fresh-server instructions, known limitations and rollback.
- Do not tag, publish or deploy until Owner reviews the artifact and explicitly approves.
- **Acceptance:** private test candidate passes the Release Readiness gates.


### PB-RC09 — Verify GUI module availability and test access (P0)
- Main Nether Star destinations must reflect module state and required services.
- Developer test grants must require the relevant modules and permissions.
- Unavailable modules must not leave active-looking click paths.
- **Acceptance:** disable one module at a time in a disposable test profile; the main menu clearly marks only dependent pages unavailable and unrelated pages remain usable.


### PB-RC10 — Auto-Sell Chest integrity (P0)
- Register owner-only break/reclaim protection as a real Bukkit event handler.
- Prevent explosions, fire and pistons from destroying or moving registered chests.
- Preserve exact contents and ownership during reclaim; verify registry cleanup.
- **Acceptance:** Paper runtime tests for owner/non-owner, explosion, fire, piston, hopper, restart, and inventory restoration.

### PB-RC12 — Nether Star access-item binding (P0)
- Keep the menu key bound to the player's inventory and prevent it being stored or transferred into containers.
- Cover cursor swaps, drag, shift-click, creative inventory, hoppers, pickups, death and respawn.
- **Acceptance:** key remains singular and accessible after container interaction, relog, death/respawn and full-inventory scenarios; `/menu` remains the fallback.


- Auto-Sell Chest placement now rejects chest adjacency that would create a double chest, including an ordinary chest being placed beside an existing Auto-Sell Chest.


## Completed V1 persistence follow-up — 2026-11-15

- [x] RewardTransactionLedger primary snapshot temp writes now use a forced `FileChannel` opened with `NOFOLLOW_LINKS` before semantic validation and atomic promotion.
- [x] Add regression coverage for a symlinked primary temp path and preservation of its external target.
- [ ] Execute the new regression test and full Gradle test/build suite when a usable CI runner or authorised local build environment is available.
- [ ] Continue auditing remaining storage writers for check-then-open symlink gaps and interrupted recovery transitions.
