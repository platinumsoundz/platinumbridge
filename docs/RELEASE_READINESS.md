## Owner-approved uninterrupted source-only continuation — 2026-11-15

The Owner has authorised one consolidated V1 source-development pass without mini-reports. Builds, test execution, JAR production, disposable-server acceptance, MineKeep/live-server changes, deployment, merge and release remain deferred. Tests may be authored and reviewed but must be reported as unexecuted.

Latest source checkpoint: `191cbe1dfc6099b260bdb32300acb0d7844157c6` on `feature/standalone-core`. This pass added strict UTF-8 rejection for tombstone records and native economy snapshots, shared no-follow economy snapshot writes/copies, and same-file/hard-link alias checks for known economy storage paths. Focused regression tests were authored; they have not been run.

The next source-only continuation is the survival/QoL integration and feedback-store hardening, followed by the selected progression/reward/player-journey review and remaining V1 reliability audits. Keep Player Vitality and Tombstone Recovery disabled until their later acceptance gates pass. The economy journal remains append-only; do not compact or rewrite existing history.

---

> **V1 session handoff checkpoint — 2026-11-15:** The current continuation handoff is recorded in `docs/ACTIVE_WORK.md` and `docs/PLATINUM_CORE_V1_SNAPSHOT_2026-11-15.md`. Next priority: resolve Java 25 Gradle runner/job-start failure and obtain a real clean test build; then finish TombstoneService failure-injection tests, remaining persistence/transaction audit, menu/command readiness, index regeneration and disposable-Paper acceptance. Recent source/test additions remain unverified. Tombstones stay disabled; interrupted claims remain manual-review only. Economy journal remains append-only; compaction is design-only. No JAR install, MineKeep/live-server change, deployment, merge or release.

> **Category-menu feature-gate alignment — 2026-11-15:** Tombstone Recovery, Kingdom Hub and Player Marketplace icons now reflect the same feature/module/config requirements enforced by their destination click handlers. This avoids showing disabled destinations as active. Source commit `7ad1ee0494ee838fcd08c9909ffec7887f092e08`; existing availability tests cover the related module/config rules but have not been executed.

> **Tombstone committed-receipt boundary fix — 2026-11-15:** The final durable claim receipt is now the transaction boundary. Post-commit marker cleanup and player messaging no longer share the persistence-failure rollback path, so a marker exception cannot incorrectly reclassify a committed claim as pending. Marker cleanup failure is logged independently. Source commit `7f8a1fafa0b249ef088aa64dbcb8a5d16cff0c04`; source review only, test and Paper acceptance pending. Ambiguous interrupted transfers remain manual-review only.

> **Tombstone persistence alias-safety fix — 2026-11-15:** `TombstoneStoragePaths.copyRegularFileNoFollow` now rejects normalized-path and filesystem-identity aliases (including hard links) before truncating a destination. Added same-file and hard-link regression tests that assert source bytes are preserved. Source commit `b0c0317cac32e106680e746583cc275381cbce44`; test commit `439d8a8827edce1c5fb6eb5eec38c8fc025960bd`. Tests are authored only and remain unexecuted.

> **Tombstone recovery validation follow-up — 2026-11-15:** Added five focused negative tests covering the 45-item record cap, malformed pending actor identity, oversized pending payload, orphaned pending state and unsupported schema version. Commit `e678a0351ce57133213230d17d3afc0a6cfc4a82`. Tests are authored only; no successful build/test result is claimed. Tombstones remain disabled pending build and disposable-Paper acceptance. Interrupted claims remain locked for manual review, never automatically replayed.

> **Post-merge reliability status — 2026-11-15:** Reliability repairs are merged into `feature/standalone-core` at `807329afc82a640aad16f29045f2f2d519f61917`. Changes cover tombstone fail-closed timestamp validation and backup recovery, malformed-record rejection, native economy snapshot bounds/path/atomic-write safeguards, module-managed task ownership, mob refresh coalescing and periodic diagnostic report refresh. Focused regression tests were authored. GitHub Actions build/test and navigation-index workflows failed on this commit; the available evidence does not establish a successful Gradle run. Current build/test status is **UNVERIFIED**. No runtime, feature, JAR or release readiness is claimed. See [Platinum Core V1 Snapshot](PLATINUM_CORE_V1_SNAPSHOT_2026-11-15.md). Keep existing feature gates disabled until their own acceptance gates pass.

> **Source-only update — 2026-11-14:** Player Quality-of-Life and Feedback Centre source has been added, including survival warnings, level-up and food feedback, safe-zone notices, `/vitals`, and bounded daily feedback logs. Player Vitality source is present but remains disabled pending the later build and disposable-Paper acceptance gate. The immediate source roadmap is [Overnight Source-Build Roadmap](OVERNIGHT_BUILD_ROADMAP_2026-11-14.md); next approved feature is Emergency Respawn and Permanent Tombstones. No successful current-branch build/JAR verification is claimed, and no live deployment is authorised.

