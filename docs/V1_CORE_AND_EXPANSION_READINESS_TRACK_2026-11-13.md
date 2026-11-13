# PlatinumBridge V1 — Core and Expansion Readiness Track

**Date:** 2026-11-13  
**Repository:** `platinumsoundz/PlatinumBridge`  
**Working branch:** `feature/standalone-core`  
**Purpose:** Keep V1 moving through small, self-contained improvements while making the infrastructure and shared core reliable enough to support the larger V2 feature catalogue.

## 1. Product direction

V1 should not become a second, smaller V2 gameplay expansion. Its remaining work should concentrate on:

- finishing small, useful upgrades already approved for V1;
- hardening shared infrastructure that multiple features depend on;
- making modules, permissions, configuration, persistence and UI predictable;
- documenting exactly what is implemented versus what still needs runtime acceptance;
- avoiding large new gameplay systems until their foundations are ready.

The universal V2 plan remains intact. This document does not replace, shrink, renumber or cancel it.

## 2. Existing completion baseline

- Setup/source-hardening batches **B1–B39** are complete in source.
- **B40** added the protected setup transaction executor.
- **B41** completed the final source/readiness audit.
- The tracked B1–B41 source sequence is **41/41 complete**. The B40–B41 work is recorded under the V2-08 protected-setup sequence; it must not be relabelled as V1-only work.
- A later V2-08 B42 document is a final closeout/readiness report that consolidates the completed B40–B41 work; it does not change the historical B1–B41 source count or represent an unfinished V1 feature batch.
- Source completion is not release readiness. No build, test, CI, Paper runtime, Java/Bedrock acceptance or live-server verification is implied.

## 3. Requested upgrades already represented in active source

These items must not be treated as abandoned merely because an earlier implementation snapshot was archived.

| Requested feature | Current active-source evidence | Correct status |
|---|---|---|
| Per-item Equipment Mastery | `EquipmentMasteryModule`, module registration, player menu page and configuration | Implemented in source; runtime/balance acceptance unverified |
| Tree felling | `GatheringChainService`, axe/natural-leaf checks, bounded chain rules and configuration | Implemented in source; protection/performance acceptance unverified |
| Safe vein mining | `GatheringChainService`, pickaxe/sneak checks, bounded connected-ore rules and configuration | Implemented in source; protection/performance acceptance unverified |
| Woodcutter profession | Profession source and configuration entries | Present in active source; catalogue/reward parity and acceptance still require reconciliation |
| Forager profession | Profession source and configuration entries | Present in active source; catalogue/reward parity and acceptance still require reconciliation |

The archive branch is a preservation snapshot, not a decision to abandon Owner-requested features. Reconcile its unique work against active source and the V2 feature register; do not copy duplicate implementations or mark an existing feature missing just because its first design appeared in the archive.

## 3A. CMD-01 command-root completion

CMD-01's source scope is complete on the working branch:

- `/population` is a declared direct root and dispatches to the existing population handler.
- `/platinum:menu` is registered through the Bukkit fallback namespace using the correct fallback-prefix/label order, with collision detection.
- `/grave` and `/tombstones` are declared command roots sharing one handler.
- Tombstone commands support owner listing, paginated public listing after the ten-minute protection window, UUID retrieval and permission-gated read-only recovery review.

The plugin descriptor is now `platinum-core`. CORE-01 preserves the old identity safely: startup moves `plugins/platinum-core-v1` only when the new folder is absent or empty, and fails closed without merging if both contain data. All identified plugin-derived persistent-data keys now route through the stable `platinum-core-v1` namespace helper, including items, sleeves, companions, vehicles, spawners, equipment mastery, survival/event markers, mob profiles/behaviours, population NPCs, menus, encounter/dungeon state, trades, spawn-village tools, property furniture, forge/shop markers and tombstones. The preferred short menu alias and the old namespaced alias are collision-checked. CORE-01 is source complete; next-enable migration and runtime command registration remain unverified.
## 3B. CORE-03 module lifecycle source checkpoint

Existing lifecycle foundations were reviewed and hardened on 2026-11-13:

