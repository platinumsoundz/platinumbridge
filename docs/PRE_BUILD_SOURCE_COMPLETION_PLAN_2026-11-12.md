# PlatinumBridge — Pre-Build Source Completion Plan

**Review date:** 2026-11-12  
**Branch:** `work/batch-14-and-source-backlog-2026-11-12`  
**Latest reviewed source-code head:** `c1fbd93be649cd15944603f9225d0c88392910db`  
**Purpose:** Reconcile the master feature-gap register with the current source tree and define one consolidated source-completion target before the next full build.

> **Owner scope decision (2026-11-12):** Complete and stabilise the source that already exists; do not broaden the plugin with new feature catalogues or new standalone gameplay systems during this pass. New vertical expansion work listed under P1/P2 (for example a new full SellGUI, currency-enabled trading, wider guild storage/social workflows, new banking journeys and advanced admin casework) is deferred to a later phase. Existing implementations should be connected, corrected, documented and safely disabled where incomplete. This does not waive the current P0 source review, automated test-source coverage, or the later consolidated build and disposable Paper acceptance. Trade remains disabled until its escrow passes restart/duplication acceptance. No build, deployment, merge or release is authorised by this scope decision.

## 1. Owner's build strategy

The Owner wants to avoid repeated feature-by-feature builds. The working strategy is therefore:

1. Complete as much agreed source implementation as practical before the next full build.
2. Reuse and connect existing systems rather than creating parallel services.
3. Keep a single consolidated candidate branch and a single comprehensive verification cycle after source completion.
4. Fix compiler, test, packaging and runtime defects discovered in that cycle together where practical.
5. A correction build may still be necessary after a failure; never claim one build can guarantee zero defects.
6. Do not deploy, merge, release, change MineKeep, migrate live data or edit live configuration without separate explicit approval.

**This document is a source-planning/reconciliation checkpoint. It does not claim that the plugin compiles, that tests pass, or that any runtime behaviour has been accepted.**

## 2. Source evidence reviewed

The current branch contains and the main bootstrap registers first-party modules for:

- Player profiles, abilities, combat, content, items, platform identity and UI.
- Mob profiles/behaviours, audit, economy, shop, skills, character builds and professions.
- HUD, admin settings, sleeves, placeholders, progression gameplay and survival.
- Movement/aerial traversal, forge, player trade, spawn village, community, properties and quests.
- Marketplace, adventure/companions, vehicles and exploration/Atlas.

The source tree also contains dedicated services for the economy journal, marketplace ledger/service, player trade, shop ledgers/catalogue, profile store, community store, guild bank/progression, companion roster, vehicle registry, dungeon run coordination, encounter rules/director, and resource-pack metadata/building.

This is meaningful implementation, but a module/class existing or being registered is not proof that every player journey is complete. The source still needs end-to-end wiring, persistence/recovery, permissions, UI, configuration and runtime acceptance checks.


## 2A. Branch and pull-request consolidation

The current repository audit found 13 branches and seven open PRs. The working source branch is 521 commits ahead of `feature/standalone-core` and 0 behind, but is not merged. PR #3 → #4 → #9 form a stacked build-foundation chain; PR #7 and #8 are diverged historical branches 426 commits behind their base; PR #1 and #2 are older documentation branches behind `master`.

The exact branch list, PR states, ahead/behind counts and recommended reconciliation order are recorded in [Branch and Pull Request Audit](BRANCH_AND_PR_AUDIT_2026-11-12.md).

No PR was merged or closed, and no branch was deleted or force-updated. Do not merge the 521-commit source delta or attempt wholesale merges of #7/#8. Reconcile unique changes first, complete the source pass, then request explicit approval for the target branch and merge sequence. Build/test evidence must be produced against the exact consolidated candidate before release/deployment decisions.

## 3. Consolidated priority plan

### P0 — Complete and connect the existing foundations

These are the first things to finish because other systems depend on them or players can encounter them immediately.