> **Owner-run Paper playtest finding — 2026-11-14:** The Owner installed the Gradle test JAR on MineKeep Paper 26.2 / Java 25. Platinum Core enabled and completed startup; the diagnostic report contained 65 INFO, 4 expected disabled-module WARNING, 0 ERROR and 0 CRITICAL entries. The Owner joined successfully and confirmed the updated scoreboard, but the Nether Star, `/menu` and `/platinum` did not open the player GUI. Startup is runtime-verified for this host, but player-menu feature acceptance failed and is being repaired. The two commands are being unified under the single `platinum-core` plugin namespace and shared handler. This is not release certification. See [Active Work](ACTIVE_WORK.md).

> **Owner strategy pivot — 2026-11-14:** The immediate goal is no longer to finish every V2 phase before testing. Prioritise shared foundations, integration, review of existing source, a reliable build baseline and a small private playtest candidate. Advanced features remain on the roadmap but do not block the first candidate unless directly required by its selected gameplay loop. Current branch build/test/runtime status remains **UNVERIFIED / NOT READY**. The next step is the read-only PB-STAB-01 candidate foundation and build-readiness audit; build/test execution and disposable Paper acceptance remain separate gates. See [Foundations-First Stabilisation and Playtest Plan](FOUNDATIONS_FIRST_STABILISATION_AND_PLAYTEST_PLAN_2026-11-14.md).

> **Current branch and verification policy — 2026-11-13:** Active source line is `feature/standalone-core`; `master` is retained as a legacy/reference branch. CORE-05 through CORE-12 source/documentation work is closed, but the current phase remains source-only: no builds, tests, compilation, CI, JAR packaging, Paper runtime, Java/Bedrock client acceptance, live server changes, deployment or release are authorised. All historical build/test statements below apply only to their exact earlier commits and are not evidence for the current branch head. Current release status remains **NOT READY**.

# CURRENT VERIFICATION ADDENDUM — 2026-11-13

> **Source closeout:** active tracked batches B1–B41 are complete (41/41); V2-08 B21–B41 are separately complete (21/21). The focused CORE-05 through CORE-12 source pass is also complete on `feature/standalone-core`: cross-store recovery matrix, permissions, configuration transaction hardening, UI accessibility/localization foundation, read-only setup approvals, optional onboarding/profile transfer, public API/content contract and release compatibility evidence. The declared build target is Paper API 26.1.2 / Java 25, but this is not runtime proof. Tests were authored but not run; no build, CI, JAR, Paper startup, Java/Bedrock acceptance or live-server operation was performed. The protected setup apply command and any release/deployment remain blocked until the owner-authorised verification gate succeeds. See [V1 Core and Expansion Readiness Track](V1_CORE_AND_EXPANSION_READINESS_TRACK_2026-11-13.md), [V1 Closeout and V2 Handover](V1_CLOSEOUT_AND_V2_HANDOVER_2026-11-13.md), [B41 audit](PLATINUMBRIDGE_V2_08_BATCH_B41_FINAL_SOURCE_READINESS_AUDIT_2026-11-13.md) and [V2-08 progress](V2_08_PROGRESS.md).

---

# CURRENT VERIFICATION ADDENDUM

> **Verification update — 2026-11-10:** Earlier build/test statements in this document are historical and superseded by [CHECKPOINT_SNAPSHOT_2026-11-10.md](CHECKPOINT_SNAPSHOT_2026-11-10.md). The user ran `bash gradlew clean build` on branch baseline `457b0f4`; production compilation, JAR task, test compilation, full test task, `check` and `build` passed. Non-fatal Paper/Bukkit deprecation/removal warnings remain. JAR inspection/checksum, disposable Paper startup, feature acceptance, Java/Bedrock and MineKeep compatibility remain open. No live server changes were made.

---

# PlatinumBridge — Current Status and Private Release Readiness

**Reviewed:** 2026-11-10  
**Branch:** `feature/standalone-core`  
**Latest documented source tranche:** Batches 0–12 source implementation scopes complete. Batch 12 adds the Event Director, five bounded event adapters, contribution HUD, survival history, shelter/water assessment, contaminated-water purification and owner-bound timed Medical Stations. Build/test/JAR/runtime/Java-Bedrock verification remains open. See `docs/ACTIVE_WORK.md` and `docs/BATCH_12_COMPLETION.md` for the current handover.  
**Release status:** <strong>Not release-ready yet</strong>  
**Purpose:** stabilise the existing foundation and expose only verified features in a private test candidate while the remaining systems continue development.

## 1. Executive summary

The direction is correct: one standalone Paper plugin, native Platinum-owned gameplay services, one player profile/economy/identity foundation, and a Nether Star menu as the main player control centre.

The repository contains meaningful native implementations, not just empty plans. However, the current code has not passed a confirmed clean build or clean Paper startup. The menu and gameplay flows have not been acceptance-tested on a server. Therefore the correct status is **implemented in source, verification outstanding**, not ready to install.

