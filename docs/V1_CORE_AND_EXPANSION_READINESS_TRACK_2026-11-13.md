# PlatinumBridge V1 — Core and Expansion Readiness Track

**Date:** 2026-11-13  
**Repository:** `platinumsoundz/PlatinumBridge`  
**Working branch:** `feature/standalone-core`

## 1. Purpose and direction

V1 should continue through small, self-contained improvements while preparing the shared infrastructure and core systems for future expansion. This is not a smaller replacement V2 roadmap and does not cancel or reduce any previously requested features.

Priorities:
- complete approved small V1 upgrades;
- harden shared lifecycle, permissions, persistence, configuration and UI foundations;
- preserve existing features rather than rebuilding them from archive snapshots;
- clearly distinguish source completion from runtime/release verification;
- defer large gameplay expansions until the foundations they depend on are ready.

## 2. Setup/source completion baseline

- **B1–B39:** original setup/source-hardening sequence complete in source.
- **B40:** protected setup transaction executor complete in source.
- **B41:** final source/readiness audit complete in source.
- The tracked sequence is **B1–B41: 41/41 source batches complete**. B40–B41 are recorded under V2-08 protected setup work, not as V1-only features.
- **B42** is a later V2-08 closeout/readiness document consolidating B40–B41; it is not an unfinished implementation batch and does not change the historical B1–B41 count.
- Builds, tests, CI, Paper runtime, Java/Bedrock and live-server acceptance remain separate verification gates.

## 3. Owner-requested upgrades already present in active source

An archived snapshot is historical preservation, not a decision to abandon requested features.

| Requested feature | Active-source evidence | Current status |
|---|---|---|
| Equipment Mastery | `EquipmentMasteryModule`, registration, menu and configuration | Implemented in source; balance/runtime acceptance unverified |
| Tree felling | `GatheringChainService`, axe/natural-leaf checks, bounded chain rules and configuration | Implemented in source; protection/performance acceptance unverified |
| Safe vein mining | `GatheringChainService`, pickaxe/sneak checks, bounded connected-ore rules and configuration | Implemented in source; protection/performance acceptance unverified |
| Woodcutter | Profession source and configuration entries | Present in active source; catalogue/reward parity still needs reconciliation |
| Forager | Profession source and configuration entries | Present in active source; catalogue/reward parity still needs reconciliation |

Reconcile unique archive work against active source and the universal feature register. Import only missing, reviewed improvements; do not wholesale merge archived implementations or label requested work abandoned.

## 4. Completed V1 command and identity work

### CMD-01 — command roots and routing

**Source complete; runtime registration unverified.**

- `/population` is a direct root routed through the existing population handler.
- `/platinum:menu` is the preferred short namespaced alias, registered with collision protection.
- `/platinum-core:menu` is the plugin's automatic namespace.
- `/platinum-core-v1:menu` remains a collision-checked compatibility alias.
- `/grave` and `/tombstones` are declared roots sharing one handler.
- Tombstone commands support owner listing, paginated public listing, UUID retrieval and permission-gated read-only recovery review.

### CORE-01 — plugin identity compatibility

**Source complete; next-enable migration unverified.**

- `plugin.yml` now uses `name: platinum-core`.
- On next enable, `plugins/platinum-core-v1` is moved intact only if the new folder is absent or empty.
- If both old and new folders contain data, startup stops safely and preserves both; no automatic merge or overwrite is attempted.
- All identified plugin-derived persistent-data keys use the stable `platinum-core-v1` namespace helper, preserving existing metadata for items, sleeves, companions, vehicles, spawners, equipment mastery, survival/event markers, mob profiles/behaviours, population NPCs/actions, menus, encounter/dungeon state, trades, spawn-village tools, property furniture, forge/shop markers and tombstones.

## 5. ER-01–ER-05 — Emergency Respawn and Permanent Tombstones

**Source complete; runtime/gameplay acceptance unverified.**

- A confirmed Emergency Respawn menu flow causes a genuine player death; cancellation does not change health or inventory.
- Death drops are saved to durable UUID-owned YAML records before vanilla drops are cleared. If persistence fails, vanilla drops remain untouched.
- The owner has exclusive retrieval for the first **10 minutes**; public access begins after that window.
- Tombstones have **no automatic expiry**.
- A protected chest marker and adjacent sign show the player's account name, death cause and date/time. Right-clicking either opens the tombstone view.
- If no safe location in an already-loaded chunk is available, the durable virtual record remains accessible by UUID.
- Owner/public lists are paginated; retrieval supports individual stacks and claim-all.
- Claim intent is persisted before delivery. Ambiguous interrupted claims are locked for read-only operator review and are never automatically replayed.
- Marker protection covers ordinary breaking, fire, explosions, piston movement, fluid flow and hopper transfer. Virtual tombstone clicks/drags are blocked.
- Feature gates default off until a disposable-server acceptance pass.