| Workstream | Existing source position | Required source completion before candidate build |
|---|---|---|
| Profiles and persistence | Profile, property, shop, Atlas, community, event, marketplace, economy and reward persistence reject symlinked data paths at audited primary/backup/temp boundaries. Profiles and reward ledgers enforce 16 MiB bounds and bounded backup recovery. | Continue auditing every write path, schema version, migration, quit/shutdown behaviour and offline-player updates. Symlink and size regression test source is committed for the audited stores but remains unexecuted. |
| Module lifecycle/readiness | Safe registration, dependency validation, stable dependency-resolved startup ordering, reverse actual-order shutdown, diagnostics and runtime health monitor exist. All 33 registered modules now have explicit config defaults. | Continue checking every module's enabled/disabled/unavailable/failed reason and ensure failures do not leave clickable dead features or half-registered listeners. Ordering and module-config regression test source is committed but unexecuted. |
| Nether Star menus | Main menu has been reorganised into spaced 54-slot categories. Jobs & Professions is a direct main-menu entry, removed from the Skills page; skill/profession icons and page summaries are more specific. | Finish route-by-route static audit, then verify back/close, pagination, empty states, permissions, disabled reasons and Java/Bedrock interaction in Paper acceptance. The new UI is source-only and unverified. See [Menu Action Matrix](MENU_ACTION_MATRIX.md). |
| Teleport safety | Shared five-second countdown now covers Platinum-owned spawn, property home/public visit and accepted player-to-player teleports. | Verify move/damage/combat-tag/disconnect/competing-teleport cancellation and destination revalidation on a disposable Paper server. Third-party plugin teleports are not intercepted; integrations must opt into the shared service. Source-only and unverified. |
| HUD/scoreboard | HUD coordinator and sidebar/action-bar/boss-bar systems exist; thirst and stamina occupy fixed rows above the rotating PLAYER/SURVIVAL panel. Missing SurvivalModule references no longer fabricate default resource values. | Retain the fixed resource rows when the Survival module/features are available; continue validating channel priority, cleanup, line limits and scoreboard coexistence. Focused availability test source is committed but unexecuted. |
| Platform support | Provider-neutral identity resolver and pack metadata/builders exist. Optional-provider runtime/linkage failures are isolated; malformed provider IDs and duplicate registrations are rejected. No built-in Geyser/Floodgate provider is currently registered, so identity safely remains UNKNOWN without an external provider. | Define the Java/Bedrock capability matrix. Do not advertise unsupported item/UI/input behaviour. Add an optional Geyser/Floodgate adapter only against a verified supported API; preserve Paper-only operation when absent. Provider fallback test source is committed but unexecuted. |
| Item identity and transactions | Native persistent item IDs and content IDs, economy journal, marketplace escrow/settlement and receipts exist. Metadata IDs are validated on read; economy, marketplace and reward ledgers reject symlinked primary/backup paths and enforce bounded, validated recovery. | Continue the transaction audit: save-before-consume, idempotency, duplicate delivery, restart recovery, rollback and failure compensation across every currency/item transaction. Identity and storage-path regression test source is committed but unexecuted. |
| Permissions and admin boundaries | Capability service, admin module, reports and moderation foundations exist. Static comparison found all 15 capability IDs used by menu/command handlers registered and every mapped permission node declared in plugin.yml; moderator/VIP separation remains explicit. | Continue service-level ownership/role checks and disposable Paper permission acceptance; static inventory is not a live permission test. Require confirmation and audit for destructive or economic staff actions. |
| Config and feature readiness | Extensive config and module toggles exist; all 33 registered module enable flags are now explicit and have regression test source. | Continue reconciling every menu/command against config readiness. Disabled features must say why and must not expose an action that silently fails. Validate defaults and old-config migration. |
| Player feedback defects | Owner has supplied actual in-game observations. | Investigate furniture placement/removal denial after claiming land; show precise safe failure reasons. Validate spawn world/location/floor/clearance/liquid/border/protection checks. Explain disabled Forge, Sleeve and vehicle-garage features accurately. |
| Automated tests | Many focused unit tests exist across core packages. | Add missing tests for the highest-risk integration boundaries, not only pure helper classes. Ensure every newly completed workflow has tests for success, denial, restart and failure. |