- Modules are registered before startup, validate stable IDs and dependencies, and start in dependency-resolved order.
- Failed or intentionally blocked startup rolls back module-owned resources; shutdown follows reverse startup order.
- ModuleContext tracks listener registrations and scheduled tasks for cleanup.
- Listener cleanup is now registered before Bukkit handler registration, so partial registration failures are also covered by rollback.
- Repeating and one-shot scheduled tasks now check a context-wide active gate before invoking module code. Closing the context disables that gate before cancelling tracked tasks, preventing a late task from running after shutdown.
- Resource cleanup continues after individual close failures and records diagnostics.
- Module state lookup now safely handles null/blank IDs.
- Existing source tests cover dependency ordering/cycles, cleanup continuation, task failure gates and event compatibility. They have not been run.

**Status:** CORE-03 source implemented/reviewed; build and runtime verification deferred.
## 3C. CORE-04 feature gates and readiness source review

The existing feature registry already provides stable feature IDs, independent config paths, default-off declarations where required, cross-module feature dependencies, cycle/missing-dependency blocking, immutable readiness snapshots and human-readable block reasons. Registration of each module's feature declarations is atomic. Existing tests cover enabled/disabled/default states, startup-time resolution, missing dependencies, cycles, invalid declarations and immutable snapshots.

**Status:** CORE-04 source foundation reviewed and present; additional feature declarations remain owned by their feature batches rather than being duplicated in this readiness track.

## 3F. CORE-07 configuration transaction source review

- `AtomicConfigStore` validates YAML before replacement, preserves the previous valid file as a backup, bounds config size, forces the temporary file and uses atomic replacement where supported.
- `ConfigSaveTransaction` applies, persists and rolls back in-memory state; it preserves both the original failure and any rollback failure.
- `ConfigurationEngine` provides read-only candidate previews and change-impact reporting. General runtime reload refuses changed paths; the narrow protected-setup reload accepts only the exact setup allowlist and verifies the expected snapshot fingerprint.
- Existing source tests cover atomic save/backup, unsafe paths, oversized config, mutation/persistence rollback and configuration reload contracts. They have not been run.

**Status:** CORE-07 source foundations present and reviewed; restart-required paths remain the safe fallback. Runtime acceptance deferred.

## 3G. CORE-08 menu and inventory safety source checkpoint

- The main menu uses a dedicated holder/page model and stable persistent-data keys; menu access items are protected against dropping, moving between hands, shift-clicking, cursor swaps and storage in other inventories.
- Dragging is handled separately for the sell-preview page and normal menu pages so the intentional sell workflow is retained while other top-inventory mutation is blocked.
- Tombstone inventory clicks and drags are cancelled; the YAML record remains the only item authority.
- Accessibility, localization, consistent phone/controller layouts and a complete cross-menu ownership review remain open.

**Status:** Inventory-safety foundations present; broader UI polish and acceptance remain open.
## 3E. CORE-06 permission/capability source checkpoint

- Added central capability IDs for tombstone recovery review, VIP Ender Chest, World Atlas and the seven Living Population permission nodes.
- `/grave review` now checks the central `admin.tombstones.review` capability; `/population` spawn/debug entry points use the central population capability mappings; player-menu VIP and Atlas gates use `vip.ender-chest` and `explorer.atlas`; the admin menu's developer indicator uses `developer.tools`.
- Added source tests proving these capabilities map to their dedicated permission nodes and do not inherit moderator-report or unrelated staff access.
- The full permission matrix is still open: NPC action-specific permissions, all command roots, menu actions, module listeners and third-party protection adapters need one cross-reference pass.

**Status:** CORE-06 partial source implementation; full matrix and runtime permission acceptance remain open.
## 3D. CORE-05 persistence and recovery hardening

- Existing source contains bounded, backup-aware stores for profiles, community, properties, Atlas, shop ledgers, population identities/behaviour/inventories/life-state, economy journals, tombstones and server-setup transactions. Their recovery policies are store-specific; do not assume one store's backup rules apply to another.
- Audit logging now uses a dedicated bounded JSONL storage component: 64 MiB per segment, up to 32 segments per UTC day, 64 KiB per record, symlink/path checks, forced append writes, rollback to the prior file length on a caught append failure, and startup repair of an incomplete final line only.
- Audit record fields are bounded before queueing. The audit module fails closed if its existing log segments cannot be safely recovered; other modules continue through the module registry's failure isolation.
- Existing audit queueing still batches writes on the server thread every 20 ticks. A sudden process/power loss can still lose records accepted into memory but not yet flushed; `record()` means queued, not synchronously durable. This limitation is explicit and should be revisited if strict write-through auditing becomes a release requirement.
- Added source tests for incomplete-tail recovery, append after recovery and oversized-line rejection. They have not been run.