Batch 0 through Batch 12 source/hardening scopes are complete for their documented boundaries. Batch 12 adds a bounded Event Director and backup persistence, staff/player commands and Nether Star master toggle, five bounded event adapters, atomic profile XP claims, regional contribution HUD, profile-backed survival history, shelter scoring/feedback, source-water risk identification and campfire purification, food-illness treatment and owner-bound timed Medical Stations. Drought/flood/meteor terrain changes remain intentionally unavailable until a reversible world-change journal and protection/recovery controls exist. Batch 10 adds the unified character build/profession journey, atomic quest/challenge profile rewards, live-session privacy-aware leaderboards and coordinated HUD services. Batch 11 adds journalled multi-account transfers, per-account receipts, guild banking, fee destruction, marketplace offers/listings, settlement recovery and a durable item mailbox. These source completions do not close build or runtime verification. Batch 6 adds the spawn-village/player-journey/community/property systems; Batch 7 adds the first world/adventure vertical slice; Batch 8 isolates legacy mechanics and reward-ledger startup failures; Batch 9 closes Adventure/Vehicle configuration, module/feature readiness, spawn-village safety and menu source-audit findings. Batch 3 hardens survival/RPG/environment systems; Batch 4 adds durable economy/shop/trade and reconciliation foundations; Batch 5 adds combat tags/safe zones, boss phases/target warnings/contribution/bonus-loot foundations, elemental affinities, optional armour bonuses, bounded optional gathering chains and eleven profile-backed professions with Nether Star player/admin pages. Focused tests across the batches are committed but have not been executed in a verified build. Build/package, clean Paper startup and player acceptance remain separate release gates.

## Batch 12 source progress — complete (verification open)

- Event Director lifecycle/persistence, staff/player commands, Nether Star master toggle, regional contribution boss-bar HUD and atomic profile reward claims are implemented in source.
- Five bounded adapters are wired: Zombie Horde, Blizzard, Heatwave, Toxic Fog and Supply Drop. All new event switches default off.
- Survival source includes profile history, roof/enclosure/insulation/heat/water shelter scoring and feedback, biome-based water risk identification, campfire boiling, food-illness treatment and owner-bound timed Medical Stations.
- Drought, Flood and Meteor Shower remain deliberately unavailable until reversible world-change journalling, protection/claim checks, loaded-chunk queues, strict edit budgets and emergency/restart recovery are implemented and tested.
- Focused test source is committed but unexecuted. Latest inspected Gradle run `42788430786` and Maven run `42788362663` failed before exposing any job steps; no compiler/test diagnostics or artifacts are available.
- No clean build, JAR/checksum, Paper startup, Java/Bedrock acceptance or MineKeep compatibility is claimed. No live deployment was performed.
- See [Batch 12 Progress](BATCH_12_PROGRESS.md) and [Batch 12 Completion](BATCH_12_COMPLETION.md).


## 2. Evidence labels

| Label | Meaning |
|---|---|
| Implemented | Source code exists and is wired into the current branch. |
| Partially implemented | Useful source exists, but the complete player workflow or safety path is missing. |
| Build verified | CI has completed a clean compile/test/package successfully. |
| Runtime verified | Plugin has enabled and disabled cleanly on the target Paper runtime. |
| Feature verified | Acceptance checks prove the actual player workflow and failure paths. |
| Disabled / Coming soon | Intentionally not exposed as a usable player feature yet. |
| Planned | Not implemented or not yet confirmed in source. |

A feature may be implemented without being build-, runtime- or feature-verified.

## 3. Current source inventory

### Implemented or substantially implemented in source

- **Bootstrap and modules:** first-party module construction and registration; module registry; startup/shutdown lifecycle. The known null `TradeModule` registration was corrected in commit `c44f9bf`.
- **Profiles:** UUID-based player profile service and periodic/save-on-exit persistence.
- **Progression and skills:** native progression service, unlock foundation, 11-skill catalogue and gameplay XP hooks.
- **Placeholders:** internal Platinum placeholder resolver for native profile, skill, economy and survival values.
- **Movement and combat:** ability service foundation, legacy movement mechanics, central combat modifier pipeline and Platinum Sword damage modifier.
- **Items:** canonical persistent item identity; Platinum Sword and Sleeve prototype scope.
- **Economy and shop:** native economy provider, shop catalogue (101 explicit products plus generated vanilla catalogue), Auto-Sell Chest and whitelisted native spawner items.
- **Survival:** thirst, stamina, body temperature, injuries/conditions, medical items/recipes, Blood Moon hostile-mob buffs, Acid Rain exposure and armour protection. Batch 3 adds elapsed-time-consistent simulation, independent feature toggles, safe treatment persistence, diagnostics isolation and Admin/Nether Star controls. Batch 12 adds survival history, expanded shelter and water assessment/purification, owner-bound timed Medical Stations and a bounded Event Director with five event adapters; new event types remain disabled by default.
- **Forge:** upgrade definitions/registry, validation and transaction service, item identity tags and a Nether Star entry. Initial blueprints are disabled.
- **Trading:** player requests, request inbox, shared escrow inventory and confirmation workflow through the Nether Star menu. Escrow is currently in-memory and has no crash recovery.

These are source-level observations. They are not a claim that each system has passed gameplay tests.

### Shared platform safety tranche — Batch 1 source implementation complete