The YAML record is the sole item authority; the physical chest is only a marker. Manual reconciliation remains necessary for ambiguous interrupted claims.

## 6. V1 Core Readiness slices

These are small infrastructure-first slices that prepare V1 for expansion without duplicating the V2 catalogue.

| V1 slice | Focus | Current source status | V2 alignment |
|---|---|---|---|
| CORE-01 | Plugin identity, PDC namespace and data-folder compatibility | **Complete (unverified)** | CMD-01; V2-04G |
| CORE-02 | Death-recovery source review and acceptance documentation | **Source/spec complete; runtime acceptance pending** | ER-01–ER-05; V2-03D |
| CORE-03 | Module listener/task/service ownership, startup rollback and shutdown | **Complete (unverified)** | V2-02C3 |
| CORE-04 | Stable feature IDs, independent gates, dependency/readiness reasons | **Foundation present and reviewed; no new batch required** | V2-02D |
| CORE-05 | Store-by-store persistence, backup, corruption and interrupted-transaction matrix | **Source matrix complete; targeted atomic-write hardening complete; recovery/fault-injection acceptance pending** | V2-03D |
| CORE-06 | Command/menu/listener/service permission and capability matrix | **Source cross-reference and permission catalogue coverage complete; runtime acceptance pending** | V2-04G |
| CORE-07 | Safe configuration prepare/apply/rollback; restart-required fallback | **Source contract reviewed and hardened; runtime acceptance pending** | V2-04E2 |
| CORE-08 | UI/HUD ownership, inventory safety, accessibility and localization | **UI ownership, inventory safety, accessibility defaults and localization foundation complete; translation/runtime acceptance pending** | V2-06C3, V2-06D2, V2-06E2 |
| CORE-09 | Read-only server-profile preview and first-run setup design | **Preview, per-setting approval, transaction journal and recovery foundation source-complete; wizard/profile scope and runtime acceptance pending** | V2-02C2, V2-07B1 |
| CORE-10 | Optional player onboarding, profile import/export and reversible setup recovery | **Optional onboarding and same-UUID profile transfer source-complete; setup recovery integrated with CORE-09; runtime acceptance pending** | V2-07B2, V2-07B3 |
| CORE-11 | Public API/content extension contract and compatibility inventory | **API v1/events/content contract source-reviewed and hardened; third-party compatibility acceptance pending** | V2-04F, V2-26 |
| CORE-12 | Release evidence, Paper compatibility and Java/Bedrock capability matrix | **Target/evidence matrix complete; all build, runtime, Java/Bedrock and release gates unverified** | V2-27 |

### CORE-03 — module lifecycle

Existing dependency-ordered startup, isolated module failure, reverse-order shutdown and tracked resource cleanup were reviewed. Source hardening now registers listener cleanup before Bukkit listener registration, guards scheduled callbacks with a context-wide active gate, and makes module-state lookup safe for null/blank IDs. Existing source tests have not been run.

### CORE-04 — feature readiness

The existing registry provides atomic feature declaration registration, stable IDs, independent config paths, cross-module dependencies, cycle/missing-dependency blocking, immutable readiness snapshots and human-readable block reasons. Existing source tests have not been run.

### CORE-05 — persistence and audit

- Existing bounded/backup-aware stores include profiles, community, properties, Atlas, shop ledgers, population identity/behaviour/inventory/life-state, economy journals, tombstones and setup transactions. Their recovery rules differ; do not assume one store's policy applies to another.
- The [V2-03C2 cross-store recovery audit](PLATINUMBRIDGE_V2_03_BATCH_03_RECOVERY_AUDIT_2026-11-12.md) already inspects Marketplace, Shop, Trade, Guild Bank, Forge, Property and profile-reward crash boundaries. V2-03C3 adds selected typed transaction-ID adoption without changing stored IDs; V2-03C4 adds recovery-test source. Full fault-injection and restart acceptance remain unverified.
- Audit logging now uses bounded JSONL storage: 64 MiB per segment, up to 32 segments per UTC day, 64 KiB per record, path/symlink checks, forced append writes, rollback to the prior file length on caught write failure, startup repair of an incomplete final line, and the same tail repair before a later append retry.
- Audit record fields are bounded before queueing. The audit module fails closed if existing log segments cannot be safely recovered.
- Audit writes are still batched on the server thread every 20 ticks. A sudden process/power loss can lose records accepted into memory but not yet flushed; `record()` means queued, not synchronously durable. This limitation is explicit.
- Focused audit storage tests were authored but not run. Full store-by-store corruption/crash matrix remains open.