**Status:** Audit storage source hardening implemented; full store-by-store corruption/crash matrix and runtime acceptance remain open.
## 3H. CORE-09 server-profile preview foundation

- Existing `ServerSetupProfile` defines Survival, RPG, Town & Community, Minigames and Custom as descriptive profiles; selection is preview-only.
- `ServerSetupPlanBuilder` accepts only explicit proposals against a captured snapshot and rejects unsupported or missing setting paths. It does not infer defaults or apply changes.
- Plans are immutable, fingerprinted and require owner confirmation for effective changes. Individual approvals are bound to the exact plan/snapshot and expire after 15 minutes; readiness rechecks current values and spawn constraints.
- The protected setup executor remains a separate approval-gated path; this profile preview does not execute setup.

**Status:** CORE-09 preview/approval foundations present; user-facing preset comparison and onboarding polish remain open.

## 3I. CORE-10–CORE-12 remaining readiness work

- **CORE-10:** onboarding, optional profile import/export and reversible first-run recovery remain future source work. No automatic player-profile migration is authorised by this track.
- **CORE-11:** versioned read-only Platinum API v1 and content-definition foundations already exist. Extension compatibility inventory, schema/version guarantees and example-plugin acceptance remain open.
- **CORE-12:** release evidence, supported Paper/Java matrix, Java/Bedrock interaction capability table and a release-readiness review remain open. No builds, tests, CI or runtime acceptance will be performed under the current source-only instruction.
## 4. Current approved source work

### CMD-01 — command naming and routing

**Status: Source complete (unverified).**

- Direct `/population` root routed through the existing population handler.
- Preferred `/platinum:menu` short alias, automatic `/platinum-core:menu` plugin namespace and collision-checked `/platinum-core-v1:menu` compatibility alias.
- `/grave` and `/tombstones` roots share one tombstone handler.
- The plugin descriptor is now `platinum-core`. The previous `plugins/platinum-core-v1` data folder is moved intact only when the new folder is absent or empty. If both contain data, startup stops safely and preserves both; no automatic merge or overwrite is attempted. Persistent item/NPC/menu/tombstone keys continue using the original `platinum-core-v1` PDC namespace.

### ER-01 to ER-05 — Emergency Respawn and Permanent Tombstones

- Confirmed Emergency Respawn menu flow.
- Durable UUID-owned death records and save-before-clear death-drop capture.
- Fixed 10-minute owner-only access, then public access.
- No automatic expiry.
- Protected chest marker with a standing sign beside it showing the player's display name, cause and date/time; right-click either marker to open. Virtual-record fallback remains available if no safe loaded location exists.
- Per-stack and claim-all retrieval with a durable pending-claim state.
- Ambiguous interrupted claims are locked for manual review, never automatically replayed.
- Feature gates default off until disposable-server acceptance.

These batches are **source implemented, unverified**. The durable YAML record is authoritative; the physical chest is a marker, not a second copy of the items. Operator-led recovery remains required for ambiguous claims.

## 5. Proposed V1 Core Readiness batches

These are deliberately small, infrastructure-first slices mapped to the existing V2 work so no second roadmap is created.

| V1 slice | Focus | Source status | Existing V2 alignment |
|---|---|---|---|
| CORE-01 | Plugin identity, persistent-data namespace and data-folder compatibility | **Complete (unverified)** | CMD-01; V2-04G |
| CORE-02 | Source review and acceptance documentation for death recovery | **Source/spec complete; runtime acceptance pending** | ER-01–ER-05; V2-03D |
| CORE-03 | Module listener/task/service ownership, clean startup failure and shutdown | **Source complete (unverified)** | V2-02C3 |
| CORE-04 | Stable feature IDs, independent gates, readiness reasons and safe disabled routing | Planned | V2-02D |
| CORE-05 | Store-by-store persistence, backup, corruption and interrupted-transaction recovery matrix | Planned | V2-03D |
| CORE-06 | Full command/menu/listener/service permission and capability matrix | Planned | V2-04G |
| CORE-07 | Safe configuration prepare/apply/rollback contracts; restart-required fallback | Planned | V2-04E2 |
| CORE-08 | UI/HUD ownership, inventory safety, accessibility and localization | Planned | V2-06C3, V2-06D2, V2-06E2 |
| CORE-09 | Read-only server-profile preset preview and first-run setup design | Planned | V2-02C2, V2-07B1 |
| CORE-10 | Optional player onboarding, profile import/export and reversible setup recovery | Planned | V2-07B2, V2-07B3 |
| CORE-11 | Public API/content extension contract and compatibility inventory | Planned | V2-04F, V2-26 |
| CORE-12 | Release-readiness evidence, Paper compatibility and Java/Bedrock capability matrix | Planned | V2-27 |