**P0 exit condition:** existing advertised features have a clear owner, configuration, permission, UI/command path, persistence/recovery story and test coverage. No feature is marked complete based only on a class, config key or menu icon.

### P1 — Deferred expansion (Owner decision, 2026-11-12)

The table below remains the accepted longer-term roadmap, not work authorised for this source-completion pass. The Owner has asked to finish and stabilise existing source, then leave expansion for later. Do not start these new/extended player journeys now. Keep any incomplete feature disabled or clearly labelled, and revisit each vertical slice as a separate future scope decision.

| Order | Workstream | Current gap | Target source outcome |
|---:|---|---|---|
| 1 | Party and group service | Dungeon/arena party roster exists, but full invitations, leader/roles, party chat and durable recovery are not confirmed complete. | One party service for invite/accept/decline/leave/kick/promote, leader transfer, privacy/block rules, party chat, online/offline state, group objective/XP/loot policy and disconnect/restart cleanup. Reuse it for dungeons, events and guild activities. |
| 2 | Shared ability/resource layer | Ability registry/cooldowns and movement abilities exist; no complete unified combat ability/resource journey. | Shared ability definitions, costs, cooldowns, target/region checks, input mapping, feedback and safe cancellation. Reuse stamina where it makes sense. Add mana only if a distinct gameplay purpose is defined; do not add duplicate resource bars. Include a small complete starter set of combat abilities and ultimate/finisher framework with telegraphs. |
| 3 | Encounter and loot layer | Encounter rules/director and boss-phase foundations exist; authored encounters and loot tables remain incomplete. | One bounded encounter lifecycle for spawn, phases, telegraphs, contribution, target rules, despawn/cleanup and restart recovery. Add weighted, transparent loot tables, duplicate-safe reward claims, rarity/condition rules and anti-farm limits. Connect existing mobs, events, dungeon and arena content. |
| 4 | Dungeon/arena progression | Cooperative three-wave Forgotten Crypt/Arena source exists; isolated instances and deeper progression/recovery remain. | Room/objective progression, wave/encounter integration, party entry/exit, completion/failure, rewards, cleanup and restart/disconnect recovery. Prefer safe bounded regions initially; do not introduce cloned-world complexity until justified. |
| 5 | Shop and SellGUI | Native shop/catalogue, metadata-aware products and ledgers exist; full buy/sell UX and legacy SellGUI parity are incomplete. | Complete quantity/confirmation/permission/direction checks, metadata-aware sell quotes and a dedicated deposit/quote/confirm/cancel SellGUI. Use durable escrow and idempotent payout; return items on close, timeout, disconnect or restart. Never silently discard deposited items. Add staff catalogue controls only with audit. |
| 6 | Player trade | Invitation/in-memory escrow journey exists but is gated pending durable transaction safety. | Either complete durable escrow with atomic item/currency settlement and full recovery, or keep it clearly disabled. Do not enable an incomplete trade flow. |
| 7 | Guild/social completion | Guild membership/roles and treasury exist; broader shared features are incomplete. | Complete guild progression/contribution, permissioned shared storage with item audit, role management, invite lifecycle and safe disband/transfer recovery. Reuse party/transaction services. |
| 8 | Mail and player communication | Durable text inbox and marketplace parcels exist; general communication and offline delivery are incomplete. | Complete offline-safe item/currency parcel rules only where they reuse the transaction journal; add private messages/ignore/block/privacy if confirmed absent from current command routes. Add retention and abuse controls. |
| 9 | Character progression | Attributes, skill allocation, specialisations and progression exist; skill branches, earning rules and player explanations remain. | Reconcile level-up point awards, skill prerequisites, branch/node unlocks, respec boundaries and passive stacking. Add coherent player-facing character/skill pages and a bounded initial specialisation catalogue. |
| 10 | Economy completeness | Currency, pay, marketplace, guild treasury and analytics exist; personal banking/jobs income and some shop paths are partial. | Complete only the core bank deposit/withdraw journey if it serves a clear player need; connect profession rewards to capped, auditable payouts; avoid interest/inflation mechanics unless separately approved. |
| 11 | Admin operations | Reports/moderation and event commands exist; several investigation/recovery workflows remain. | Add safe player inspection, searchable economy case review, listing moderation/freeze/refund, item recovery with duplicate prevention, staff notes/assignment and performance diagnostics. Destructive actions require confirmation and audit. |
| 12 | Companion and transportation slice | Owner-bound tameable roster, supported mounts and starter minecart exist. | Finish missing-entity recovery, land-mount support, creature commands and safe ownership/target rules. Add hostile taming/summons only behind opt-in configuration, protection checks and active limits. Keep flying mounts and advanced vehicles behind a later controller-ready slice if time/safety demands it. |