- Guarded event registration with per-handler circuit breakers and isolated bootstrap stages.
- Module dependency cycle detection, safe startup/rollback and independent module continuation.
- Typed safety-critical configuration validation, read-only preview, safe YAML reload and in-memory fallbacks.
- Named admin/developer capabilities, audited developer setting changes and permission denials.
- Runtime health monitoring, audit queue/flush diagnostics and a searchable paginated Nether Star diagnostics dashboard.
- 16 focused unit tests added for diagnostics, search, config validation, capabilities, dependency cycles, handler/task failure gates, cleanup continuation and bootstrap-stage continuation. These tests have not been executed in a verified build.

- **Batch 2 player journey:** schema-6 profiles with exact counters, backup recovery and backup-aware deletion; canonical owned-content IDs and bounded unique instances; content definition YAML loader; legacy-to-canonical item identity; all 11 skill award sources; profile-linked progression/skills GUI; independent reward-provider continuation with at-most-once partial-failure state; profile persistence diagnostics; bounded autosave interval; economy audit failures isolated from committed transactions. These are source-level implementations, not feature-verified claims.

### Partially implemented / not yet suitable to advertise as complete

- Full shop sell/quantity/confirmation/admin editing and transaction history.
- Durable economy and trade transaction journals with restart recovery.
- Complete trade currency transfer and escrow recovery.
- Full skill trees, attributes, perks, unlock/respec journey.
- Further survival expansion remains: richer event landing/history/reward workflows, outbreaks/fever/immunity, expanded water treatment and terrain-changing events after reversible world-change safety is delivered. Jump/swing stamina hooks exist in source but still need runtime balance/anti-exploit verification.
- Full combat tags, safe zones, mob levels, elite mobs, bosses and encounter rewards.
- Advanced player traversal (wall-running/climbing, ceiling traversal, grappling, gliding and aerial equipment) remains planned; the existing movement ability foundation is not equivalent to these complete systems.
- Configurable mob movement archetypes, ranks, level scaling and difficulty presets are specified in [Mob Behaviour & Difficulty](MOB_BEHAVIOUR_AND_DIFFICULTY_SPEC.md), but are not yet implemented.
- Full UI/HUD coordinator coverage across scoreboard, tab, nametag, chat and holograms. The current UI service only provides action-bar, title and basic boss-bar channels; sidebar rendering, player/mob level nameplates and multi-source event/boss-bar arbitration remain outstanding. See [Unified HUD and Nameplate Specification](UNIFIED_HUD_AND_NAMEPLATE_SPEC.md).
- Complete Admin/Developer GUI and permissions/capability matrix.
- Full homes, warps, kits, quests, parties, pets, dungeons, claims and player businesses.

### Explicitly keep disabled or marked Coming soon until verified

- Forge upgrade blueprints.
- Public player trading until durable escrow/restart recovery and transaction tests pass.
- Any menu destination whose handler is absent, incomplete or fails a permission/availability check.
- The 5 Sleeves content pack on normal Platinum; it remains disabled by default.
- Any unimplemented feature represented by a future roadmap icon or placeholder page.

Do not show incomplete systems as purchasable or usable. A Coming soon item should be non-interactive, or open a clear information page with a working Back button.

## 4. Current build and runtime status

- Build target declared in source: Java 25 and Paper API 26.1.2 build 74.
- No successful clean Gradle build has been recorded for the current source.
- No verified current PlatinumBridge JAR or checksum is available.
- No clean Paper enable/disable, restart, Java/Bedrock or player acceptance test is recorded.
- The added automated tests are committed but have not been executed in a verified build. Batch 1 added/extended 16 focused cases, Batch 2 35 and Batch 3 9; no suite pass status is claimed until they are actually run.

**Release gate:** a successful clean build, test reports, verified JAR and clean disposable Paper startup are required before private installation. This is a release-evidence requirement; source development continues independently.

## 5. Nether Star menu — required release behaviour

The current central menu source includes destinations for Shop, Skills, Profile, Progression, Survival, Sleeve Collection, Forge, Trading, Trade Requests and the Platinum Sword/Sleeve test items. It also handles a Nether Star access item, join/respawn recovery, drop prevention, menu inventory click routing and page navigation.

Before a private test candidate:

1. Test every main-menu slot and every nested page, including Back, Close, pagination, accept, decline and cancel.
2. Confirm that every visible action has a real handler and that disabled systems are not clickable.
3. Ensure disabled modules do not leave orphan menu entries, recipes, listeners, scheduled tasks or command routes.
4. Check all pages for null service access, stale inventory state, permission bypass and item duplication.
5. Check full-inventory recovery for the Nether Star access item.
6. Confirm the menu key cannot be dropped, moved into unsafe storage or duplicated through death/respawn/relog paths.
7. Verify player inventory interactions are not accidentally cancelled outside Platinum menus.
8. Confirm no routine player task requires chat commands; commands remain shortcuts.
9. Check the existing menu appearance and layout are preserved as the new feature screens are integrated.
10. Test Java and Bedrock/Geyser paths separately where the server supports them.