### CORE-05 — cross-store persistence and recovery matrix

The full store-by-store source matrix is recorded in [CORE-05 Persistence and Recovery Matrix](CORE_05_PERSISTENCE_RECOVERY_MATRIX_2026-11-13.md). It covers profiles, native economy, marketplace, shop orders/sales, player trade, Guild Bank, Forge, community, properties, Living Population identity/inventory/life state, resource extraction, tombstones, protected setup and audit logging.

Targeted hardening in this pass forces profile, property and Living Population identity snapshots before atomic replacement and removes non-atomic replacement fallbacks from profile, property, community, marketplace, shop and Living Population identity persistence. Existing extraction/setup journals already fail closed; NPC inventory/life-state and tombstone persistence already require atomic replacement. No data format, transaction ID or existing player data was changed.

The matrix makes the important limitations explicit: cross-store exactly-once is not claimed; ambiguous item delivery remains manual-review; Guild Bank still needs durable request identity across reconnects; Forge compensation can fail independently; audit events are queued and flushed every 20 ticks, not synchronously durable. Source matrix complete; all fault-injection/restart/runtime acceptance remains pending. No tests/builds were run.

### CORE-06 — permissions and capabilities

Central capability IDs now cover tombstone recovery review, VIP Ender Chest, World Atlas, the seven Living Population base permission nodes and all 29 built-in friendly-NPC action permissions. Grave/population command gates, VIP/Atlas menu gates and the NPC interaction menu use the capability service; unknown action permissions fail closed. Tests for dedicated permission mapping and isolation were authored but not run. Remaining work is a cross-reference of other command roots, menus, module listeners and third-party protection adapters.

### CORE-06 — permission and capability cross-reference

The source cross-reference is recorded in [CORE-06 Permission and Capability Matrix](CORE_06_PERMISSION_CAPABILITY_MATRIX_2026-11-13.md). The standard service has 67 named capability IDs; the plugin descriptor declares 46 permission nodes. Individual nodes are covered, with `platinum.moderator` intentionally acting as a composite role over five separately mapped children.

Reviewed routes include `/platinum` staff subcommands, `/menu`, `/population`, `/grave`, `/tombstones`, `/atlas`, privileged menu clicks, NPC actions and first-party property claim checks. Added descriptor-to-capability and all-29-NPC-action coverage tests. Unknown capabilities and unknown NPC permission prefixes fail closed. The current standalone bootstrap does not load third-party gameplay bridges; plugin inventory/legacy adapter inspection is read-only. Real Bukkit permission-group and third-party protection acceptance remains pending. Tests were authored but not run.

### CORE-07 — configuration

Existing `AtomicConfigStore` validates YAML, preserves the previous valid file, bounds size, forces the temporary file and uses atomic replacement where supported. `ConfigSaveTransaction` supports apply/persist/rollback and preserves both original and rollback failures. `ConfigurationEngine` offers read-only previews, refuses general changed-path reloads and limits protected setup reloads to an exact allowlist plus expected snapshot fingerprint. Existing tests have not been run.

### CORE-07 — configuration transaction policy

The source contract is recorded in [CORE-07 Configuration Transaction Policy](CORE_07_CONFIGURATION_TRANSACTION_POLICY_2026-11-13.md). Typed schema validation and safe defaults, parent/child feature gates, read-only previews, changed-path impact, restart-required refusal, setup-only allowlisted reload, transaction fingerprints and in-memory rollback were reviewed.

This pass removed the non-atomic fallback from `AtomicConfigStore` and routed `ConfigurationEngine.saveConfigurations()` through validated atomic storage. No defaults, feature gates or live settings were changed. Existing tests were not run; filesystem/process-crash and disposable-server acceptance remain pending.

### CORE-08 — menu/inventory safety

The main menu uses a holder/page model and stable PDC keys. Its access item is protected against dropping, hand swaps, clicks and storage; drag handling preserves the sell-preview workflow while blocking other top-inventory mutation. Tombstone inventory clicks/drags are blocked. Accessibility, localization and broader UI acceptance remain open.

### CORE-08 — UI, accessibility and localization

The source review and new localization work are documented in [CORE-08 UI Accessibility and Localization](CORE_08_UI_ACCESSIBILITY_LOCALIZATION_2026-11-13.md). Existing owner-scoped UI arbitration, expiry and cleanup, external scoreboard preservation, menu click-time permission checks, protected access-item rules and tombstone inventory safety were reviewed. The Accessibility interface profile's reduced-motion title timing is already wired into UIService.