**P1 status:** deferred by the Owner. The listed systems are future expansion work and are not blockers for completing the current source-stabilisation pass. Existing partial foundations must remain safe, accurately described and disabled where required.

### P2 — Valuable expansions, but not basic blockers for the first consolidated candidate

These remain in the master roadmap and can be added when their foundations are ready. They must not be mistaken for already implemented features.

- Full friends/online-status graph, reputation, duels, towns, alliances and wars.
- Prestige/mastery, broad passive perk catalogues and many more skill specialisations.
- Full custom enchantments, gems/sockets, durability/repair economy, broad crafting stations and specialist recipe discovery.
- Large authored boss/elite catalogue, pack AI, world bosses, bounties, combat-tag/logout policy and broad kill/death analytics.
- Drought/flood/meteor terrain events, migration/ecology simulation and broad new event catalogue. Any terrain mutation needs reversible ownership records and strict per-tick budgets.
- Full main story/side-quest catalogue, treasure maps, archaeology, fishing/mining competitions and broad activity board content.
- Advanced flying mounts, cars/aircraft/hover vehicles, breeding/genetics and custom creature models/animations.
- Physical player shop stalls, global buy-order book, seasonal pricing and supply/demand simulation.
- General multi-home/warp catalogue, kits, broad hologram/display replacement and full localization.
- Full SQL backend migration, Folia support and a stable public extension API. These are architecture projects, not small toggles; retain file-backed storage and Paper compatibility until a separate evidence-based migration plan exists.

## 4. Explicitly not required for the first build

To keep the first candidate achievable and safe, do not block it on replacing specialist infrastructure or building every possible future feature:

- Geyser/Floodgate proxy operation, permissions plugins, rollback/history plugins, hosting backups and payment processing remain external infrastructure with optional adapters.
- Do not bundle third-party code/assets/binaries without licence and provenance checks.
- Do not claim Folia support until region-threading is deliberately implemented and tested.
- Do not migrate live player data or storage formats as part of an ordinary feature batch.
- Do not enable unfinished mechanics just to make a menu look complete.

## 5. Required cross-cutting acceptance for every P0/P1 slice

Every completed feature must satisfy all applicable checks:

1. **Player journey:** reachable from the Nether Star menu or a documented command; no dead-end button.
2. **Permissions:** owner/player/staff boundaries are explicit; denial is safe and understandable.
3. **Configuration:** default, disabled, invalid and migrated settings behave predictably.
4. **Persistence:** save/load, restart, offline player and corrupt/oversized file behaviour are considered.
5. **Transactions:** item/currency operations are idempotent; failed/partial actions recover without duplication or loss.
6. **Protection:** claims, trusted users, world profiles, safe zones and third-party protection are respected; unknown protection state fails closed where necessary.
7. **Performance:** bounded entity counts, scan sizes, queues, chunk access and per-tick work; no forced chunk loads.
8. **Cross-platform:** Java path and Bedrock capability/fallback are documented; no false parity claim.
9. **Feedback/accessibility:** clear success/failure/disabled reason; status not conveyed by colour alone where practical.
10. **Tests:** success, denial, boundary, persistence/restart and failure/recovery tests appropriate to the slice.
11. **Documentation:** config, permissions, commands, known limitations and acceptance notes updated.