If a destination is incomplete, show it as Coming soon/Disabled with a clear reason and a working Back action. Never leave a dead click or an empty page.

## 6. Private test candidate gates

### Gate A — Build and package
- [ ] Clean Gradle build succeeds on CI.
- [ ] Unit tests pass and reports are retained.
- [ ] JAR exists and contains the expected plugin descriptor/resources.
- [ ] Dependency inspection confirms no bundled gameplay-plugin JARs.
- [ ] Version, API target and Java runtime are explicit and compatible.

### Gate B — Startup and lifecycle
- [ ] Fresh Paper server starts with PlatinumBridge as the only gameplay plugin.
- [ ] Plugin enables without exceptions, null registrations or linkage errors.
- [ ] All modules report enabled/disabled/failed with a reason.
- [ ] A deliberately disabled optional module does not break unrelated systems.
- [ ] Shutdown saves data and unregisters listeners/tasks.
- [ ] Restart reloads profiles and economy without loss or duplicate state.

### Gate C — Nether Star and menus
- [ ] Every enabled menu destination passes its click-path checklist.
- [ ] Unfinished destinations are visibly disabled/Coming soon.
- [ ] No menu item or player inventory exploit is found.
- [ ] Permissions are checked both when opening and when clicking.
- [ ] Menu access item recovery is reliable.

### Gate D — Current gameplay slice
- [ ] Profile creation, save, logout and restart.
- [ ] XP/skill gain, level caps and anti-farm/cooldown checks.
- [ ] Platinum Sword identity and damage calculation.
- [ ] Economy balance, shop buy/sell, item delivery and rollback.
- [ ] Auto-Sell Chest ownership, hopper/explosion/break/overflow behaviour.
- [ ] Spawner whitelist, ownership and mob reward anti-farm.
- [ ] Survival thirst, stamina, temperature, injury, treatment and event cleanup.
- [ ] Forge remains disabled until its transaction recovery is verified.
- [ ] Trade remains disabled for public use until escrow is durable and two-player tests pass.

### Gate E — Handover
- [ ] Known limitations list.
- [ ] Separate-server install and rollback instructions.
- [ ] Backup instructions and test data reset procedure.
- [ ] Artifact checksum and release notes.
- [ ] Owner explicitly approves the private test handover.

A private test candidate is not public release and does not authorise MineKeep installation.

## 7. Dependency and packaging rules

- Keep gameplay implementations native to PlatinumBridge.
- Do not shade, embed or redistribute legacy plugin JARs from `libs/`.
- Paper API is provided by the server at runtime; Java is the runtime.
- Keep infrastructure integrations (for example Geyser/Floodgate, protocol translation, hosting, diagnostics, external payment provider) separate where required.
- Keep specialist protection, rollback and permission tools external until native equivalents are complete and verified.
- Any future compatibility adapter must be optional, isolated, documented and covered by tests.
- Check upstream licences before reusing source, assets or binary code.

## 8. Next development order

1. Complete the profile → action → progression/skill → reward → item identity → GUI/HUD → persistence/audit journey.
2. Harden profile persistence, schema versioning, atomic writes and restart recovery.
3. Audit Nether Star menu click paths and permission boundaries.
4. Complete remaining economy/shop transaction safety and verify durable player trade escrow before enabling public trading; Batch 11 marketplace sales are separate from the still-disabled general item-trade module.
5. Finish survival, combat and Forge failure handling; keep incomplete features disabled.
6. Prepare a private test candidate when source and verification evidence are ready, then request Owner approval.

Build/package, clean Paper startup and player acceptance are tracked as release evidence and do not suspend source-development batches.

## 9. Release policy

No public release, tag, merge to default branch, production deployment, MineKeep change, existing-plugin removal or player-data migration is authorised by this document. Each requires explicit Owner approval after evidence review.

## 10. Changes made during this readiness pass

- Player trading now defaults to disabled in `config.yml` until durable escrow and restart recovery are complete.
- The Nether Star main menu now labels both Player Trading and Trade Requests as **Coming Soon** when the trade module is disabled, and does not route clicks into the unfinished trade flow.
- The Forge blueprints remain disabled and are displayed as unavailable until individually enabled and verified.
- Developer-only Platinum Sword and Sleeve prototype test grants remain permission-gated in the menu.

Source commits: menu gate `818738c0`; trade default `3b52646e`. These are implementation changes, not build/runtime verification. Re-enable trading only after PB-RC06 passes.


## 11. Follow-up readiness work (2026-11-09)

### Nether Star module availability

- Main menu destinations now use module readiness to distinguish active pages from unavailable/Coming Soon pages.
- Shop requires both shop and economy modules; Skills requires skills and profiles; Survival requires survival and profiles; profile/progression require profiles.
- Sleeve collection and prototype grant are unavailable while the Sleeve module is disabled on the normal server profile.
- Platinum Sword developer grant requires both item identity and combat modules.
- Trading remains disabled by explicit `core.modules.trade.enabled: false`; the menu does not route into the in-memory escrow workflow.
- Forge module can load its catalogue for the informational page, but the Forge interaction flag and every blueprint remain disabled.