Each slice needs its own detailed acceptance criteria before implementation. Existing source should be reused rather than rebuilt. Do not turn this list into permission to implement the whole V2 catalogue inside V1.

## 5A. Full V2 catalogue reference

The earlier nine-phase summary is only a navigation aid, not the full roadmap. The approved [Universal Modular Platform Master Plan](PLATINUMBRIDGE_V2_UNIVERSAL_PLATFORM_PLAN.md) contains 23 catalogue domains (A–W), covering core foundations; character/RPG; combat/magic; items/crafting; professions/gathering; survival; mobs/ecology; quests/NPCs; exploration/travel; dungeons; economy; social/community; land/protection; spawn/onboarding; events; UI/accessibility; administration/security; APIs/integrations; housing/settlements; world lifecycle; network support; retention/collections; and server modes/minigames.

The [V2 Phases and Batches](PLATINUMBRIDGE_V2_PHASES_AND_BATCHES.md) plan contains V2-00 through V2-27 plus dependency-driven sub-batches. The [Universal Feature Register](PLATINUMBRIDGE_V2_FEATURE_REGISTER.md) separately tracks 30 feature families and their detailed source/acceptance status. None of these catalogues are replaced by the focused V1 readiness slices.
## 6. V2 remains the full feature roadmap

The canonical V2 programme remains:

- **28 numbered batches:** V2-00 through V2-27.
- **30 feature families** in the universal feature register.
- Additional dependency-driven sub-batches, including V2-02C2/C3/D, V2-03D, V2-04E2/G, V2-06C3/D2/E2 and V2-07B1/B2/B3.
- Gameplay expansion remains organised around character progression, combat, items, survival, professions, mobs, quests, NPCs, exploration, dungeons, economy, community, land, events, world lifecycle, networking, administration, APIs/content packs and release engineering.

The nine-phase overview is only a summary. The detailed phases/batches plan and universal feature register remain authoritative.

## 7. Operating restrictions

- Source code and documentation only until the Owner changes the instruction.
- Do not run builds, tests, CI or compilation.
- Do not connect to, install on, configure or otherwise change MineKeep or any live server.
- Do not merge, deploy, release, migrate live data or alter player/world data.
- Mark source work **Implemented (unverified)** until the separate verification gate is completed.


- Added central capability IDs for tombstone recovery review, VIP Ender Chest, World Atlas and the seven Living Population permission nodes.
- `/grave review` now checks the central `admin.tombstones.review` capability; `/population` spawn/debug entry points use the central population capability mappings; player-menu VIP and Atlas gates use `vip.ender-chest` and `explorer.atlas`; the admin menu's developer indicator uses `developer.tools`.
- Added source tests proving these capabilities map to their dedicated permission nodes and do not inherit moderator-report or unrelated staff access.
- The full permission matrix is still open: NPC action-specific permissions, all command roots, menu actions, module listeners and third-party protection adapters need one cross-reference pass.

**Status:** CORE-06 partial source implementation; full matrix and runtime permission acceptance remain open.
## 3D. CORE-05 persistence and recovery hardening

- Existing source contains bounded, backup-aware stores for profiles, community, properties, Atlas, shop ledgers, population identities/behaviour/inventories/life-state, economy journals, tombstones and server-setup transactions. Their recovery policies are store-specific; do not assume one store's backup rules apply to another.
- Audit logging now uses a dedicated bounded JSONL storage component: 64 MiB per segment, up to 32 segments per UTC day, 64 KiB per record, symlink/path checks, forced append writes, rollback to the prior file length on a caught append failure, and startup repair of an incomplete final line only.
- Audit record fields are bounded before queueing. The audit module fails closed if its existing log segments cannot be safely recovered; other modules continue through the module registry's failure isolation.
- Existing audit queueing still batches writes on the server thread every 20 ticks. A sudden process/power loss can still lose records accepted into memory but not yet flushed; `record()` means queued, not synchronously durable. This limitation is explicit and should be revisited if strict write-through auditing becomes a release requirement.
- Added source tests for incomplete-tail recovery, append after recovery and oversized-line rejection. They have not been run.

**Status:** Audit storage source hardening implemented; full store-by-store corruption/crash matrix and runtime acceptance remain open.
## 4. Current approved source work