## 6. One-build workflow

The next full build is deliberately held until the current source-stabilisation pass is closed and the Owner approves verification.

- **Source passes:** finish P0 corrections and reconcile the existing systems only. P1 feature expansion is deferred and must not be started during this pass.
- **Source review:** reconcile this plan, master register, batch progress and active-work notes; remove contradictory completion claims.
- **Pre-build freeze:** no known P0/P1 source item remains unimplemented or silently exposed; P2 items are explicitly deferred/disabled.
- **Consolidated verification:** one clean Java 25/Gradle test/build/package attempt; retain complete logs, reports, JAR and checksum.
- **Fix window:** fix all failures found in that run, then rerun the necessary verification. A corrected build is a verification necessity, not a new feature-by-feature release cycle.
- **Disposable Paper acceptance:** fresh install, upgrade, restart, shutdown, corrupted data, permissions, menus, transaction failure/recovery, bounded load and Java/Bedrock checks.
- **Owner review:** only after evidence is available. MineKeep deployment remains a separate approval.

## 7. Immediate execution order

1. Finish the existing-source P0 audit: menu/readiness, profile and transaction safety, module/config behaviour, HUD lifecycle, protection and furniture recovery.
2. Add regression-test source for high-risk boundaries and update the feature register/active handover.
3. Mark new P1/P2 feature work as deferred; keep incomplete features disabled or accurately labelled.
4. Reconcile the current branch and record a source-freeze checkpoint.
5. Show the Owner the remaining verification gates and request approval before any consolidated build/test run.

## 8. Current status

- Source inventory and gap reconciliation: static source review and 60-page menu dispatch matrix are recorded; interactive client acceptance remains for the later verification window.
- P0 source stabilisation: **substantially complete for the current existing-source scope**. Menu dispatch has a 60-page/60-handler source matrix; readiness feedback, module/config defaults, profile recovery, property protection/furniture handling, spawn destination safety, HUD resource availability, canonical item identity and transaction persistence have source corrections or focused regression-test additions. Multiple YAML/journal stores now reject symlinked parent/file/temp paths and oversized snapshots. This is not compile/test/runtime verification.
- P0 regression tests are committed but **not executed**; no build was run under the Owner's source-first instruction.
- Remaining pre-build work is chiefly verification: execute the committed regression suite, inspect any failures, run disposable Paper 26.1.2 install/upgrade/restart/fault-recovery checks, verify menu/HUD/permission behaviour and test Java/Bedrock clients. No tests have been run under the source-first hold. Static permission mapping is reconciled; live Paper acceptance remains pending. Source-only hardening now covers profile, property, shop, Atlas, community, moderation, marketplace, event, economy, reward, encounter, trade and atomic configuration storage.
- P1 expansion: **deferred by Owner; not part of this source pass**.
- P2: deferred roadmap, not a first-build blocker.
- Build/tests/JAR/runtime: **not run as part of this source pass**.
- Live MineKeep: untouched; no deployment or configuration changes authorised.


### P0 source progress — spawn arrival safety

- **Implemented (unverified):** spawn destination validation rejects NaN/infinite coordinates and positions without room for a floor block plus two clear arrival blocks inside world height.
- **Implemented (unverified):** validation checks that the destination chunk is already loaded before reading its blocks. A configured spawn check must not force-load terrain.
- **Test source added:** ordinary safe coordinates, non-finite coordinates, lower/upper world-height edges and invalid height ranges.
- **Not verified:** no test task, build, Paper runtime or player teleport acceptance was run. This remains inside the source-first hold.


### P0 source progress — property furniture placement journey

- **Implemented (unverified):** selecting chair/table/lantern from the property furniture GUI now closes the inventory and arms a one-use placement selection.
- The next right-click on a world block attempts placement on the block above it. The service rechecks target claim, build permission, available matching item and empty target before creating the display.
- The player receives a clear success/failure message; pending selection is cleared when used or when the player quits.
- This removes the old GUI-time ray-trace dependency, which made the menu's "aim and click" instruction unreliable while the inventory was open.
- **Not verified:** no build, tests, Paper runtime or in-game furniture acceptance has been run. Removal and inventory-return paths still need dedicated runtime acceptance.