### Build packaging improvements

- Gradle project/archive identity: `PlatinumBridge`.
- Test version: `0.1.0-test`.
- Intended archive: `PlatinumBridge-0.1.0-test.jar`.
- Plugin descriptor name remains `Platinum` intentionally, preserving the existing `plugins/Platinum` data directory identity; only the archive/project display name changes.
- Removed stale Forge mod properties from `gradle.properties`.
- CI now retains a build log, test reports, JAR and SHA-256 checksum and checks that `plugin.yml` and `com/platinum/Platinum.class` are in the JAR.
- CI concurrency no longer cancels an in-progress build when a newer commit is pushed.

### Current CI evidence


### Test handover

The private, separate-server test procedure is documented in [PRIVATE_TEST_SERVER_CHECKLIST.md](PRIVATE_TEST_SERVER_CHECKLIST.md). It requires a successful CI artifact, checksum and exact commit before installation. It explicitly excludes the live MineKeep server.


## 12. Additional source audit — 2026-11-09

- Added dependency-aware module startup validation and a focused JUnit test suite for enabled, disabled, missing, case-normalized and whitespace-trimmed dependency IDs.
- Corrected the configured module key to `movement-abilities`, matching the actual module identifier.
- Source audit found and corrected a duplicate `@EventHandler` annotation on the Auto-Sell Chest inventory-open listener, which would prevent Java compilation, and added the missing event annotation to its block-break protection handler.
- Auto-Sell Chests are now excluded from entity/block explosion block lists and protected against fire and piston movement. These behaviours still require Paper runtime acceptance testing.
- The private test checklist has been expanded to cover these protections.

### Latest build evidence



### Access-item inventory integrity

- The Nether Star access item is now protected against ordinary inventory clicks, cursor swaps, drag operations, hopper transfers and inventory pickups, in addition to its existing drop and death-drop protection.
- Runtime testing must confirm it cannot be stored in containers or duplicated by relog, death/respawn or a full inventory.


- Hotbar-number swaps and offhand swaps into containers are also blocked; the join check recognises a key held in the offhand so it does not issue a duplicate.


- Join-time legacy key migration now retains one tagged Nether Star and removes duplicate marked keys from storage/offhand.


- Nether Star interaction now accepts the marked access item in either hand; the main-hand-only restriction has been removed while the event still requires the actual tagged menu item.


- Auto-Sell Chest placement now rejects chest adjacency that would create a double chest, including an ordinary chest being placed beside an existing Auto-Sell Chest.


## 13. Access and utility integrity follow-up — 2026-11-09

- Nether Star interaction now works from either hand while still requiring the marked Platinum access item.
- Auto-Sell Chest placement now prevents both an Auto-Sell Chest being joined to an ordinary chest and an ordinary chest being joined to an existing Auto-Sell Chest.
- Module diagnostics now colour dependency-blocked modules as warnings and display their prerequisite failure reason.
- These changes are source-level only and still need a successful compile and Paper runtime test.



## 13. Documentation-led parity pass and survival stamina expansion (2026-11-09)

- Added [Third-Party Documentation Review](THIRD_PARTY_DOCUMENTATION_REVIEW.md), covering upstream player-facing features, admin/configuration workflows, APIs, integration boundaries and licence cautions across the reference plugin set.
- Survival stamina now has configurable jump and arm-swing costs in addition to existing sprint drain and recovery.
- Added cooldowns to prevent repeated movement/animation events from charging stamina every tick.
- Added a pure stamina-cost calculation helper and unit tests for normal costs, zero-floor behaviour, clamping and invalid numeric inputs.
- Default test settings: jump costs 3.0 stamina with a 450 ms action cooldown; swings cost 1.5 with a 400 ms cooldown. Both are configurable.


## 2026-11-09 — Movement, flight, mob and HUD foundation

- [x] Initial native HUD source added: sidebar values and player overall-level nameplate teams.
- [x] Personal HUD toggles exposed in the Nether Star menu and persisted per player.
- [x] Persistent mob rank/level metadata foundation added behind a disabled-by-default master toggle.
- [x] Independent configuration switches added for movement families, flight families, mob ranks/AI/scaling and HUD channels.
- [ ] Mob nameplate rendering, mob attribute scaling, difficulty presets and special AI.
- [ ] Boss-bar ownership/arbitration and event HUD integration.
- [ ] Freerunning, mountaineering, rope traversal, aquatic movement, enhanced Elytra, gliders, thermals and aerial manoeuvres.
- [ ] Compile, unit tests, Paper runtime tests, external-scoreboard compatibility and Java/Bedrock review.

**Verification:** Source-only implementation. No successful Gradle build, JAR, or runtime validation is available. Unimplemented toggles are configuration scaffolding only; they do not activate placeholder mechanics.


## RPG systems implementation update — 2026-11-09