Added bounded locale catalogue loading with English fallback and safe placeholders. The UI module exposes it, and category tabs/close-menu labels now use localized keys. Added locale/placeholder source tests; no tests/builds were run. Full translation of existing strings and Java/Bedrock client acceptance remain pending.

### CORE-09 — server-profile preview

Existing preview-only profiles cover Survival, RPG, Town & Community, Minigames and Custom. The plan builder accepts explicit proposals against a captured snapshot; plans are immutable and fingerprinted. Individual owner approvals are bound to the exact plan/snapshot and expire after 15 minutes; readiness rechecks current values and spawn constraints. No profile selection applies changes.

### CORE-09 — server setup preview and approval

The command-led setup flow and limitations are recorded in [CORE-09 Server Setup Preview and Approval](CORE_09_SERVER_SETUP_PREVIEW_AND_APPROVAL_2026-11-13.md). Existing source supports read-only profile preview, current/proposed differences, spawn validation, per-setting approvals bound to owner/plan/snapshot, 15-minute expiry, final readiness checks, durable transaction journaling, backup fingerprints, narrow apply allowlist and recovery blocking. This pass hardened the approval store against symlinked parent directories and added a source test (not run).

Profile labels currently describe the preview; they do not infer broad settings. Only the explicit spawn/respawn allowlist is proposed. A polished first-run wizard and wider profile presets remain future work; no runtime apply was performed.

### CORE-10 — onboarding, profile transfer and setup recovery

The implementation is recorded in [CORE-10 Onboarding, Profile Transfer and Recovery](CORE_10_ONBOARDING_PROFILE_TRANSFER_RECOVERY_2026-11-13.md). Added six-step optional onboarding with status/complete/skip/resume commands and persisted profile progress. Added bounded, forced and atomic same-UUID profile export/import; import is staff-only, requires the target offline and unloaded, validates embedded UUID/schema and preserves the existing primary as backup. Exports are stored server-side, not downloaded directly to the client. Cross-account remapping is intentionally unsupported. Setup recovery continues to use the CORE-09 durable transaction journal. Tests authored but not run.

### CORE-11 — public API and content extension contract

The source contract is documented in [CORE-11 Public API and Content Extension Contract](CORE_11_PUBLIC_API_CONTENT_EXTENSION_CONTRACT_2026-11-13.md). Reviewed API v1.0 service registration/unregistration, immutable module/feature/progression snapshots, self/admin progression privacy, synchronous ability/quest/challenge events, and the legacy RewardProvider boundary.

Canonical content now has an explicit supported schema ceiling (1–2), safe bounded YAML loading (1 MiB per file, 5,000 files, symlink/path rejection), duplicate rejection, stable sorted snapshots and a registry frozen after startup loading. Existing content identity mappings remain unchanged. Tests were authored but not run. A separate published API-only artifact and real third-party/Java/Bedrock compatibility acceptance remain open.

### CORE-12 — release evidence and compatibility

The evidence matrix is recorded in [CORE-12 Release Evidence and Compatibility Matrix](CORE_12_RELEASE_EVIDENCE_COMPATIBILITY_MATRIX_2026-11-13.md). Declared target is Paper API 26.1.2 / Java 25, with plugin API floor 26.1 and MockBukkit v26.1.2 for test source. The plugin identity is `platinum-core`, development version remains `0.1.0-test`, and no JAR was produced.

Java client acceptance remains unverified. Bedrock identity safely resolves to `UNKNOWN` without an optional provider; no built-in Geyser/Floodgate adapter or client/resource-pack acceptance is claimed. Folia and Spigot are not declared supported. Build, test, package, Paper boot, migration, persistence, permission, setup rollback, Java/Bedrock and performance gates remain open. Release status is NOT READY. No verification or server action was performed.

### CORE-10–CORE-12

Player onboarding/import-export and reversible first-run recovery remain open. Platinum API v1 and content-definition foundations exist, but extension compatibility acceptance remains open. Release evidence and the supported Paper/Java plus Java/Bedrock capability matrix remain open.

## 7. Full V2 catalogue — preserved, not reduced

The earlier nine-phase view is only a navigation summary. The approved [Universal Modular Platform Master Plan](PLATINUMBRIDGE_V2_UNIVERSAL_PLATFORM_PLAN.md) contains **23 catalogue domains (A–W)**:

A. Core platform and shared foundations  
B. Character, RPG and progression  
C. Combat, abilities and magic  
D. Equipment, weapons, items and crafting  
E. Professions, jobs and gathering  
F. Survival and environment  
G. Mobs, creatures, bosses and ecology  
H. Quests, story and NPCs  
I. World exploration and travel  
J. Dungeons, instances, arenas and challenges  
K. Economy, shops, markets and trading  
L. Social, community, guilds and factions  
M. Land, building and protection  
N. Spawn, onboarding and server setup  
O. Events and changing world state  
P. Interface, presentation and accessibility  
Q. Administration, security and operations  
R. Developer tools, APIs and integrations  
S. World ownership, housing and settlement simulation  
T. World generation and lifecycle  
U. Multiplayer and networked server support  
V. Retention, collections and long-term goals  
W. Server modes and minigame foundations

The [V2 Phases and Batches](PLATINUMBRIDGE_V2_PHASES_AND_BATCHES.md) document contains **V2-00 through V2-27**, plus dependency-driven sub-batches. The [Universal Feature Register](PLATINUMBRIDGE_V2_FEATURE_REGISTER.md) tracks **30 feature families** and their detailed source/acceptance status. This focused V1 readiness track supplements those documents; it does not replace them.

## 8. Operating restrictions

- Source code and documentation only until the Owner changes the instruction.
- Do not run builds, tests, CI or compilation.
- Do not connect to, install on, configure or otherwise change MineKeep or any live server.
- Do not merge, deploy, release, migrate live data or alter player/world data.
- Mark source work **Implemented (unverified)** until the separate verification gate is completed.

## 9. Branch reconciliation and tombstone audit — 2026-11-13

- Active development remains on `feature/standalone-core`; no additional working branches are to be created. `master` is retained as a legacy/reference line and is not the active development target.
- Live comparison found the branches diverged from a common base: `feature/standalone-core` is 552 commits ahead and 35 behind `master` at the audit snapshot. These are commit-history counts, not a feature-completion percentage.
- The master-only file differences are the separate `core/tombstone` persistence/journal/placement/marker foundation and its progress note. The active branch already has the integrated player-facing `TombstoneService` (death capture, menus, item claims, commands, owner/public timing, permanent retention and manual-review locks), so the separate foundation must not be wholesale copied or registered as a duplicate service.
- The master-only foundation did reveal two concrete hardening gaps in the integrated service. Both have now been selectively addressed on this branch: malformed marker PDC values remain protected based on marker-key presence, and tombstone file replacement now fails closed if an atomic move is unsupported instead of falling back to a non-atomic replacement.
- The active service still differs in architecture and limits from the unused foundation (per-record files, 2,000-record cap, 45-stack capture bound, 2 MiB per-file bound). Do not increase limits or replace storage format without a separate migration/compatibility design. Existing tombstone data must remain readable.
- The feature branch's `CORE-04` feature registry/readiness foundation is already present and reviewed. Do not repeat CORE-04 implementation. The focused branch/source cleanup audit is now closed at source/documentation level. The next broad readiness slice is CORE-05 store-by-store persistence/recovery reconciliation; its audit-log hardening is already present, so continue from the outstanding cross-store recovery matrix rather than repeating audit-log implementation.
- No merge, branch deletion/rename, build, test, CI, deployment, release, server or player/world-data operation was performed. Source changes are unverified.


## 10. Cleanup audit closeout — 2026-11-13

- Compared the active branch against `master` by changed files from their common base. The 35 master-only commits at the audit snapshot touch only the separate tombstone foundation, its tests and its progress note; no missing independent gameplay family was identified in those unique file differences.
- Compared the separate master tombstone repository/journal/placement/marker work with the integrated `TombstoneService` on the active branch. The integrated service remains authoritative. The separate implementation was not copied, registered or merged, avoiding duplicate storage and event handling.
- Selectively ported two confirmed hardening corrections to the integrated service: protect marker blocks based on marker-key presence even when UUID data is malformed; fail closed when atomic file replacement is unsupported rather than silently using a non-atomic replacement.
- Corrected the stale roadmap, closeout handover, feature-register, archive-review and release-readiness branch statements. Historical reports are retained and explicitly superseded rather than rewritten as if they had always described the current branch.
- Existing source feature families including Equipment Mastery, tree felling, safe vein mining, Woodcutter and Forager remain in the active-source reconciliation register; no archive candidate was deleted.
- No merge, branch rename/deletion, new branch, build, test, CI, deployment, server operation or player/world-data change was performed.
- **Audit outcome:** no additional master-only gameplay system was found that needs porting before proceeding. The next source-only task is the remaining CORE-05 cross-store persistence/recovery matrix. Runtime verification remains deferred.