### P0 source progress — module dependency lifecycle ordering

- **Finding:** dependency validation existed, but the registry still iterated modules in registration order. Valid modules declared before their prerequisites could be blocked unnecessarily.
- **Implemented (unverified):** stable topological startup order now places registered prerequisites before dependants while retaining registration order whenever constraints allow.
- **Implemented (unverified):** cyclic nodes and dependants are left for the existing dependency/cycle checks to mark BLOCKED rather than being started prematurely.
- **Implemented (unverified):** shutdown follows the reverse of the actual dependency-resolved startup order.
- **Test source added:** out-of-order prerequisite startup and safe deferral of cycle members/dependants, using deterministic insertion-ordered test graphs.
- **Not verified:** tests/build/runtime have not been run. A source review of all declared module dependency graphs remains part of the P0 audit.


### P0 source progress — encounter ledger path safety (2026-11-12)

- **Implemented (unverified):** encounter ledger loading and saving now reject symbolic links and non-regular ledger/backup/temporary paths.
- **Implemented (unverified):** path validation walks every existing parent component, rejecting symlinked directories as well as a symlinked file. This prevents the encounter subdirectory from redirecting writes outside the plugin data folder.
- **Test source added:** missing and regular paths are accepted; symlinked files, symlinked parent directories and directories used as ledger files are rejected.
- **Not verified:** tests/build/runtime were not run under the source-first hold. Encounter ledger corruption still fails closed; automatic backup recovery is not claimed.


### P0 source progress — trade escrow storage hardening (2026-11-12)

- **Implemented (unverified):** durable trade escrow now rejects symbolic links and non-regular paths for its primary ledger, backup, write temporary and restore temporary files.
- **Implemented (unverified):** validation checks all existing parent path components, so a symlinked trade directory cannot redirect escrow reads or writes.
- **Implemented (unverified):** strict ledger reads now enforce a 16 MiB file-size limit before YAML parsing.
- **Test source added:** symlinked primary/backup, temporary path and parent-directory cases. Existing recovery tests remain in place.
- **Not verified:** no tests/build/runtime were run. Trade remains disabled until disposable-server restart, duplicate-delivery and inventory-recovery acceptance is passed.


### P0 source progress — moderation persistence hardening (2026-11-12)

- **Implemented (unverified):** moderation history now enforces an 8 MiB ceiling before YAML parsing and before replacing the saved file.
- **Implemented (unverified):** primary, backup, write-temporary and restore-temporary paths reject symbolic links/non-regular files, including symlinked parent directories.
- **Test source added:** oversized primary, symlinked primary, temporary path and parent-directory cases; existing backup recovery and damaged-primary preservation tests remain.
- **Not verified:** no tests/build/runtime were run. Existing moderation features remain subject to Paper permission and workflow acceptance.


### P0 source progress — atomic configuration storage (2026-11-12)

- **Implemented (unverified):** configuration writes now reject symlinked/non-regular target, backup and temporary paths, including symlinked parent directories.
- **Implemented (unverified):** existing configuration files are capped at 8 MiB before YAML parsing, and new snapshots are capped before replacement.
- **Test source added:** symlinked target/backup/temporary/parent paths and oversized existing configuration.
- **Not verified:** no tests/build/runtime were run. The config editor's permission and save/rollback journey still needs disposable Paper acceptance.


### P0 source progress — shared persistence path audit continuation (2026-11-12)

The same storage-safety rules have now been carried into more of the existing stores. These are source changes and test additions only; none have been executed in a build or on a Paper server.