- [x] HUD sidebar and player overall-level nameplate source foundation.
- [x] Persistent per-player HUD preferences and Nether Star settings page.
- [x] Admin Nether Star RPG Systems Controls for movement-family, flight, mob, mob-nameplate and boss-bar config gates.
- [x] Persistent hostile-mob common rank/default-level metadata, gated off by default.
- [x] Optional spawn-time mob level nameplates; common mobs remain hidden by default and existing custom names are preserved.
- [x] Refresh/removal of Platinum-owned mob nameplates after admin configuration changes; unrelated custom names are preserved.
- [x] Boss-bar priority arbitration foundation, owner clearing, expiry and restoration.
- [ ] Wire event and boss producers to distinct owner IDs and complete event-specific HUD lifecycle.
- [ ] Advanced movement, mountaineering, rope, aquatic, aerial, weather and mob AI implementations.
- [ ] Compile and runtime verification.

The most recent inspected workflow before the final source commits (HEAD `8c59be9`) failed before any job steps were reported (`steps: null`). This provides no Java compiler diagnostics and produced no verified JAR. Later commits have not been build-verified. No compiler success is claimed.

## 2026-11-09 implementation continuation

The feature branch has received a first source implementation tranche for movement, aerial stamina and mob profiles:

- Movement abilities: double jump, air dash, combat roll, floor slide and wall jump are registered with stamina costs, cooldowns, Agility checks and existing Platinum-level unlock gates. A player-facing Nether Star page exposes their requirements.
- Aerial: optional Elytra stamina upkeep is wired through a separate module. Vanilla glide physics remain unchanged.
- Mobs: persistent level/rank metadata, optional distance/depth level scaling, configurable rank chances, one-time bounded health/damage multipliers, rank-aware nameplates and a budgeted ground-hunter pursuit burst are implemented in source.
- Admin menu: paginated controls expose movement, flight, mob difficulty/rank, AI archetype, weather and scaling-source gates.
- HUD: `UIService` supports owner-scoped boss-bar requests, priority selection, expiry and restoration of the next valid request; event/boss producers still need to adopt owner IDs.

**Verification status remains unchanged:** these additions have not passed a successful clean build, Paper startup or gameplay acceptance test. Keep mob rank/scaling and enhanced Elytra disabled in production until those gates pass. Reserved AI/flight switches are not evidence that the underlying mechanic exists.


## First Bedrock test preparation — 2026-11-09

- [x] Confirm Paper as the first test baseline; defer Purpur compatibility until after Paper is stable.
- [x] Add a dedicated Samsung Galaxy S23+ Bedrock test plan.
- [x] Clarify that gameplay logic remains server-authoritative and Bedrock-specific pack/mapping work is a separate presentation layer.
- [x] Reconcile the cross-platform architecture document with the active Gradle declaration: Paper API `26.1.2.build.74` / Java 25.
- [ ] Confirm MineKeep's exact backend software/build and Java runtime before installation.
- [ ] Confirm the S23+ Bedrock client version and MineKeep Bedrock address/port.
- [ ] Confirm MineKeep-managed Geyser/Floodgate versions and available pack/mapping delivery route.
- [ ] Obtain a successful CI build and a verified JAR plus SHA-256 for the exact commit.
- [ ] Boot the candidate on a disposable Paper test server and complete Java smoke tests.
- [ ] Complete S23+ baseline join, touch controls, menu, profile, progression and shared-world tests.
- [ ] Prototype and verify a Bedrock pack/mapping only after MineKeep's supported delivery path is known.

**Release gate:** documentation and source coverage do not make this installable. The current branch still has no verified build/JAR or recorded S23+ test. Do not install it on the live MineKeep server. See [S23 Bedrock Test Plan](S23_BEDROCK_TEST_PLAN.md).


### Read-only cross-play diagnostic

A new administrator-only `/platinum platform` command reports the backend software/API version, Java runtime, registered identity providers, the invoking player's resolved platform (when invoked in-game), and whether Geyser/Floodgate plugins are visible to the backend. It explicitly warns that a MineKeep proxy-managed service may not be visible from the Paper backend. This is diagnostic source only and is not yet build/runtime verified.





## Batch 5 source inventory — 2026-11-10

The active branch now includes:
- PvP combat tags stored in player profiles, configurable 1–600 second expiry, configurable `keep-tag` / `clear-tag` logout behaviour, teleport restrictions while tagged, and tag clearing on death.
- Configurable world-space safe-zone cuboids that cancel player-vs-player damage when either participant is within a configured region. No regions are configured by default.
- Elemental/environmental damage affinity multipliers for fire, ice, lightning, poison, wither, water, arcane and physical causes. All default to 1.0 (neutral).
- Optional matching four-piece armour set damage mitigation, disabled by default; Platinum Sword Fighting-skill mastery remains the only custom weapon damage path.
- Vanilla boss and custom `boss`-rank phase thresholds, target-acquisition warnings, capped encounter contribution XP and optional config-defined bonus drops. Boss rank spawning is disabled by default and bonus loot tables are empty.
- Bounded optional vein mining and tree felling. Each extra block uses the player's ordinary `breakBlock` operation, preserving normal block-break event interception; both features are disabled by default and require sneak, a preferred tool and Survival/Adventure mode.
- Eleven native profile-backed professions with configurable rewards and anti-farm cooldowns. Event sources include gathering, mature crops, fishing, hostile kills, crafting, furnace extraction, anvil/smithing use, potion use, exploration and completed Marketplace transactions.
- Nether Star Skills page link to a profession progress view, plus Admin & Developer Systems controls for combat, equipment, gathering and profession feature switches.