### CMD-01 — command naming and routing

**Status: Source complete (unverified).**

- Direct `/population` root routed through the existing population handler.
- Preferred `/platinum:menu` short alias, automatic `/platinum-core:menu` plugin namespace and collision-checked `/platinum-core-v1:menu` compatibility alias.
- `/grave` and `/tombstones` roots share one tombstone handler.
- The plugin descriptor is now `platinum-core`. The previous `plugins/platinum-core-v1` data folder is moved intact only when the new folder is absent or empty. If both contain data, startup stops safely and preserves both; no automatic merge or overwrite is attempted. Persistent item/NPC/menu/tombstone keys continue using the original `platinum-core-v1` PDC namespace.

### ER-01 to ER-05 — Emergency Respawn and Permanent Tombstones

- Confirmed Emergency Respawn menu flow.
- Durable UUID-owned death records and save-before-clear death-drop capture.
- Fixed 10-minute owner-only access, then public access.
- No automatic expiry.
- Protected chest marker with a standing sign beside it showing the player's display name, cause and date/time; right-click either marker to open. Virtual-record fallback remains available if no safe loaded location exists.
- Per-stack and claim-all retrieval with a durable pending-claim state.
- Ambiguous interrupted claims are locked for manual review, never automatically replayed.
- Feature gates default off until disposable-server acceptance.

These batches are **source implemented, unverified**. The durable YAML record is authoritative; the physical chest is a marker, not a second copy of the items. Operator-led recovery remains required for ambiguous claims.

## 5. Proposed V1 Core Readiness batches

These are deliberately small, infrastructure-first slices mapped to the existing V2 work so no second roadmap is created.

| V1 slice | Focus | Source status | Existing V2 alignment |
|---|---|---|---|
| CORE-01 | Plugin identity, persistent-data namespace and data-folder compatibility | **Complete (unverified)** | CMD-01; V2-04G |
| CORE-02 | Source review and acceptance documentation for death recovery | **Source/spec complete; runtime acceptance pending** | ER-01–ER-05; V2-03D |
| CORE-03 | Module listener/task/service ownership, clean startup failure and shutdown | **Source complete (unverified)** | V2-02C3 |
| CORE-04 | Stable feature IDs, independent gates, readiness reasons and safe disabled routing | Planned | V2-02D |
| CORE-05 | Store-by-store persistence, backup, corruption and interrupted-transaction recovery matrix | Planned | V2-03D |
| CORE-06 | Full command/menu/listener/service permission and capability matrix | Planned | V2-04G |
| CORE-07 | Safe configuration prepare/apply/rollback contracts; restart-required fallback | Planned | V2-04E2 |
| CORE-08 | UI/HUD ownership, inventory safety, accessibility and localization | Planned | V2-06C3, V2-06D2, V2-06E2 |
| CORE-09 | Read-only server-profile preset preview and first-run setup design | Planned | V2-02C2, V2-07B1 |
| CORE-10 | Optional player onboarding, profile import/export and reversible setup recovery | Planned | V2-07B2, V2-07B3 |
| CORE-11 | Public API/content extension contract and compatibility inventory | Planned | V2-04F, V2-26 |
| CORE-12 | Release-readiness evidence, Paper compatibility and Java/Bedrock capability matrix | Planned | V2-27 |

Each slice needs its own detailed acceptance criteria before implementation. Existing source should be reused rather than rebuilt. Do not turn this list into permission to implement the whole V2 catalogue inside V1.

## 6. V2 remains the full feature roadmap

The canonical V2 programme remains:

- **28 numbered batches:** V2-00 through V2-27.
- **30 feature families** in the universal feature register.
- Additional dependency-driven sub-batches, including V2-02C2/C3/D, V2-03D, V2-04E2/G, V2-06C3/D2/E2 and V2-07B1/B2/B3.
- Gameplay expansion remains organised around character progression, combat, items, survival, professions, mobs, quests, NPCs, exploration, dungeons, economy, community, land, events, world lifecycle, networking, administration, APIs/content packs and release engineering.

The nine-phase overview is only a summary. The detailed phases/batches plan and universal feature register remain authoritative.

## 7. Operating restrictions

- Source code and documentation only until the Owner changes the instruction.
- Do not run builds, tests, CI or compilation.
- Do not connect to, install on, configure or otherwise change MineKeep or any live server.
- Do not merge, deploy, release, migrate live data or alter player/world data.
- Mark source work **Implemented (unverified)** until the separate verification gate is completed.