- **Economy journal:** startup recovery and append both reject symlinked paths and symlinked parent directories. Added parent-directory regression coverage. Existing checksummed append-only format, torn-tail handling and 64 MiB bound are preserved.
- **Shop transaction ledgers:** load/save now reject symlinked primary, backup, write-temp, backup-temp, restore-temp and parent-directory paths. Serialized snapshots are checked against the 32 MiB limit before writing. Added a parent-directory regression case.
- **Event Director:** load/save now reject symlinked primary, backup, temporary and parent-directory paths. Serialized snapshots are checked against the 4 MiB limit before writing. Added a parent-directory regression case.
- **Marketplace ledger:** startup recovery and transaction writes now reject symlinked primary, backup, temporary, backup-temporary, restore-temporary and parent-directory paths. Added a parent-directory regression case. Existing listing/offer/parcel state machine and 64 MiB bound remain unchanged.
- **Atlas and atomic config:** serialized size is now checked before creating the temporary YAML snapshot as well as validating the resulting file. Added an Atlas parent-directory regression case; config path and size regression tests were already added.
- **Community store:** source audit confirmed that load/save/backup/restore reject unsafe file paths and symlinked parent directories; a dedicated parent-directory regression case is present.

**Outstanding verification:** run the full Java 25 Gradle test/build once source scope is closed; inspect generated JAR/checksum; then disposable Paper install/upgrade/restart/failure recovery and Java/Bedrock acceptance. Do not mark these safeguards verified before that work.


### P0 source progress — profile and reward-ledger parent-path protection (2026-11-12)

- **Player profiles:** load, save and delete now reject symlinked profile directories or any symlinked parent directory before creating or touching profile files. Primary, backup and temporary paths are checked individually; the existing 16 MiB load/save bound and validated backup recovery remain. Added regression coverage for a symlinked data-folder parent.
- **Reward transaction ledger:** startup recovery and persistence now reject symlinked parent directories as well as unsafe primary/backup/temp files. The ledger continues to fail closed and disables reward distribution if storage is unsafe. Added regression coverage for an unsafe parent directory.
- **Property data:** extended the store with a 16 MiB bound, parent-directory checks and temporary/backup path checks. Added tests for oversized-primary recovery and a symlinked parent directory.
- **Not verified:** these are source/test additions only. No Gradle test/build or Paper runtime was run.


### P0 source progress — player profile, reward and property storage directories (2026-11-12)

- Player profile load/save/delete now check the complete profile-directory chain before creating or touching data, and reject symlinked primary, backup and temporary files. The 16 MiB bound and backup validation remain in place.
- Reward transaction ledger load and persist now reject symlinked parent directories in addition to its primary/backup/temp checks; unsafe storage leaves rewards unavailable.
- Property claim storage now rejects symlinked parent directories, checks primary/backup/temp paths and applies a 16 MiB bound to both loaded and outgoing YAML snapshots.
- Regression test source covers the profile/reward/property symlink-parent cases and oversized property recovery. These tests have not been run.


### Final source-pass checkpoint — 2026-11-12

The Owner's instruction is now reflected in this plan and the master register: **finish the existing source; defer expanding the feature set**. The current branch has received additional path/size safeguards for profile, property, reward, economy, shop, marketplace, event, encounter, trade, moderation, community, Atlas and configuration persistence, with regression tests added for the new boundaries. Existing player-facing systems have source-level readiness, permission, menu, HUD and recovery corrections recorded in the active handover.

The source changes are still **unverified** because the consolidated build/test cycle has not been run. The next step after source review is a source-freeze checkpoint and explicit Owner approval for Java 25/Gradle tests/build; then disposable Paper acceptance. P1/P2 expansion is not part of this pass. No merge, release, MineKeep deployment or live-data/config change is authorised.


### P0 source follow-up — mob HUD setting reconciliation (2026-11-12)

The current source now detects changes to the HUD master switch, mob-nameplate visibility and mob-health visibility. It refreshes loaded mobs once when these settings change, clearing Platinum-owned labels when nameplates are disabled and updating existing labels when health text is toggled. This avoids stale entity custom names without adding a recurring full-world scan. Source-only; no tests/build/runtime acceptance. Commits: `6187b381320be0eb8ea0f23b340f85705ecaeb18`, `c1fbd93be649cd15944603f9225d0c88392910db`.