**Batch 5 verification state:** focused tests are committed for profession progression, safe-zone bounds, combat-tag expiry and boss phase/contribution calculations. They have not been executed. No clean Gradle build, JAR, Paper runtime or Java/Bedrock feature acceptance is recorded.

**Deliberate defaults:** safe-zone region list empty; armour bonuses disabled; vein mining/tree felling disabled; boss rank disabled; boss bonus loot empty; elemental multipliers neutral. These settings are not production enablement. Existing vanilla anvil/grindstone repair and Forge upgrade paths remain the equipment maintenance/upgrade route; no new melee weapon catalogue is approved.

**Release status remains NOT READY.** The release gate still requires a successful clean Gradle build/test/package, a verified JAR, disposable Paper startup and feature acceptance, plus Java/Bedrock checks. No MineKeep deployment is authorised.


## 14. Batch 8 integration and private-candidate status — 2026-11-10

Batch 8 source hardening is complete on `feature/standalone-core`:

- Legacy mechanics registration now runs as an isolated bootstrap stage. A failure is recorded without aborting the native module registry and later startup stages.
- Reward-ledger construction is independently guarded and diagnosed so unrelated native modules can continue.
- Module registration, dependency handling, feature defaults, menu/permission boundaries, profile/economy recovery, Java/Bedrock pack utilities and the build-artifact workflow have been reviewed.
- The build workflow is configured to run `clean test build`, inspect the plugin JAR, calculate SHA-256 and retain logs, test reports and artifacts when GitHub Actions executes.
- [Batch 8 Completion](BATCH_8_COMPLETION.md) records the operator backup/restore procedure and the private candidate gates.

### Current evidence boundary

The repository source and workflow configuration do not constitute a successful build. At this handover there is no verified clean Gradle run, complete test report, JAR/checksum, disposable Paper runtime acceptance, Java client acceptance or Bedrock device acceptance. A workflow that fails before executing build steps is treated as runner infrastructure noise, not as a compiler result; it must not be described as a passing build.

### Keep gated

- Trade and Forge remain disabled until their individual transaction and restart-recovery acceptance gates pass.
- Batch 7 Adventure and Vehicle mechanics remain disabled by default.
- The 5 Sleeves profile remains disabled on normal Platinum.
- Safe zones require deliberate region configuration; unverified balance-changing mechanics remain disabled or neutral.
- Custom Bedrock pack delivery remains pending confirmation of the MineKeep-managed proxy and supported delivery route.

### Operator backup and restore

The current process requires a complete backup of a disposable test server before installation and a restore drill before candidate acceptance. It is a documented operator procedure; the plugin does not yet provide one-click whole-server backup/restore orchestration. Per-profile and ledger recovery protections are not a substitute for a full server backup.

**Release status: NOT READY.** No merge to `master`, public release, MineKeep installation, production configuration change or player-data migration is authorised by this status update.


> **V1 closeout continuation — 2026-11-15:** The Owner has since authorised source, test and documentation closeout plus an attempt at a clean Java 25 Gradle clean test build. This supersedes the older source-only execution restriction above. Current branch work includes bounded no-follow profile snapshot reads/copies, tombstone interrupted-claim validation and item decoding tests, menu status/Forge blueprint visibility fixes, `/pay` tab completion repair, and shutdown-safe performance notices. Economy journal compaction remains intentionally deferred; the current journal stays append-only until a checkpoint/generation manifest exists. The latest GitHub Actions build and index jobs still fail before any steps are exposed and have no job logs; no Gradle execution or test result is established. Status remains **UNVERIFIED / NOT READY**. No JAR installation, MineKeep change, deployment, merge, release or player-data migration is authorised. See [V1 Snapshot](PLATINUM_CORE_V1_SNAPSHOT_2026-11-15.md) and [Active Work](ACTIVE_WORK.md).


> **Execution restriction reaffirmed — 2026-11-15 (latest instruction):** The Owner subsequently directed that all tests, Gradle builds, GitHub Actions runs and JAR creation be deferred until later. This latest instruction overrides any earlier attempt/authorisation mentioned above. The ongoing work is source and documentation only; do not start verification or packaging until the Owner explicitly asks. The branch remains unverified and release status remains **NOT READY**.


> **Source continuation addendum — 2026-11-15:** Subsequent source-only work added bounded character-build PvE damage and Survival stamina-capacity consumers, player-facing Wildlife Survey and checkpoint-racing pages, state-aware companion NPC rescue actions, and mob distance/depth source-gate corrections. Regression-test source was added for the new pure policies. Per the latest Owner instruction, none of these tests have been run and no Gradle build, Actions run or JAR has been produced. All relevant feature flags remain disabled by default. Release status remains **UNVERIFIED / NOT READY**.
