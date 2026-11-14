> **V2-03E checkpoint — 2026-11-14:** Added a durable, bounded Forge operation/compensation journal with PREPARED → DEBITED → COMMITTING → COMMITTED and COMPENSATION_PENDING → REFUNDED / MANUAL_REVIEW paths. Unresolved records block further Forge upgrades; restart recovery does not auto-refund ambiguous inventory state. Added journal tests, authored but not run. See `PLATINUMBRIDGE_V2_03E_FORGE_COMPENSATION_JOURNAL_2026-11-14.md`.  
> **V2-01F checkpoint — 2026-11-14:** Admin/RPG menu configuration changes now share success-audit recording. Combat settings were routed through the transactional save helper; Survival setting changes record audit only after config persistence and recipe refresh succeed. Existing rollback behaviour retained. Source-only, unverified. See `PLATINUMBRIDGE_V2_01F_ADMIN_MENU_CONFIGURATION_AUDIT_2026-11-14.md`.  
> **V2-01E checkpoint — 2026-11-14:** Focused command-route review found and fixed two audit/readiness gaps: staff medical supply issuance now checks Survival module readiness and records a success audit event; denied moderation capability checks now record permission-denied audit events. Changes are source-only and unverified. See `PLATINUMBRIDGE_V2_01E_COMMAND_SECURITY_AUDIT_SLICE_1_2026-11-14.md`.  
> **V2-01D checkpoint — 2026-11-14:** Audited the 29 registered built-in NPC actions. Each action ID and permission maps to a matching `CapabilityService` capability. Added a whole-registration regression test; test authored only, not run. See `PLATINUMBRIDGE_V2_01D_NPC_ACTION_AUTHORIZATION_CROSSWALK_2026-11-14.md`.  
> **V2-01C checkpoint — 2026-11-14:** Added a whole-registry regression test ensuring all 67 standard capabilities map to permission nodes declared in `plugin.yml`. Static comparison found 46 distinct mapped nodes, all declared; the extra descriptor node is the moderator parent role. Test authored only, not run. Detailed scope and remaining action-route audit: `PLATINUMBRIDGE_V2_01C_CAPABILITY_DESCRIPTOR_CONSISTENCY_2026-11-14.md`.  
> **Source-only boundary unchanged:** no tests/builds/compilation/CI/JAR/Paper/client/server/MineKeep/deployment/merge/release operations. Active branch `feature/standalone-core`; `master` remains legacy/reference.

> **V2-01F checkpoint — 2026-11-14:** Admin/RPG menu configuration changes now share success-audit recording. Combat settings were routed through the transactional save helper; Survival setting changes record audit only after config persistence and recipe refresh succeed. Existing rollback behaviour retained. Source-only, unverified. See `PLATINUMBRIDGE_V2_01F_ADMIN_MENU_CONFIGURATION_AUDIT_2026-11-14.md`.  
> **V2-01E checkpoint — 2026-11-14:** Focused command-route review found and fixed two audit/readiness gaps: staff medical supply issuance now checks Survival module readiness and records a success audit event; denied moderation capability checks now record permission-denied audit events. Changes are source-only and unverified. See `PLATINUMBRIDGE_V2_01E_COMMAND_SECURITY_AUDIT_SLICE_1_2026-11-14.md`.  
> **V2-01D checkpoint — 2026-11-14:** Audited the 29 registered built-in NPC actions. Each action ID and permission maps to a matching `CapabilityService` capability. Added a whole-registration regression test; test authored only, not run. See `PLATINUMBRIDGE_V2_01D_NPC_ACTION_AUTHORIZATION_CROSSWALK_2026-11-14.md`.  
> **V2-01C checkpoint — 2026-11-14:** Added a whole-registry regression test ensuring all 67 standard capabilities map to permission nodes declared in `plugin.yml`. Static comparison found 46 distinct mapped nodes, all declared; the extra descriptor node is the moderator parent role. Test authored only, not run. Detailed scope and remaining action-route audit: `PLATINUMBRIDGE_V2_01C_CAPABILITY_DESCRIPTOR_CONSISTENCY_2026-11-14.md`.  
> **Source-only boundary unchanged:** no tests/builds/compilation/CI/JAR/Paper/client/server/MineKeep/deployment/merge/release operations. Active branch `feature/standalone-core`; `master` remains legacy/reference.

> **V2-01E checkpoint — 2026-11-14:** Focused command-route review found and fixed two audit/readiness gaps: staff medical supply issuance now checks Survival module readiness and records a success audit event; denied moderation capability checks now record permission-denied audit events. Changes are source-only and unverified. See `PLATINUMBRIDGE_V2_01E_COMMAND_SECURITY_AUDIT_SLICE_1_2026-11-14.md`.  
> **V2-01D checkpoint — 2026-11-14:** Audited the 29 registered built-in NPC actions. Each action ID and permission maps to a matching `CapabilityService` capability. Added a whole-registration regression test; test authored only, not run. See `PLATINUMBRIDGE_V2_01D_NPC_ACTION_AUTHORIZATION_CROSSWALK_2026-11-14.md`.  
> **V2-01C checkpoint — 2026-11-14:** Added a whole-registry regression test ensuring all 67 standard capabilities map to permission nodes declared in `plugin.yml`. Static comparison found 46 distinct mapped nodes, all declared; the extra descriptor node is the moderator parent role. Test authored only, not run. Detailed scope and remaining action-route audit: `PLATINUMBRIDGE_V2_01C_CAPABILITY_DESCRIPTOR_CONSISTENCY_2026-11-14.md`.  
> **Source-only boundary unchanged:** no tests/builds/compilation/CI/JAR/Paper/client/server/MineKeep/deployment/merge/release operations. Active branch `feature/standalone-core`; `master` remains legacy/reference.

> **V2-01D checkpoint — 2026-11-14:** Audited the 29 registered built-in NPC actions. Each action ID and permission maps to a matching `CapabilityService` capability. Added a whole-registration regression test; test authored only, not run. See `PLATINUMBRIDGE_V2_01D_NPC_ACTION_AUTHORIZATION_CROSSWALK_2026-11-14.md`.  
> **V2-01C checkpoint — 2026-11-14:** Added a whole-registry regression test ensuring all 67 standard capabilities map to permission nodes declared in `plugin.yml`. Static comparison found 46 distinct mapped nodes, all declared; the extra descriptor node is the moderator parent role. Test authored only, not run. Detailed scope and remaining action-route audit: `PLATINUMBRIDGE_V2_01C_CAPABILITY_DESCRIPTOR_CONSISTENCY_2026-11-14.md`.  
> **Source-only boundary unchanged:** no tests/builds/compilation/CI/JAR/Paper/client/server/MineKeep/deployment/merge/release operations. Active branch `feature/standalone-core`; `master` remains legacy/reference.

> **V2-01C checkpoint — 2026-11-14:** Added a whole-registry regression test ensuring all 67 standard capabilities map to permission nodes declared in `plugin.yml`. Static comparison found 46 distinct mapped nodes, all declared; the extra descriptor node is the moderator parent role. Test authored only, not run. Detailed scope and remaining action-route audit: `PLATINUMBRIDGE_V2_01C_CAPABILITY_DESCRIPTOR_CONSISTENCY_2026-11-14.md`.  
> **Source-only boundary unchanged:** no tests/builds/compilation/CI/JAR/Paper/client/server/MineKeep/deployment/merge/release operations. Active branch `feature/standalone-core`; `master` remains legacy/reference.

> **V2-13 P4-03 checkpoint — 2026-11-13:** Mob rank selection now validates finite individual weights and a total probability budget of 100%; malformed/overcommitted weights fail closed to Common. Existing configured weights and stored rank identities are unchanged. Tests authored only. See `PLATINUMBRIDGE_V2_13_BATCH_P4_03_MOB_RANK_WEIGHT_SAFETY_2026-11-13.md`.  
> **Source-only boundary unchanged:** no tests/builds/compilation/CI/JAR/Paper/client/server/MineKeep/deployment/merge/release operations. Active branch `feature/standalone-core`; `master` remains legacy/reference.

> **V2-16 P5-01 checkpoint — 2026-11-13:** Dungeon run join/leave/start/fail/expiry now enforce monotonic timestamps; joining updates the run timestamp, and expiry cannot be converted into a rewardable failure. Tests authored only. See `PLATINUMBRIDGE_V2_16_BATCH_P5_01_DUNGEON_LIFECYCLE_SAFETY_2026-11-13.md`.  
> **V2-15 P5-01 checkpoint — 2026-11-13:** Teleport destination guards fail closed on provider exceptions; transfer/callback exceptions are isolated; optional HUD failure cannot strand the countdown. Atlas waypoint loads are now staged and fully validated before replacing in-memory state, with missing/non-numeric coordinates rejected. Tests authored only. See `PLATINUMBRIDGE_V2_15_BATCH_P5_01_TRAVEL_AND_ATLAS_SAFETY_2026-11-13.md`.  
> **V2-14 P5-01 checkpoint — 2026-11-13:** Expired guide dialogue no longer consumes a normal chat message; expiry is checked before interpreting the response. See `PLATINUMBRIDGE_V2_14_BATCH_P5_01_DIALOGUE_EXPIRY_SAFETY_2026-11-13.md`.  
> **Source-only boundary unchanged:** no tests/builds/compilation/CI/JAR/Paper/client/server/MineKeep/deployment/merge/release operations. Active branch `feature/standalone-core`; `master` remains legacy/reference.

> **V2-12 P4-02 checkpoint — 2026-11-13:** Active profession identity now uses a stable deterministic ID instead of the sorted-catalogue index. Added a one-time migration using the exact historical 13-profession order, preserving existing active jobs and XP. Tests authored only. See `PLATINUMBRIDGE_V2_12_BATCH_P4_02_STABLE_PROFESSION_IDENTITY_2026-11-13.md`.  
> **V2-11 P4-01 checkpoint — 2026-11-13:** Survival stamina eligibility now clamps stored stamina to the existing 0–100 range before action-cost checks; invalid values fail closed. No stamina balance values changed. Tests authored only. See `PLATINUMBRIDGE_V2_11_BATCH_P4_01_STAMINA_SAFETY_2026-11-13.md`.  
> **V2-10 P3-02 checkpoint — 2026-11-13:** Built-in Platinum Sword and Grappling Hook definitions now carry canonical schema-v2 display names and classification tags while preserving legacy IDs. No combat/rarity/durability balance was invented. Tests authored only. See `PLATINUMBRIDGE_V2_10_BATCH_P3_02_CANONICAL_ITEM_DEFINITIONS_2026-11-13.md`.  
> **Source-only boundary unchanged:** no tests/builds/compilation/CI/JAR/Paper/client/server/MineKeep/deployment/merge/release operations. Active branch `feature/standalone-core`; `master` remains legacy/reference.

> **V2-09 P3-01 checkpoint — 2026-11-13:** Ability cooldowns now use overflow-safe monotonic deadlines and reject unrepresentable durations. CombatService caches its immutable ordered modifier pipeline between registration changes. No damage/ability balance or derived-stat effects were changed. Tests authored only. See `PLATINUMBRIDGE_V2_09_BATCH_P3_01_COMBAT_ABILITY_SAFETY_2026-11-13.md`.  
> **V2-08 P2-03 checkpoint — 2026-11-13:** Added validated per-skill definitions, optional per-skill XP curves/caps, display/category metadata, linked-attribute and known reward-source metadata; retained existing skill IDs/counters/shared-curve defaults. Updated skill UI and fixed final-slot click mapping. Current UI capacity is 12 and larger catalogues fail closed pending pagination. Tests authored only. See `PLATINUMBRIDGE_V2_08_BATCH_P2_03_CONFIGURABLE_SKILL_CATALOGUE_2026-11-13.md`.  
> **Source-only boundary unchanged:** no tests/builds/compilation/CI/JAR/Paper/client/server/MineKeep/deployment/merge/release operations. Active branch `feature/standalone-core`; `master` remains legacy/reference.

> **V2-08 P2-02 checkpoint — 2026-11-13:** Added the canonical read-only `CharacterStatProvider` over existing CharacterBuildService formulas, with typed units, immutable snapshots and a disabled-feature no-bonus state. Character Build menu now consumes the shared provider. Leaderboard totals now use the live configured skill/profession catalogues; Woodcutter was added to the 13-profession default total. Tests authored only. See `PLATINUMBRIDGE_V2_08_BATCH_P2_02_CHARACTER_STAT_PROVIDER_2026-11-13.md`.  
> **V2-07B21 checkpoint — 2026-11-13:** Added an owner-only guided setup draft: profile → spawn mode → respawn mode → read-only preview. Sessions are memory-only, UUID-bound and expire after 15 minutes. Preview reuses the existing preset and spawn validators; individual approvals and the protected apply transaction remain separate. No new config/world/module apply routes. Tests authored only. See `PLATINUMBRIDGE_V2_07_BATCH_B21_GUIDED_OWNER_SETUP_WIZARD_2026-11-13.md`.  
> **Source-only boundary unchanged:** no tests/builds/compilation/CI/JAR/Paper/client/server/MineKeep/deployment/merge/release operations. Active branch `feature/standalone-core`; `master` remains legacy/reference.

> **V2-03D checkpoint — 2026-11-13:** Store-specific recovery acceptance matrix completed across profiles, economy, marketplace, shop, trade, Guild Bank, Forge, properties, community/mail and profile rewards. Forge refund identity now uses a typed deterministic compensation TransactionId, with source tests authored. Known gaps remain: no durable Forge compensation journal and no Guild Bank request/receipt identity across reconnects. Service-level Bukkit inventory/world fault injection and all test/build/runtime verification remain pending. See `PLATINUMBRIDGE_V2_03_BATCH_D_STORE_RECOVERY_ACCEPTANCE_2026-11-13.md`. Next phase: V2-04 shared permissions, events, API and configuration.

> **V2-02C2 / C3 source checkpoint — 2026-11-13:** Server-profile presets now cover Survival/SMP, RPG, Town & Community, Minigames, Hardcore, Prison, Skyblock/OneBlock, Creative and Custom. `/platinum setup preview` includes read-only module recommendations, dependency/readiness impacts, current feature states, world ownership assumptions, menu effects, unsupported capabilities and a deterministic fingerprint. No setup apply path was expanded. Module resource ownership review covered all 35 registered module entry points; two direct scheduler escapes were fixed (HUD join callback and Survival medical treatment) by routing them through `ModuleContext`. Tests are authored, not run. See `PLATINUMBRIDGE_V2_02_BATCH_C2_SERVER_PROFILE_PRESETS_2026-11-13.md` and `PLATINUMBRIDGE_V2_02_BATCH_C3_MODULE_RESOURCE_OWNERSHIP_2026-11-13.md`. **V2-02D module-feature adoption is COMPLETE:** 85 stable feature IDs across 21 feature-owning modules are registered/migrated; all 35 module entry points have been reviewed. Fourteen modules expose only module switches or tuning values in their entry points; bootstrap-owned systems remain outside the module registry by design. See `PLATINUMBRIDGE_V2_02_BATCH_D_FEATURE_LEVEL_ADOPTION_2026-11-13.md`. **Next: V2-03D persistence/recovery acceptance design.** Deeper nested-service ownership tracing, runtime fault injection and Java/Bedrock acceptance remain open. Source-only restrictions unchanged.

> **V2-01B exit — 2026-11-13:** Source-level feature-row reconciliation is COMPLETE for all 30 V2 feature-register families. The family crosswalk records source/module, configuration gates, player/staff routes, capability boundaries, durable state, representative test-source anchors and limitations. Static inventory now matches across 35 bootstrap registrations, 35 config switches and 35 expected-default test rows; 47 permission nodes / 67 named capabilities are cross-referenced. Three source corrections in this pass: remove excluded 5 Sleeves menu/command routes while preserving prototype data; explicitly declare Population module default; add Equipment Mastery to module-default test map; plus a clean optional Profession→Economy payout guard and unrun source test. See `PLATINUMBRIDGE_V2_01B_FEATURE_RECONCILIATION_2026-11-13.md`, `PLATINUMBRIDGE_V2_01B_FEATURE_CROSSWALK_2026-11-13.md` and `PLATINUMBRIDGE_V2_01B_MODULE_DEPENDENCY_RECHECK_2026-11-13.md`. **Next batch: V2-02C2 — server-profile preset model and read-only preview.** Broader V2-01 action-level/resource/runtime/Java-Bedrock audit remains open. Source-only restrictions unchanged; no tests/builds/CI/JAR/runtime/server/deployment/merge/release performed.

> **V2-01B family crosswalk added — 2026-11-13:** Added `PLATINUMBRIDGE_V2_01B_FEATURE_CROSSWALK_2026-11-13.md`, mapping all 30 V2 feature families to current owner modules, primary configuration gates, player/staff routes, durable state and representative test-source anchors. Linked the current CORE-05/06/07/08/11/12 evidence and refreshed historical V2-01 Part 3/5 notes to distinguish their 2026-11-12 snapshot from the active branch. This remains a family-level crosswalk, not a claim that all nested features or test assertions are audited. **V2-01B remains IN PROGRESS.** No tests/builds/CI/runtime/server actions were performed.

> **V2-01B progress — 2026-11-13:** Active-branch source reconciliation has continued. Added [Source Package Evidence Index](PLATINUMBRIDGE_V2_01B_SOURCE_PACKAGE_EVIDENCE_2026-11-13.md), corrected the inventory to 35 registered modules / 35 explicit module switches / 47 declared permission nodes, removed the held 5 Sleeves player-menu/developer-menu/`/platinum sleeves` routes while preserving prototype code and stored profile fields, and added the missing explicit `core.modules.population.enabled: true` default plus its configuration test row. Refreshed [Menu Action Matrix](MENU_ACTION_MATRIX.md) and linked CORE-05/06/07/08/11/12 cross-cutting evidence into V2-01B. **Tests remain unrun; no build, CI, JAR, runtime, Java/Bedrock client or live-server action was performed.** V2-01B is still IN PROGRESS; detailed per-feature config/route/capability/persistence/test/compatibility mapping remains open. Latest source checkpoint before this handover update: `c5b128850a5bbf997f73202b25a305bfde35b02f`.

> **V2 source programme resumed — 2026-11-13:** Owner instruction: proceed from V2-01 through V2-27 without routine pauses, stopping only for a genuine Owner decision or necessary user verification. Active branch: `feature/standalone-core`; source head before this documentation update: `e93c3ced9919c9bd341897845990b44983906bb1`. Current batch: **V2-01B — feature-row and evidence reconciliation (IN PROGRESS)**. The active-branch inventory was rechecked: 35 registered modules and 47 declared `platinum.*` permission nodes; see `PLATINUMBRIDGE_V2_01B_FEATURE_RECONCILIATION_2026-11-13.md`. Work boundary remains source/docs only: tests may be authored but not run; no build, compilation, CI, JAR, Paper runtime, Java/Bedrock client, MineKeep/live server, deployment, merge or release.

> **CORE-12 closeout — 2026-11-13:** Declared Paper API 26.1.2 / Java 25 target and release evidence/compatibility gates documented in `docs/CORE_12_RELEASE_EVIDENCE_COMPATIBILITY_MATRIX_2026-11-13.md`. Bedrock remains UNKNOWN without an optional provider; no Geyser/Floodgate adapter or Java/Bedrock acceptance is claimed. Release remains NOT READY; builds/tests/CI/JAR/server/client verification were not run. CORE-05 through CORE-12 source/documentation pass is now closed.
> **CORE-11 closeout — 2026-11-13:** Public API v1.0, four wired Bukkit events, legacy RewardProvider boundary and canonical content contract reviewed/documented in `docs/CORE_11_PUBLIC_API_CONTENT_EXTENSION_CONTRACT_2026-11-13.md`. Hardened content schema ceiling, YAML directory/file bounds and symlink checks; froze the content registry after startup and added source tests (not run). Separate API-only artifact and third-party/Java-Bedrock compatibility acceptance remain open. CORE-12 is next.
> **CORE-10 closeout — 2026-11-13:** Added optional six-step player onboarding with persisted progress and status/complete/skip/resume commands. Added bounded same-UUID profile export/import; export is server-side, import is staff-only and requires the target offline/unloaded, validates UUID/schema and preserves the existing primary as backup. Setup recovery remains the CORE-09 journal workflow. See `docs/CORE_10_ONBOARDING_PROFILE_TRANSFER_RECOVERY_2026-11-13.md`. Tests authored, not run. CORE-11 is next.
> **CORE-09 closeout — 2026-11-13:** Read-only setup preview, per-setting owner approvals, 15-minute expiry, readiness gate, durable journal, backup fingerprints and recovery block were source-reviewed and documented in `docs/CORE_09_SERVER_SETUP_PREVIEW_AND_APPROVAL_2026-11-13.md`. Hardened approval storage against symlinked parent directories and added an authored test (not run). Current profile names remain descriptive; only the explicit spawn/respawn allowlist is proposed. Wizard polish/runtime acceptance pending. CORE-10 is next.
> **CORE-08 closeout — 2026-11-13:** UI/HUD ownership, inventory safety and accessibility foundations reviewed; added a bounded client-locale MessageCatalog with English fallback and migrated category tabs/close-menu labels. Added locale/placeholder test source (not run). See `docs/CORE_08_UI_ACCESSIBILITY_LOCALIZATION_2026-11-13.md`. Full translation coverage and client acceptance remain pending. CORE-09 is next.
> **CORE-07 closeout — 2026-11-13:** Configuration transaction policy reviewed and documented in `docs/CORE_07_CONFIGURATION_TRANSACTION_POLICY_2026-11-13.md`. AtomicConfigStore now fails closed without atomic moves, and ConfigurationEngine's save path uses validated atomic storage. Existing preview, changed-path, restart-required and protected setup reload boundaries remain intact. Runtime apply/rollback acceptance pending; no tests/builds run. CORE-08 is next.
> **CORE-06 closeout — 2026-11-13:** Command/menu/NPC/property capability cross-reference completed and documented in `docs/CORE_06_PERMISSION_CAPABILITY_MATRIX_2026-11-13.md`. The 67 named capabilities cover every individual permission node in the descriptor; the moderator parent is an explicit five-child composite. Added plugin.yml permission coverage and 29 built-in NPC action coverage tests (not run). Third-party adapter inspection remains read-only; no provider is trusted to grant Platinum permissions. Real permission-group and protection-provider acceptance remains pending. CORE-07 is next.
> **CORE-05 closeout — 2026-11-13:** Store-by-store persistence/recovery matrix completed in `docs/CORE_05_PERSISTENCE_RECOVERY_MATRIX_2026-11-13.md`. Profile, property and Living Population identity snapshots now force temporary-file contents before atomic replacement; non-atomic fallbacks were removed from profile, property, community, marketplace, shop and Living Population identity stores. Existing extraction/setup/tombstone/inventory/life-state paths already fail closed. Cross-store exactly-once is not claimed; Guild Bank durable retry identity, Forge compensation recovery and audit logger's 20-tick queue durability remain explicitly documented. Fault-injection/restart/runtime acceptance remains pending; no tests/builds run. CORE-06 is next.
> **Repository cleanup audit closeout — 2026-11-13:** The sole active development branch is `feature/standalone-core`; do not create more branches. `master` remains a preserved legacy/reference branch. The branch comparison found only a separate tombstone foundation and its tests/progress note among master-only changed files; the integrated active tombstone service remains authoritative. Two hardening corrections were selectively ported: malformed marker PDC values remain protected, and tombstone replacement fails closed when atomic move is unsupported. No other missing master-only gameplay system was identified. CORE-04 is already implemented; CORE-05 remains the next core slice, focused on the outstanding cross-store persistence/recovery matrix (not repeating the audit-log work already completed). Source-only restrictions remain in force; no tests/builds/CI/server/merge/deploy.
> **CORE-05 audit follow-up — 2026-11-13:** Audit append now repairs only an incomplete trailing line before retrying a failed append, preventing a partial tail from being followed by a new JSONL record. Added audit metadata bounds/redaction and oversized-action source tests. No tests were run.
> **CORE-09 server-profile preview review — 2026-11-13:** Existing preview-only Survival/RPG/Town & Community/Minigames/Custom profiles, explicit proposal builder, immutable plan fingerprints, individual owner approvals and 15-minute approval expiry are present. Readiness rechecks the latest snapshot and spawn constraints; no profile selection applies changes. User-facing onboarding polish remains open.
> **CORE-10–CORE-12 readiness:** Player onboarding/import-export and reversible first-run recovery remain open; Platinum API v1/content-definition foundations exist but extension compatibility acceptance remains open; release matrix and readiness evidence remain open. Current source-only restrictions prohibit builds/tests/CI/runtime verification.
> **V2 roadmap clarification — 2026-11-13:** The nine-phase view is only a summary. The approved Universal Modular Platform Master Plan has 23 catalogue domains (A–W), the Phases and Batches document has V2-00–V2-27 plus dependency sub-batches, and the Universal Feature Register tracks 30 feature families. The focused V1 readiness track supplements these documents; it does not shrink or replace them.
> **CORE-07 configuration transaction review — 2026-11-13:** Existing AtomicConfigStore validates and backs up config before atomic replacement; ConfigSaveTransaction preserves original/rollback failures; ConfigurationEngine offers read-only previews, refuses general changed-path reloads and limits protected setup reloads to an exact allowlist plus snapshot fingerprint. Existing source tests were not run.
> **CORE-08 inventory safety review — 2026-11-13:** Main menu protects its access item against dropping, hand swaps, clicks and storage; drag handling preserves the intentional sell-preview flow while blocking other menu inventory changes. Tombstone inventory clicks/drags are blocked and YAML remains authoritative. Accessibility/localization and broader UI acceptance remain open.
> **CORE-06 permission capability foundation — 2026-11-13:** Central CapabilityService now maps tombstone recovery review, VIP Ender Chest, World Atlas, the seven Living Population base nodes and all 29 built-in friendly-NPC action permissions. Grave/population command gates, VIP/Atlas menu gates, the admin-menu developer indicator and NPC interaction menu use central capability IDs. Added tests for dedicated-node mapping and isolation from moderator/other staff permissions; not run. Cross-reference of remaining command roots, menus, module listeners and third-party protection adapters remains open.
> **CORE-01 persistent-data compatibility expansion — 2026-11-13:** Extended the stable `platinum-core-v1` PDC helper to all additional identified key families: companions, vehicles, spawners, equipment mastery, mob profiles/behaviours, survival/event markers, population actions, encounters, dungeons, trades, spawn-village tools, property furniture, forge and shop markers. This keeps existing world/entity/item metadata readable under the `platinum-core` plugin descriptor. Added a focused helper test; not run.
> **Current working checkpoint — 2026-11-13:** Active source changes in this continuation are on `feature/standalone-core`. `master` was not changed, no branch was merged, and no deployment or server action was performed.
> **CMD-01 / CORE-01 — source complete, unverified:** `plugin.yml` now uses `name: platinum-core`; `/population`, `/grave` and `/tombstones` are registered; `/platinum:menu` is the preferred short alias; `/platinum-core:menu` is the plugin namespace; `/platinum-core-v1:menu` remains a compatibility alias. The old data folder is moved only when the new folder is absent/empty; if both contain data, startup fails closed and preserves both. Persistent data keys retain the legacy namespace to preserve item/NPC/world identity.
> **ER-01–ER-05 — source complete, unverified:** Emergency Respawn uses the confirmed menu flow; death drops are durably saved before vanilla drops are cleared; owner-only retrieval lasts exactly 10 minutes, then public access; tombstones never expire. A safe loaded chest marker has an adjacent sign showing player name/cause/date-time, and right-clicking either opens the tombstone view. Durable records are authoritative; ambiguous interrupted claims remain locked for manual review and are never auto-replayed. Feature gates default off.
> **CORE-04 feature readiness review — 2026-11-13:** Existing FeatureRegistry provides atomic feature registration, stable IDs, independent configuration gates, cross-module dependencies, cycle/missing-dependency blocking and immutable readiness snapshots with reasons. Existing tests cover these paths and were not run.
> **CORE-05 audit persistence hardening — 2026-11-13:** Added bounded JSONL segment storage (64 MiB/segment, 32 segments/day), record size bounds, path/symlink checks, forced append writes, caught-write rollback and startup repair of an incomplete final line. Audit record fields are capped. Added tests, not run. Audit records remain queued in memory for up to the 20-tick flush interval; this is not strict synchronous write-through durability.
> **CORE-03 module lifecycle hardening — 2026-11-13:** Existing dependency-ordered startup, isolated module failure, reverse-order shutdown and resource cleanup were reviewed. ModuleContext now registers listener cleanup before registration (covering partial registration failures), and scheduled tasks check a context-wide active gate so late callbacks cannot execute after context shutdown. Module state lookup safely accepts null/blank IDs. Existing source tests were not run. No builds/tests/CI/server changes.
> **ER-01–ER-05 follow-up hardening — 2026-11-13:** Added public tombstone discovery only after the fixed 10-minute owner-only window, with paginated owner/public lists (20 per page); recovery review remains read-only and exposes pending actor/item summaries. Added drag-insertion and fluid-flow protection, schema-version validation, and aggregate storage accounting across primary records, backups and interrupted temp files on load and every save. No expiry or automatic claim replay. Source only; no build/test/CI/server actions.
> **CMD-01 and CORE-01 identity migration — source complete, unverified — 2026-11-13:** `/population` is a direct root; `/grave` and `/tombstones` share the permanent tombstone handler; `/platinum:menu` is the preferred short alias; the plugin's automatic namespace is `/platinum-core:menu`; `/platinum-core-v1:menu` remains as a collision-checked compatibility alias. `plugin.yml` now names the plugin `platinum-core`. On next enable, the old data folder is moved intact only if the new folder is absent or empty; if both folders contain data, startup stops safely and leaves both untouched. All existing item, sleeve, NPC, menu and tombstone PDC keys retain the stable `platinum-core-v1` namespace. No builds/tests/CI/server/deployment actions.
> **V1 continuation direction — 2026-11-13:** The Owner wants V1 to continue through small, self-contained upgrades while preparing shared infrastructure/core systems for future expansion. The 28-batch V2 roadmap and 30-family feature register remain intact. The new [V1 Core and Expansion Readiness Track](V1_CORE_AND_EXPANSION_READINESS_TRACK_2026-11-13.md) maps the next infrastructure slices to existing V2 batches. Equipment Mastery, tree felling, safe vein mining and Woodcutter/Forager source must be reconciled as active-source work, not treated as abandoned archive items.
> **ER-01–ER-05 Emergency Respawn and Permanent Tombstones — source implementation checkpoint — 2026-11-13:** Added the confirmed Emergency Respawn player-menu flow; durable UUID-owned death records; save-before-clear death-drop capture; bounded YAML storage with atomic replacement/backup; safe loaded-chunk chest/sign markers; owner-only first 10 minutes and public access thereafter; permanent retention; tombstone view and per-stack/claim-all retrieval; protected markers; `/grave` and `/tombstones` commands; and a durable pending-claim state that locks ambiguous interrupted claims for manual review instead of replaying them. Feature gates default off. The chest is a visual marker and YAML is the sole item authority. Manual recovery is still operator-led; no automatic replay. Existing access-rule test source is present but was not run. No build/test/CI/server/deployment actions.

> **Roadmap correction — 2026-11-13:** Setup batches B1–B41 are source-complete: B1–B39 original setup sequence, B40 protected transaction executor, B41 final source/readiness audit. The wider V2 roadmap remains the authoritative Universal Platform Plan, phases/batches and 30-family feature register; the nine-phase summary is only a high-level index. Reconcile every previously requested upgrade into the main V1/V2 register; do not label owner-requested work as abandoned archive.
> **CP-03 companion management — source batch complete — 2026-11-13:** Closed the remaining source scope for owner-bound companion management: roster inspection, summon/stable/rename/release, FOLLOW/STAY/DEFEND stances, owner-defence response and safe line-of-sight attack orders are wired through commands and menus. Runtime acceptance remains deferred under the source-only instruction; no tests/builds/server changes.
>
> **LP-07 population configuration diagnostics — 2026-11-13:** Invalid configured NPC caps, tick budgets, spawn radius, respawn delay, gathering cooldown and movement speed now produce startup warnings and fall back to safe defaults. Missing settings remain quiet. Focused test source authored only; no tests/builds/server changes.
>
> **LP-04 respawn scheduling and bounded reconciliation — 2026-11-13:** Added a rotating bounded due-respawn page so each coordinator pass processes no more than the configured update cap without starving later due NPCs. Registered a primary-thread repeating task only behind the independent `respawning` feature gate. Unsafe/unloaded areas and ambiguous identities remain deferred or manual-review; exact-once world/entity persistence is not claimed. Test source authored only; no tests/builds/server changes.
>
> **CP-02 owner-scoped purchase history — 2026-11-13:** Added a read-only history query limited to the requesting owner's newest 21 transactions and a companion-menu page showing catalogue, status, in-game Platinum cost, UTC update time and receipt UUID. No other player's records are visible and no transaction controls are exposed. Test source authored only; no tests/builds/server changes.
>
> **LP-05 resource extraction recovery — 2026-11-13:** Added durable extraction transaction records/journal, receipt-backed inventory commits, guarded natural-resource block extraction, chunk-load reconciliation and safe restoration when an uncommitted extraction cannot be deposited. The module exposes the path behind the gathering gate and applies its cooldown and protection checks. Ambiguous block states remain for manual review; no automatic replay. Test source authored only. No tests/builds/server changes performed.

> **CP-02 friendly-NPC recruitment — 2026-11-13:** Added live-entity-bound recruitment actions for wolf and horse companions to friendly NPC service menus. The action context carries the clicked entity UUID; the population module resolves it without loading chunks and revalidates stable NPC identity, role and faction before dispatch. Both base interaction and action-specific permissions are checked. Recruitment records retry-safe, player-profile evidence keyed to the friendly NPC and grants a STABLED companion through the existing idempotent acquisition service; it never captures or transforms the NPC. A separate rescue encounter trigger remains open. Tests/builds not run.

> **LP-06 NPC service interaction menu — 2026-11-13:** Added a right-click service menu for registered Mannequins, enabled only by the interactions feature gate. It verifies the live role/faction markers against the durable NPC identity, requires the player's stable interact permission, displays only role-allowed actions for which the player has permission, and revalidates the NPC identity and menu owner before executing. The four current services are read-only guidance; no arbitrary commands, rewards or world mutations. Tests/builds not run.

> **LP-03 friendly/neutral solo roaming — 2026-11-13:** Added a separate coordinator for FRIENDLY and NEUTRAL inhabitants, deriving a deterministic four-point loop from each durable home anchor. It requires a matching durable identity/role/faction, rejects patrol membership, follows explicit ROAM schedule windows and shares the same loaded-entity movement adapter and per-tick budget as hostile patrols. Both coordinators remain caller-driven and dormant; no entity scanning, chunk loading or repeating task was enabled. Region-check exceptions now fail closed. Tests authored, not run.

> **CP-03 owner-commanded attack targets — 2026-11-13:** Added `/platinum companions attack <instance-uuid>` and an Attack Target button on active companion details. The command validates the caller's own active companion, ray-traces only a hostile mob within 16 blocks and line of sight, and checks both the configured Spawn Village safe region and owner property-claim permissions before setting the target. Claim/safe-zone lookup failures block the attack. This is a one-shot command; FOLLOW/STAY/DEFEND remain persistent stances. Tests authored, not run.

> **CP-02 companion marketplace source — 2026-11-13:** Added a bounded backup-protected purchase journal, strict purchase state machine, EconomyService-backed debit/refund workflow, purchase-linked stable ownership records, restart reconciliation on the owner's next join, and a two-step in-game catalogue purchase confirmation. It uses Platinum currency only; marketplace and prices remain disabled/unset by default. Ambiguous profile-save outcomes are held for a fresh-runtime reconciliation, never blindly refunded. Tests authored, not run. See [Living Population progress](V1_LIVING_POPULATION_PROGRESS_2026-11-13.md).

> **LP-07 read-only population diagnostics — 2026-11-13:** Added `/platinum population status`, protected by `platinum.population.debug`, plus declared stable view/interact/manage/spawn/remove/debug/admin and guide-action permissions in `plugin.yml`. The report shows stored identities, schedules, patrols, inventories, pending/review respawns, remaining tick allowance and feature gates; it clearly does not claim a live entity count and makes no changes. Tests/builds not run.

> **LP-04 due-respawn coordinator — 2026-11-13:** Added a separately gated coordinator that waits for an already-loaded home search area, checks for the same durable NPC UUID before spawning, uses the safe spawn planner, and removes a newly spawned entity if the life-state save fails. Conflicting entities move to manual review. The coordinator is exposed but not scheduled; Bukkit chunk persistence and YAML life-state persistence are not atomic, so exact-once spawn durability remains open. Tests authored, not run. See [Living Population progress](V1_LIVING_POPULATION_PROGRESS_2026-11-13.md).

> **LP-03 bounded patrol movement — 2026-11-13:** Added per-NPC patrol route cursors, a movement result summary and a bounded coordinator that verifies durable NPC identity, hostile role, scheduled PATROL action and one same-faction route before steering loaded Paper Mannequins. It shares the per-tick budget, stops scanning when exhausted, and never loads chunks. Exposed behind the roaming feature flag but deliberately not scheduled yet; friendly solo roaming and an efficient loaded-entity index remain. Tests authored, not run. See [Living Population progress](V1_LIVING_POPULATION_PROGRESS_2026-11-13.md).

> **LP-06 read-only guide services — 2026-11-13:** Added four bounded friendly guide actions (welcome, quests, exploration and dungeons), then wired the frozen registry into PopulationModule. Dispatch now requires the interactions feature gate and an exact match against the durable NPC identity directory. No arbitrary commands, world mutations, rewards, entity spawning or live interaction listener were enabled. Tests authored, not run. See [Living Population progress](V1_LIVING_POPULATION_PROGRESS_2026-11-13.md).

> **CP-02 evidence-gated companion acquisition — 2026-11-13:** Added source-specific proof checks against completed quest, achievement, exploration and event-participation profile flags; a durable one-use evidence ledger for trusted recruitment/rescue handlers; and an idempotent acquisition service with ownership limits and profile-save rollback. Direct roster creation is now package-scoped so normal callers use the verified grant service. Marketplace remains blocked pending its own EconomyService purchase/refund journal. Tests authored, not run. See [Living Population progress](V1_LIVING_POPULATION_PROGRESS_2026-11-13.md).

> **CP-03 companion stance controls — 2026-11-13:** Added persistent FOLLOW/STAY/DEFEND stance, owner-only command/menu controls, and a bounded loaded-entity response that lets nearby DEFEND companions target a hostile mob only after it successfully damages their owner. Cancelled damage does not trigger defence; no chunks are force-loaded. Tests authored, not run. See [Living Population progress](V1_LIVING_POPULATION_PROGRESS_2026-11-13.md).

> **CP-03 companion roster management — 2026-11-13:** Added read-only roster summaries, inspect/summon/stable/rename/release APIs and /platinum companions commands for catalogue, roster, inspect, summon, stable, rename and explicitly confirmed release. Stable ownership is separate from the single active slot; commands act only on the player's own roster and never force-load entity chunks. Existing sit/follow and item-based controls remain. Defend/attack stances and direct menu actions remain open. Tests authored, not run. See [Living Population progress](V1_LIVING_POPULATION_PROGRESS_2026-11-13.md).

> **LP-07 configuration/performance framework — 2026-11-13:** Added independent master/child feature switches (all child features default off), bounded runtime limits, a shared per-tick work budget and stable permission IDs. PopulationModule now loads these controls and only registers defeat capture when the master and combat gates are both enabled. Full admin diagnostics, metrics and final acceptance wiring remain open. Tests authored, not run. See [Living Population progress](V1_LIVING_POPULATION_PROGRESS_2026-11-13.md).

> **LP-06 action framework — 2026-11-13:** Added a bounded, freeze-before-use NPC action registry with player-only contexts, exact permission/action ID binding, role allowlists, optional owner checks, safe-zone/protected-target restrictions for world mutations, and fail-closed permission/handler results. The framework does not dispatch arbitrary commands or impersonate console. Built-in guide/banker/quest/recruiter handlers and menu integration remain open. Tests authored, not run. See [Living Population progress](V1_LIVING_POPULATION_PROGRESS_2026-11-13.md).

> **CP-02 companion acquisition foundation — 2026-11-13:** Added the wolf/cat/horse/parrot catalogue, approved acquisition-source model (recruitment, rescue, marketplace, achievement, quest, exploration, event), pure acquisition rules and durable owned/stabled roster registration for non-marketplace unlocks. Vanilla wild taming no longer auto-registers Platinum companions. The initial active limit is now one; stable ownership is separate. Marketplace prices remain unset and purchases are blocked until an EconomyService-backed transaction/refund/reconciliation flow exists. Player menus and verified unlock triggers remain open. Tests authored, not run. See [Living Population progress](V1_LIVING_POPULATION_PROGRESS_2026-11-13.md).

> **LP-05 inventory/gathering foundation — 2026-11-13:** Added bounded persisted NPC inventory snapshots, a fixed 42-slot carried/equipment layout, validated inventory storage, persist-before-publish deposits with stack merging/leftover reporting, and a conservative natural-resource gathering policy. Inventory storage is loaded by the dormant population module. No blocks are mined and no loot is dropped; crash-safe extraction/loot transactions must be built first. Tests authored only, not run. See [Living Population progress](V1_LIVING_POPULATION_PROGRESS_2026-11-13.md).

> **LP-04 combat/defeat source continuation — 2026-11-13:** Added role/faction-aware NPC combat decisions, safe-zone/protected-target blocks, no default player kill rewards or carried-inventory drops, and an opt-in death listener that persists defeat state while suppressing vanilla XP/drops. Added a safe loaded-home respawn planner that avoids nearby players/living entities and refuses unloaded-chunk proximity checks. `core.population.enabled` defaults off; the listener is not registered unless explicitly enabled. No respawn entity is spawned yet; transactional spawn reconciliation is still required to avoid duplicate NPCs across crash windows. Tests authored, not run. See [Living Population progress](V1_LIVING_POPULATION_PROGRESS_2026-11-13.md).

> **LP-04 NPC life-state foundation — 2026-11-13:** Added immutable ACTIVE/RESPAWN_PENDING/RECOVERY_REVIEW state, overflow-safe bounded respawn deadlines, death location/cause, backup-protected YAML persistence and a persist-before-publish directory. The directory validates stable NPC identity references and only exposes due pending records; review-required records never auto-respawn. PopulationModule loads the life-state store but does not spawn/respawn entities or register a death listener. Source tests authored, not run. LP-04 remains partial pending combat policy, death capture and safe loaded-home respawn coordination. See [Living Population progress](V1_LIVING_POPULATION_PROGRESS_2026-11-13.md).

> **LP-03 behaviour persistence continuation — 2026-11-13:** Added bounded, schema-versioned, backup-protected storage for NPC daily schedules and patrol groups, plus a validated behaviour directory. The directory requires NPC identities to load first, checks schedule actions against NPC roles, validates every patrol member/faction/world, and persists mutations before publishing them. PopulationModule now loads this data but remains dormant: no NPC spawn or AI loop was enabled. Source tests authored, not executed. LP-03 remains partial until a collision-aware movement adapter is available for the chosen entity representation. See [Living Population progress](V1_LIVING_POPULATION_PROGRESS_2026-11-13.md).

> **Owner instruction — source-only delivery (2026-11-13):** Continue implementation and documentation only. Do not run builds, compilation, unit tests, CI, server connections, installations, deployments or live configuration/data changes. For this phase, a batch is complete when its source implementation is finished; runtime verification is tracked separately and must not be attempted unless the Owner changes this instruction.

> **Living Population / Companion source progress — 2026-11-13:** LP-01 and LP-02 source are complete; LP-03 now has shared faction relations, daily NPC routines, bounded patrol-group and routine data models plus safe loaded-waypoint planning (group/schedule persistence and actual movement remain open) because Paper Mannequin is a `LivingEntity`, not a `Mob` with a public pathfinder. CP-01 source is complete: owner-bound roster recovery, delayed safe respawn, pre-lethal health snapshot, equipment/horse-inventory preservation and duplicate-drop prevention. These foundations also prepare V2 NPC-01 schedules/patrols, MOB-01 faction rules, PROF-01 gathering routines and settlement residents without duplicating the later service/economy systems. Population remains dormant and spawns no NPCs. See [phase progress](V1_LIVING_POPULATION_PROGRESS_2026-11-13.md). No builds, tests, CI, compilation, server operations, deployment or live changes under the Owner's source-only instruction.

> **Owner direction — Living Population and Companions phase started (2026-11-13):** Begin the new V1 phase covering player-like world NPC inhabitants and player-owned companions. The scope is split into ten batches (LP-01–LP-07 and CP-01–CP-03). Hostile NPCs roam in groups; neutral and friendly NPCs roam alone; NPCs are world-only with visible nametags and must not use player slots or appear in the tab list. They must participate in combat, gather real resources, retain inventory, drop eligible carried loot when hostile, and respawn at their home/camp. Companions are obtained by recruitment, rescue, in-game marketplace, achievements or exploration and are managed through Platinum menus with recoverable defeat. See [feature specification](V1_LIVING_POPULATION_AND_COMPANIONS_SPEC_2026-11-13.md) and [progress report](V1_LIVING_POPULATION_PROGRESS_2026-11-13.md). LP-02 identity and durable-storage source is complete on the isolated working branch; LP-01 entity/runtime source and all other gameplay batches remain open.


> **Owner direction — read-only tombstone information and standalone commands (2026-11-13):** Clarified that tombstone details are informational only: show owner/death details/location/status and item contents, with no redeem/withdraw/collect action. Actual item retrieval remains through the physical tombstone interaction under the existing protection and transaction rules. Recorded the owner-approved direction for short standalone root commands (for example `/admin`, `/moderate`, `/balance`, `/shop`, `/skills`, `/grave`, `/debug`) and future configurable NPC actions that invoke the same permission-checked Platinum handlers without privilege escalation or arbitrary command execution. See [V1 command register and NPC action standard](V1_COMMAND_REGISTER_AND_NPC_ACTIONS_2026-11-13.md). Documentation only; no command aliases, NPC interactions, build/tests, deployment or live-server changes performed.

> **Owner direction — V1 incremental expansion (2026-11-13):** Pause starting larger V2 feature batches. Continue improving Platinum Core V1 with small, self-contained features and reliability fixes before resuming larger V2 work. The next approved feature is Emergency Respawn and Permanent Tombstones; its owner-approved behaviour and acceptance checks are in [V1 feature specification](V1_EMERGENCY_RESPAWN_TOMBSTONES_SPEC_2026-11-13.md). This changes development priority, not the existing source history or release-readiness evidence. No deployment or live-server changes are authorised.

> **Working policy update — 2026-11-13:** The current source has been consolidated onto the default branch, `master`. Continue all normal work on `master`; do not create feature branches for ordinary batches. V1/V2 are roadmap stages, not separate long-lived branches.

> **V2-01B source reconciliation — 2026-11-13:** First pass completed for 30 feature families. Fixed duplicate profession-linked skill awards, optional reward-ledger null handling, missing mob-to-HUD dependency, missing skill-catalogue hook guard, enchanting leaderboard omission, missing profession menu slot, incorrect quest/vehicle XP wording and Forge tier integer overflow. See [V2-01B report](PLATINUMBRIDGE_V2_01B_FEATURE_RECONCILIATION_2026-11-13.md). Full sub-feature reconciliation and verification remain open.

> **V1/V2 closeout and branch reconciliation — 2026-11-13:** The active tracked source sequence B1–B41 is complete (41/41); historical original B1–B39 is complete (39/39); V2-08 B21–B41 is separately complete (21/21). V1 is the initial Platinum Survival product generation, not the entire numbered batch range. The main/default development branch is `master`. The consolidated working line was promoted to `master`, which is now the default branch. PR #1/#2/#7/#8/#9 were closed after useful content was integrated or superseded; PR #3/#4/#10 remain historical merged records. There are no open pull requests. The old working branch is no longer used for normal development. See [V1 Closeout and V2 Handover](V1_CLOSEOUT_AND_V2_HANDOVER_2026-11-13.md). Next: finish V2-01B — feature-row and evidence reconciliation; V2-02C2 follows only after the audit exit criteria are met.

> **V2-08B41 — final source/readiness audit (2026-11-13):** Audited B21–B40 against the protected execution acceptance criteria. Confirmed B29/B40 source wiring is complete; documented remaining audit integrity/cross-process locking, parent-directory durability, backup retention, stale-temp and manual recovery limitations for V2-25/V2-27. No builds/tests/CI/runtime/client checks, merge, release, deployment or live changes. V2-08 source sequence B21–B41 is 21/21 complete; operational verification remains open. See [B41](PLATINUMBRIDGE_V2_08_BATCH_B41_FINAL_SOURCE_READINESS_AUDIT_2026-11-13.md).

> **V2 roadmap rebaseline — post-setup upgrade work (2026-11-13):** The original B1–B39 source backlog is complete; V2-08 B40 (protected transaction executor) and B41 (final source/readiness audit) are also complete, closing the V2-08 source sequence B21–B41 (21/21) and the active tracked source sequence B1–B41 (41/41). The next feature work follows the already Owner-approved V2 Universal Platform Plan, now rebaselined in [Post-setup V2 upgrade roadmap](PLATINUMBRIDGE_V2_POST_SETUP_UPGRADE_ROADMAP_2026-11-13.md). Canonical phase plan updated; feature register now reflects V2-01 Parts 1–9 consolidated while individual feature-row reconciliation remains open. Next planned source batch: **V2-01B — feature-row and evidence reconciliation**; V2-02C2 follows only after V2-01B exits. No builds/tests/CI/runtime/client verification or live changes; The 5 Sleeves and deferred companion/mount/vehicle expansion remain excluded/on hold.

> **V2-08B29 — protected owner execution implementation (2026-11-13):** Completed the previously blocked source integration. Added strict exact-byte YAML parse/serialize, durable versioned transaction journal with startup classification and independent backup verification, setup-allowlist-scoped primary-thread reload, live safe-spawn checks, one orchestrator for owner/approval/backup/final-gate/atomic-save/runtime-verify/rollback/audit, configured-owner-only `/platinum setup apply`, and read-only `/platinum setup journal`. Added codec and journal tests; authored only, not run. No build/Gradle/test/CI/Paper/Java/Bedrock runtime or live-server verification; no config, permission, player-data, merge, release or deployment action. Original source roadmap is now 39/39 batches complete (100%); verification and release acceptance remain open. See [B29 implementation](PLATINUMBRIDGE_V2_08_BATCH_B29_PROTECTED_EXECUTION_IMPLEMENTATION_2026-11-13.md) and [V2-08 progress](V2_08_PROGRESS.md).

> **V2-08B39 — focused category-routing tests (2026-11-13):** Extracted B38 availability decisions into pure `CategoryMenuAvailability` and wired `PlatinumMenu` to pass live module/configuration/trading/permission state. Added focused tests for all guarded slots, disabled modules, spawn gates, trading blockers, economy dependencies, VIP/developer permissions, unrelated slots and invalid inputs. Confirmed referenced capability IDs exist. Tests authored only and not run; no build/CI/Paper/client checks, config/permissions/player-data/live-server changes, merge, release or deployment. B39 closes the B38 routing-test source task. B29 protected execution is now wired in source; `/platinum setup apply` exists but must not be used on a live server until the consolidated owner verification pass succeeds. See [B39 routing tests](PLATINUMBRIDGE_V2_08_BATCH_B39_CATEGORY_ROUTING_TESTS_2026-11-13.md).

> **V2-08B38 — defensive category-menu routing (2026-11-13):** Updated `PlatinumMenu.handleCategoryClick` to recheck live module/configuration/permission availability before navigation. Unavailable entries now explain why and leave the player on the current category page. Existing destination checks remain in place. Added the B38 change record and updated V2-08 progress. Source/docs were fetched after writes. Not built or tested; no CI/runtime/client checks, permission/config/player-data/live-server changes, merge, release or deployment. Next: add focused tests where the existing test architecture permits. B29 transaction lifecycle remains the critical setup-apply blocker. See [B38 routing record](PLATINUMBRIDGE_V2_08_BATCH_B38_DEFENSIVE_CATEGORY_ROUTING_2026-11-13.md).

> **V2-08B37 — final release-readiness review (2026-11-13):** Consolidated B21–B36 source, documentation and verification status. PlatinumBridge is not certified release-ready: authored tests remain unrun, the B29 transaction executor still lacks production parser/serializer wiring, durable journal/startup recovery, settings-owner-safe reload lifecycle and complete orchestration, and the B36 disabled-category click-routing fix remains outstanding. Added a safe release gate covering owner-run build/tests, Paper runtime, Java/Bedrock compatibility, permissions, persistence, spawn and documentation checks. The `/platinum setup apply` command remains unavailable. Documentation only; no source, permissions, descriptor, config, player data or live server changed. No build/test/CI/runtime/client tests/merge/release/deployment/live-server action. See [B37 final release-readiness review](PLATINUMBRIDGE_V2_08_BATCH_B37_FINAL_RELEASE_READINESS_REVIEW_2026-11-13.md) and [V2-08 progress](V2_08_PROGRESS.md).

> **V2-08B36 — permissions and player-experience access review (2026-11-13):** Reviewed the central fail-closed capability allowlist, public player menu, and admin/developer/moderator/Atlas/VIP permission boundaries. Confirmed existing click-time checks for economy/trading, spawn return and VIP access. Recorded an inconsistent disabled-state route: some grey category entries still route to destination methods without repeating the module-state check. This is documented as a defensive-routing/player-feedback gap, not a proven permission bypass. Recommended explicit enabled-state checks and clearer disabled/unavailable/permission messages. Review/documentation only; no source, permissions, descriptor, config, player data or live server changed. Verification deferred. See [B36 access review](PLATINUMBRIDGE_V2_08_BATCH_B36_PERMISSIONS_PLAYER_ACCESS_REVIEW_2026-11-13.md) and [V2-08 progress](V2_08_PROGRESS.md).

> **V2-08B35 — player onboarding (2026-11-13):** Added player-facing guidance for first-join welcome, returning profiles, backup recovery and profile-load failure. Explains the `/platinum` menu route and current spawn/respawn behaviour without promising forced tutorials, starter rewards or guaranteed custom teleports. Keeps owner-only setup and approval controls out of the player guide. Documentation only; no source, permissions, configuration, player data or live server changed. Verification deferred. See [B35 player onboarding](PLATINUMBRIDGE_V2_08_BATCH_B35_PLAYER_ONBOARDING_2026-11-13.md) and [V2-08 progress](V2_08_PROGRESS.md).

> **V2-08B34 — owner onboarding (2026-11-13):** Added owner-facing guidance for configured UUID identity, read-only preview interpretation, individual 15-minute approvals, exact plan/snapshot binding and readiness review. Clearly states that approval does not apply/save changes and that `/platinum setup apply` is unavailable. Includes an owner checklist and safe responses to stale plans, backup failures, external edits, reload/runtime failures, audit errors and restart ambiguity. Documentation only; no production source, permissions or live configuration changed. Verification deferred. See [B34 owner onboarding](PLATINUMBRIDGE_V2_08_BATCH_B34_OWNER_ONBOARDING_2026-11-13.md) and [V2-08 progress](V2_08_PROGRESS.md).

> **V2-08B33 — operator guide (2026-11-13):** Added plain-language guidance for the current read-only preview/review and individual approval workflow; explicitly states that `/platinum setup apply` is unavailable. Covers exact-byte capture, backups, guarded rollback primitives, missing durable journal/startup recovery, module-safe reload gaps, audit ambiguity, backup retention limit and incident response. No production source changed. Tests/build/CI/runtime remain deferred. See [B33 operator guide](PLATINUMBRIDGE_V2_08_BATCH_B33_OPERATOR_GUIDE_2026-11-13.md) and [V2-08 progress](V2_08_PROGRESS.md).

> **V2-08B23 — protected allowlisted configuration writer (2026-11-13):** Added a two-stage writer that prepares only allowlisted changes after the recent per-setting owner-approval/readiness gate, then applies them only to an isolated in-memory candidate whose full allowlisted snapshot still matches. Converts only known mode/respawn/world strings and finite coordinate numbers; rejects unsupported paths, stale candidates and expired/future prepared writes. No file save, reload or live config mutation. During source review, restored the missing documented immutable `ServerSetupSnapshot` model required by the existing reader and tests, with regression tests. Added writer tests. Verification deferred; no build/test/CI/runtime, merge/release or live-server actions. See [V2-08B23](PLATINUMBRIDGE_V2_08_BATCH_B23_PROTECTED_CONFIG_WRITER_2026-11-13.md) and [V2-08 progress](V2_08_PROGRESS.md).

> **V2-08B22 — exact configuration capture and backup binding (2026-11-13):** Added bounded, read-only configuration capture that reads one byte sequence, checks file identity/metadata before and after, hashes those bytes and requires the supplied snapshot parser to derive its snapshot from those same bytes. Added a capture-based backup-store overload that consumes the captured bytes without rereading the live file and rejects changed file identity/metadata. Added source tests for capture integrity, parser failure, defensive copies, symlink rejection, backup-byte equality and changed-source rejection. Parser callback production wiring must parse only the supplied bytes. Tests/build/CI/runtime verification deliberately deferred. No configuration writes or live-server changes. See [V2-08B22](PLATINUMBRIDGE_V2_08_BATCH_B22_EXACT_CONFIG_CAPTURE_2026-11-13.md) and [V2-08 progress](V2_08_PROGRESS.md).

> **V2-07B20 final setup transaction preflight boundary (2026-11-13):** Added a read-only final preflight that combines configured owner identity, fresh plan/snapshot readiness, exact recent per-setting approvals, spawn validation and an independently verified backup for the expected live config filename. Returns an immutable report with blockers and plan/snapshot/backup fingerprints. Rejects unsafe live-config symlink paths and backup verification failures. Added source tests. Deliberately does not create backups, write/reload/restore config, append audit outcomes or issue an executable apply token. A Paper-specific transaction writer/reloader/rollback coordinator remains unimplemented and must close source-byte/snapshot race conditions before any apply command is considered. Tests/build/CI/runtime verification deferred. See [V2-07B20](PLATINUMBRIDGE_V2_07_BATCH_B20_FINAL_TRANSACTION_PREFLIGHT_2026-11-13.md).

> **V2-07B19 setup audit history foundation (2026-11-13):** Added a bounded, versioned local audit store for future setup transaction outcomes, binding each event to owner ID, exact plan/snapshot fingerprints and optional backup filename. Records are validated and capped at 1,000 entries/2 MiB; writes use a synced same-directory temporary file and required atomic replacement; corrupt/truncated/trailing data and symbolic-link path components fail closed. Added source tests. This is audit storage only: no config write, reload, restore, approval, owner authentication, plugin lifecycle wiring or apply command. Tests/build/CI/runtime verification deliberately deferred. See [V2-07B19](PLATINUMBRIDGE_V2_07_BATCH_B19_SETUP_AUDIT_HISTORY_2026-11-13.md).

> **V2-07B17 individual owner approval workflow (2026-11-13):** Added a workflow that rechecks the exact current snapshot and spawn validation, then persists one approval for one effective setting bound to the exact plan/snapshot fingerprints and configured owner UUID. Added owner-only `/platinum setup approve <profile> <spawn-mode> <respawn-mode> <setting-path>`; configured UUID identity, not OP status, authorizes this approval path. Approval storage must succeed before success is reported. No config apply/reload/restore command or full apply lifecycle is enabled. Tests/build/CI/runtime verification deliberately deferred. See [V2-07B17](PLATINUMBRIDGE_V2_07_BATCH_B17_INDIVIDUAL_APPROVAL_WORKFLOW_2026-11-13.md).

> **V2-07B16 configuration backup and integrity foundation (2026-11-13):** Added a source-only backup primitive that captures exact configuration bytes, enforces an 8 MiB bound and 10-backup retention, records SHA-256 integrity metadata, rejects symlinked/non-regular paths, and requires atomic backup creation. Verified reads reject malformed, truncated, trailing or tampered data and return defensive byte copies. Added source tests. This is not a restore/apply workflow: no live config writes, reload, owner approval, audit integration or server wiring. Tests/build/CI/runtime verification deliberately deferred. See [V2-07B16](PLATINUMBRIDGE_V2_07_BATCH_B16_CONFIG_BACKUP_FOUNDATION_2026-11-13.md).

> **V2-07B15 atomic local setup approval store (2026-11-13):** Added a versioned, bounded file-backed store for individual setup approvals. Loading validates records and rejects malformed, duplicate, truncated, trailing or symbolic-link-backed data. Saving uses a same-directory temporary file, flush/sync and required atomic replacement; unsupported atomic moves fail closed. Added source tests. The component is not yet wired into plugin startup or approval commands, does not authenticate owners or apply configuration, and assumes the plugin data directory is trusted. Source-only; verification deferred. See [V2-07B15](PLATINUMBRIDGE_V2_07_BATCH_B15_ATOMIC_APPROVAL_STORE_2026-11-13.md).

> **V2-07B14 configured setup owner identity (2026-11-13):** Added a blank-by-default `core.setup.owner-uuid` trust setting, an identity resolver that matches an authenticated in-game player's UUID exactly, and read-only `/platinum setup owner` verification. Missing, malformed or mismatched identifiers fail closed; OP status, display names and console names are not owner identity. The command cannot set the trust UUID, approve changes or apply configuration. Added source tests. Source-only; verification deferred. See [V2-07B14](PLATINUMBRIDGE_V2_07_BATCH_B14_CONFIGURED_OWNER_IDENTITY_2026-11-13.md).

> **V2-07B13 time-bounded setup approvals (2026-11-13):** The read-only readiness gate now rejects approvals older than 15 minutes and future-dated approval records. Matching still requires the exact owner, setting, plan fingerprint and current snapshot fingerprint. Added a deterministic clock-injected check and source tests for valid, expired and future-dated approvals. The older identity-only helper is deprecated and explicitly cannot authorize applying changes. This does not authenticate the owner, persist approvals or apply configuration. Source-only; verification deferred. See [V2-07B13](PLATINUMBRIDGE_V2_07_BATCH_B13_TIME_BOUNDED_APPROVALS_2026-11-13.md).

> **V2-07B12 structured approval identity hardening (2026-11-13):** Replaced delimiter-concatenated duplicate-approval keys with a structured immutable key containing owner, plan fingerprint, snapshot fingerprint and setting path. Approval matching rules remain unchanged. Source-only; verification deferred. See [V2-07B12](PLATINUMBRIDGE_V2_07_BATCH_B12_APPROVAL_IDENTITY_HARDENING_2026-11-13.md).

> **V2-07B11 explicit setup profile input validation (2026-11-13):** Added a supported-alias check so the setup command rejects unknown/typo profile names instead of silently treating them as Custom. The tolerant parser still falls back to Custom for safe programmatic use. Added source tests. Profile selection remains descriptive and read-only. Source-only; verification deferred. See [V2-07B11](PLATINUMBRIDGE_V2_07_BATCH_B11_PROFILE_INPUT_VALIDATION_2026-11-13.md).

> **V2-07B10 read-only in-game setup preview command (2026-11-13):** Added `/platinum setup preview <profile> [spawn-mode] [respawn-mode]`, protected by the existing `admin.config` capability. It captures the allowlisted settings, displays explicit proposed differences and fingerprints, validates spawn settings, and clearly states that each effective change needs separate approval. Profiles remain descriptive and no automatic module/profile mapping is applied. The command cannot approve, save or apply changes. Added command usage to plugin metadata. Source-only; verification deferred. See [V2-07B10](PLATINUMBRIDGE_V2_07_BATCH_B10_READ_ONLY_SETUP_COMMAND_2026-11-13.md).

> **V2-07B9 owner-bound setup apply-readiness gate (2026-11-13):** Approval checks now require the expected owner identifier; approvals from a different identifier do not count. Added read-only `ServerSetupPlanReadiness` preflight to compare planned current values against a fresh snapshot, rerun spawn proposal validation and require individual approvals for every effective change. Stale values, invalid proposals and missing/wrong-owner approvals block readiness. No-op plans need no approval. This does not authenticate the owner, persist approvals, back up or write configuration, or apply changes. Added source tests. Source-only; verification deferred. See [V2-07B9](PLATINUMBRIDGE_V2_07_BATCH_B9_APPROVAL_READINESS_GATE_2026-11-13.md).

> **V2-07B8 spawn setup preview validation (2026-11-13):** Added pure validation for existing spawn modes and respawn modes, requiring a configured world and finite location/rotation values whenever custom arrival is selected. Invalid modes are rejected rather than silently falling back. Live world/chunk/border/floor/clearance/hazard checks remain with the existing runtime safe-spawn service. Added source tests. Source-only; verification deferred. See [V2-07B8](PLATINUMBRIDGE_V2_07_BATCH_B8_SPAWN_PREVIEW_VALIDATION_2026-11-13.md).

> **V2-07B7 per-setting owner approval evidence (2026-11-13):** Added immutable approval records bound to one setting path, exact plan fingerprint, exact snapshot fingerprint, owner identifier and approval time. An approval set covers a plan only when every effective change has its own matching record from the expected owner; stale plan/snapshot approvals do not count. No-op plans need no approval. This is evidence modelling only: trusted owner authentication, confirmation UI/command, persistence and applying settings remain unimplemented. Added source tests. Source-only; verification deferred. See [V2-07B7](PLATINUMBRIDGE_V2_07_BATCH_B7_PER_SETTING_APPROVAL_MODEL_2026-11-13.md).

> **V2-07B6 read-only Bukkit configuration snapshot adapter (2026-11-13):** Added `ServerSetupSnapshotReader` to capture only allowlisted setup keys from a Bukkit `ConfigurationSection`; missing keys remain missing and no values are set or saved. Added in-memory YAML source tests including a before/after no-mutation check. No command/GUI integration. Source-only; verification deferred. See [V2-07B6](PLATINUMBRIDGE_V2_07_BATCH_B6_READ_ONLY_CONFIG_ADAPTER_2026-11-13.md).

> **V2-07B5 explicit setup preview generation (2026-11-13):** Added `ServerSetupPlanBuilder`, which combines an immutable snapshot with explicit proposed values to produce a sorted, read-only preview. Unsupported keys and proposals missing from the snapshot are rejected; no-op plans require no approval. No profile defaults or automatic module changes are inferred. Added source tests. Live configuration adapter and owner-reviewed profile proposals remain open. Source-only; verification deferred. See [V2-07B5](PLATINUMBRIDGE_V2_07_BATCH_B5_SETUP_PREVIEW_BUILDER_2026-11-13.md).

> **V2-07B4 read-only setup snapshot model (2026-11-13):** Added immutable `ServerSetupSnapshot` with an explicit allowlist of spawn/respawn mode and configured spawn-location fields, defensive copying, unknown-key/null rejection and deterministic snapshot fingerprint. This is a data model only; no Bukkit/YAML/file reader or writer. Module toggles are excluded. Added source tests. Live read adapter remains open. Source-only; verification deferred. See [V2-07B4](PLATINUMBRIDGE_V2_07_BATCH_B4_READ_ONLY_SETUP_SNAPSHOT_2026-11-13.md).

> **V2-07B3 stable setup preview fingerprint (2026-11-13):** Added deterministic SHA-256 identity to immutable setup plans. Fingerprints include profile, setting paths, current/proposed values and reasons; change ordering does not affect identity, while content changes do. Added source tests. Fingerprint is not approval or authorization; future approval must be bound to the exact fingerprint and rechecked immediately before applying. Server identity/config revision binding and approval persistence remain open. Source-only; verification deferred. See [V2-07B3](PLATINUMBRIDGE_V2_07_BATCH_B3_PREVIEW_FINGERPRINT_2026-11-13.md).

> **V2-07B2 immutable setup preview model (2026-11-13):** Added immutable `ServerSetupChange` and `ServerSetupPlan` models containing setting path, current/proposed values and reason; unchanged values are distinguished from effective changes; duplicate paths are rejected; plans defensively copy their change list and require owner confirmation for effective changes. These are pure preview models with no config/Bukkit writes or apply method. Added source tests. Also corrected literal friendly aliases for `mini-games`, `mini games`, `Town & Community` and `town-community`. Configuration snapshot, preview fingerprint, approval workflow, minimal-diff apply, rollback and audit remain open. Source-only; verification deferred. See [V2-07B2](PLATINUMBRIDGE_V2_07_BATCH_B2_SETUP_PREVIEW_MODEL_2026-11-13.md).

> **V2-07B1 preview-only setup profile foundation (2026-11-13):** Added descriptive SURVIVAL, RPG, TOWN_COMMUNITY, MINIGAMES and CUSTOM archetypes with alias parsing, safe CUSTOM fallback and display names. The model is explicitly preview-only and performs no configuration/world/module mutations. Added source tests. Interactive wizard, configuration diff/preview, owner confirmation, minimal-diff apply and rollback remain open. Source-only; verification deferred. See [V2-07B1](PLATINUMBRIDGE_V2_07_BATCH_B1_SETUP_PROFILE_FOUNDATION_2026-11-13.md).

> **V2-07A3 first-join and opt-in respawn routing (2026-11-13):** First-time players are routed to a configured CUSTOM/VILLAGE_HUB arrival after join handlers finish; unsafe/missing targets leave the original spawn untouched. Added independent `respawn-mode`: `WORLD_DEFAULT` preserves beds/anchors by default; `SERVER_SPAWN` opts into custom arrival routing. Added source tests. Source-only; verification deferred. See [V2-07A3](PLATINUMBRIDGE_V2_07_BATCH_A3_FIRST_JOIN_RESPAWN_2026-11-13.md).

> **V2-07A2 explicit spawn modes (2026-11-13):** Added `WORLD_SPAWN` (safe default), `CUSTOM` and `VILLAGE_HUB` configuration modes. Invalid/missing values fall back to vanilla world spawn; custom modes use the saved safe arrival point with existing loaded-chunk, border, height, floor, clearance and hazard checks plus teleport countdown/recheck. Added pure source tests. Configuration-backed selection only; interactive wizard and automatic first-join/respawn remain open. Source-only; verification deferred. See [V2-07A2](PLATINUMBRIDGE_V2_07_BATCH_A2_SPAWN_MODES_2026-11-13.md).

> **V2-07A1 standalone custom server spawn (2026-11-13):** Server spawn save/teleport no longer depends on the optional spawn-village builder region. Existing coordinates remain backward-compatible; destination world/chunk/border/height/solid-floor/two-block-clearance/hazard checks and the teleport countdown remain in force. Added configuration-rule tests. Source-only; verification deferred. See [V2-07A1](PLATINUMBRIDGE_V2_07_BATCH_A1_STANDALONE_CUSTOM_SPAWN_2026-11-13.md).

> **V2-06D1 reduced-motion accessibility (2026-11-13):** ACCESSIBILITY interface profile now removes title fade-in/fade-out transitions while preserving the title's display duration. Other interface profiles retain the existing timing. This is a focused first accessibility behaviour; particle/sound reduction, localization and Bedrock-specific layout remain open. Source-only; verification deferred. See [V2-06D1](PLATINUMBRIDGE_V2_06_BATCH_D1_REDUCED_MOTION_2026-11-13.md).

> **V2-06E1 menu access-item hand-swap protection (2026-11-13):** Closed the F-key/PlayerSwapHandItemsEvent gap. Platinum now cancels main-hand/offhand swaps whenever either hand contains the tagged access key, with clear player feedback. Added four pure rule-test cases. Source-only; owner will run tests/build and in-game acceptance after the source batches are complete. See [V2-06E1](PLATINUMBRIDGE_V2_06_BATCH_E1_MENU_HAND_SWAP_SAFETY_2026-11-13.md).

> **V2-06B1 interface profiles (2026-11-12):** Added saved CLASSIC, COMPACT, RPG, MINIMAL and ACCESSIBILITY interface profiles (player schema 10), a Profile & Privacy menu selector, and profile defaults for sidebar, player health, nameplates and mob tracker. Explicit per-player HUD toggles and server gates take precedence. Source-only; no tests/build/runtime verification. See [V2-06B1](PLATINUMBRIDGE_V2_06_BATCH_B1_INTERFACE_PROFILES_2026-11-12.md).

> **V2 product direction and checkpoint (2026-11-12):** The Owner approved the Universal Modular Platform direction. See [V2 Master Plan](PLATINUMBRIDGE_V2_UNIVERSAL_PLATFORM_PLAN.md), [V2 Feature Register](PLATINUMBRIDGE_V2_FEATURE_REGISTER.md), [V2 Phases and Batches](PLATINUMBRIDGE_V2_PHASES_AND_BATCHES.md), [Minecraft Loop Reuse Register](PLATINUMBRIDGE_V2_MINECRAFT_LOOP_REGISTER.md), and [V2 Checkpoint](PLATINUMBRIDGE_V2_CHECKPOINT_2026-11-12.md). V2 supersedes conflicting older future-scope statements. The 5 Sleeves is on hold and excluded from the universal roadmap. Continue on this same branch; no merge, build/test, deployment or MineKeep change is authorised by the V2 documentation checkpoint.

> **P0 mob HUD setting refresh (2026-11-12):** Existing loaded mob labels now refresh once when the HUD/nameplate/health visibility settings change. Disabling mob nameplates clears Platinum-owned custom names; toggling health display updates existing labels instead of leaving stale health text. Source-only; no tests/build/runtime acceptance. Commits: `6187b381320be0eb8ea0f23b340f85705ecaeb18`, `c1fbd93be649cd15944603f9225d0c88392910db`.

> **Historical PR reconciliation (2026-11-12):** Targeted review of the divergent PR #7/#8 implementations found several fixes already present or superseded; one mob-HUD refresh defect was corrected on the current branch. No historical PR was merged or closed. See [Branch and Pull Request Audit](BRANCH_AND_PR_AUDIT_2026-11-12.md) for exact dispositions and remaining review scope.

> **P0 teleport safety and menu reorganisation (2026-11-12):** Added a shared five-second countdown for Platinum-owned spawn, property-home/public-property and accepted player-to-player teleports. It closes the inventory, tells the player to stay still, and cancels on movement, positive damage, disconnect, competing teleport or combat tag; destination safety is checked again before moving. Reorganised the main menu into spaced 54-slot categories, promoted Jobs & Professions to its own direct main-menu entry, removed its shortcut from Skills, and improved submenu summaries/icons/back routes. Static source only; no build, tests or Paper GUI/runtime acceptance. See [Menu Action Matrix](MENU_ACTION_MATRIX.md). Commits: `73bf340`, `590b9d5`, `49441f1`, `8ad9340`, `315a5f7`, `252a0a4`, `97513a7`, `7eed311`, `177171a`.

> **Branch/PR inventory (2026-11-12):** GitHub reports 13 branches and seven open PRs. The working source branch remains unmerged; see [Branch and Pull Request Audit](BRANCH_AND_PR_AUDIT_2026-11-12.md) for the latest comparison. PR #3/#4/#9 are a stacked build-foundation chain; #7/#8 are diverged 426 commits behind their base; #1/#2 are older docs branches behind `master`. No PRs were merged/closed and no branches deleted/rebased. See [Branch and Pull Request Audit](BRANCH_AND_PR_AUDIT_2026-11-12.md). Explicit merge approval remains required.

> **P0 profile/reward/property persistence continuation (2026-11-12):** Player profiles now reject symlinked profile directories/parents before load, save or delete; primary/backup/temp paths are checked, retaining the 16 MiB bound. Reward transaction storage now rejects symlinked parent directories on startup and writes and remains fail-closed when unsafe. Property storage now checks parent/backup/temp paths and enforces a 16 MiB file bound. Added regression test source for profile/reward/property parent paths and oversized property recovery. Implemented (unverified); tests/build/runtime remain paused. Commits: `54c5afb`, `7f09710`, `a176bde`, `0a72ac6`, `a9e5e81`, `13f5399`.

> **P0 shared persistence path audit continuation (2026-11-12):** Extended parent-directory and temporary-file safety checks across the economy journal, shop transaction ledgers, Event Director and marketplace ledger. Shop/Event Director serialized snapshots are size-checked before writing; Atlas and atomic config now also pre-check serialized size before writing temporary YAML. Added regression test source for symlinked parent directories across economy, shop, Event Director, marketplace and Atlas. Community's parent-directory case is also covered. All source-only/unverified; tests/build/runtime remain paused. Commits: `941815c`, `b1e1b3b`, `c6eff1c`, `1e634ef`, `c77f9ba`, `7c3ca1e`, `2cded0d`, `4d58d9c`, `aa1d9c9`, `4177b85`, `ff92d1a`.

> **P0 atomic configuration storage hardening (2026-11-12):** Config saves now reject symlinked/non-regular target, backup and temporary files and symlinked parent directories. Existing config YAML is capped at 8 MiB before parsing; replacement snapshots are capped before the atomic move. Added regression test source for unsafe paths and oversized config. Implemented (unverified); tests/build/runtime remain paused. Commits: `d6b6959`, `5db8197`.

> **P0 moderation persistence hardening (2026-11-12):** Moderation history now has an 8 MiB file-size limit on load and save, and rejects symlinked/non-regular primary, backup, temporary and restore-temporary paths, including symlinked parent directories. Added regression test source for oversized files and unsafe paths while retaining the existing validated-backup recovery cases. Implemented (unverified); tests/build/runtime remain paused. Commits: `37275d8`, `c64cca4`, `08259cc`.

> **P0 trade-escrow storage hardening (2026-11-12):** The durable trade ledger now rejects symlinked/non-regular primary, backup, temporary and restore-temporary paths, including symlinked parent directories, and enforces a 16 MiB read limit before YAML parsing. Added regression test source for primary/backup, temporary and parent-path symlinks; existing restart/backup recovery tests remain. Implemented (unverified); trade remains disabled until staging restart/duplication/inventory-recovery acceptance. Commits: `7bfc948`, `0549f59`.

> **P0 encounter-ledger path safety (2026-11-12):** Encounter history load/save now rejects symbolic links and non-regular primary, backup and temporary paths; validation also walks existing parent directories so a symlinked `encounters/` folder cannot redirect ledger writes. Added focused path-safety test source for regular/missing paths, symlinked files/directories and directory-as-file cases. Implemented (unverified); tests/build/runtime remain paused. Corrupt encounter history still fails closed; automatic backup recovery is not claimed. Commits: `55f71f1`, `aef9103`, `d2c64e8`, `b096f32`.

> **Owner scope decision (2026-11-12):** Finish and stabilise existing source only; defer new feature catalogues and larger new gameplay verticals. P1/P2 expansion ideas such as a full SellGUI, currency-enabled player trading, broader guild storage/social journeys, new banking journeys and advanced admin casework are not to be started in this pass. Existing incomplete systems must remain clearly disabled or accurately described. Build/test/package, deployment, merge and release approvals remain separate.

> **P0 stale-menu profile feedback (2026-11-12):** Character-build unlock/respec clicks and Sleeve equip/unequip clicks now explain when the profile or feature service is unavailable, rather than silently returning. Failed profile readiness still makes no state change. This complements existing explicit feedback on profile, skills, professions, survival and leaderboard routes. Source-only; GUI testing remains pending. Commit: `66dfdeb`.

> **P0 property protection event ordering (2026-11-12):** Environmental claim protections for block explosions, entity explosions, fire burn/spread, fluid flow and piston movement now run at HIGHEST priority while respecting events already cancelled by other plugins. Player-vs-entity damage was already HIGHEST; the review confirmed the other protection listeners needed alignment. This reduces the chance that another plugin's earlier event handling allows a protected change through. Cross-plugin Paper acceptance is still required. Commit: `d161625`.

> **P0 community/reward persistence hardening (2026-11-12):** Community data already rejected symlinked source files; its save, backup rotation and restore paths now also reject symlinked temporary/backup targets. The reward transaction ledger now has equivalent primary/backup/temp protection, a 16 MiB bound and fail-closed recovery. Added regression test source for community write targets and reward recovery. Implemented (unverified); no tests/build run. Commits: `83009bd`, `606790e`, `13a86c0`, `4e44745`, `7740d4d`.

> **P0 reward-ledger recovery hardening (2026-11-12):** The at-most-once reward transaction ledger now rejects symlinked primary/backup/temp paths, enforces a 16 MiB file bound, validates backups before replacing damaged or unsafe primary state, and disables reward distribution if storage cannot be recovered safely. Added regression test source for symlink recovery. Implemented (unverified); tests/build not run. Commits: `4e44745`, `7740d4d`.

> **P0 profile size and recovery bounds (2026-11-12):** Player profiles now have a 16 MiB file-size ceiling on load and save. An oversized primary may recover only from a bounded, safe backup; backup validity checks enforce size before YAML parsing, and invalid backups are no longer treated as adequate protection when rotating an invalid primary. Added regression test source for oversized-primary recovery. Implemented (unverified); tests/build not run. Commits: `9d9bb99`, `f737833`, `2afb92d`, `5c0feda`.

> **P0 module/config reconciliation (2026-11-12):** Compared the 33 modules registered by the plugin with `core.modules.*.enabled` in config.yml. Three modules (character-build, HUD and explorer) had relied on ModuleRegistry's implicit `true` fallback; they now have explicit `enabled: true` entries, preserving the existing default behaviour. Added a config regression test covering all 33 modules and the three intentional disabled defaults (vehicles, sleeves and trade). Implemented (unverified); tests/build not run. Commits: `21b325c`, `0e498ee`.

> **P0 furniture item-conservation hardening (2026-11-12):** Furniture placement now consumes a cloned/reduced inventory stack only after the display is configured, and attempts to restore the original stack and remove the display if the inventory update fails. Furniture collection snapshots the player's storage inventory before adding the return item; if adding the item or removing the display fails, it restores the snapshot while the display remains. Failed rollback paths produce staff-attention logs/messages instead of silently claiming success. Source-only; no Bukkit runtime tests/build executed. Commit: `3079565`, `ae3ca24`, `fb38a59`.

> **P0 capability/permission reconciliation (2026-11-12):** Static audit compared every capability ID used by the main menu and /platinum command handlers with CapabilityService.standard(); all 15 used IDs are registered. Every distinct permission node they map to is declared in plugin.yml. Moderator capabilities remain separate from admin/developer access, and VIP has no staff capability. No permission mapping change was needed. This is a source inventory check, not a live permission test.

> **P0 property/shop/Atlas persistence path hardening (2026-11-12):** Property claim, shop transaction-ledger and Atlas YAML stores now reject symlinked primary, backup and temporary paths rather than following them. They can recover from a safe backup, preserve it during recovery, and refuse writes when an unsafe primary has no safe backup. Shop and Atlas saves also check the current primary before rotating it into backup. Added focused symlink regression test source for all three stores. Implemented (unverified); no tests/build/runtime run. Commits: `c19207b`, `ded4800`, `0c7830f`, `cd3600e`, `5e94580`, `a21019b`, `c40c883`.

> **P0 economy and marketplace file-path hardening (2026-11-12):** The append-only economy journal now refuses symbolic-link paths both during startup recovery and immediately before appending a transaction. The marketplace ledger now rejects unsafe primary/backup paths, validates recovery backups before replacing unsafe/corrupt primary state, and refuses to write through unsafe primary, backup or temporary paths. Added regression test source for both stores. Implemented (unverified); no tests/build/runtime run. Commits: `99e2efe`, `d1d4731`, `2aff78b`, `820acb8`.

> **P0 event-director storage hardening (2026-11-12):** Event schedule/participation recovery now rejects symlinked primary and backup paths, validates backup contents before using them to justify replacement of an unsafe/corrupt primary, and refuses to overwrite unsafe state without a valid recovery copy. Added regression test source for primary and backup symlink cases. Implemented (unverified); tests/build/runtime not run. Commits: `88386c5`, `4037152`, `2af422e`, `99d263f`.

> **P0 profile-storage path hardening (2026-11-12):** Profile loading, backup recovery, validity checks and existence checks now reject symbolic-link primary/backup files instead of following paths outside the plugin profile directory. A safe backup may still be used when the primary is unsafe; if neither path is a safe regular file, loading fails closed rather than manufacturing a blank profile. Added test source for symlinked primary and backup paths. Implemented (unverified); no tests/build/runtime run. Commits: `192d741`, `fc24fda`.

> **P0 menu route feedback (2026-11-12):** Main-menu Player Trading and Trade Requests previously ignored clicks when the trade module or explicit escrow/restart-recovery verification gate was unavailable. They now explain the precise blocking condition and return the player to the main menu without changing any trade or inventory state. The menu action matrix records the source audit and clarifies that handbook/movement/progression summary pages are intentionally informational. Implemented (unverified); no GUI/client test, build or tests run. Commits: `c61c8b2`, `0d75ac0`.

> **P0 canonical item identity hardening (2026-11-12):** Item IDs read from persistent item metadata are now validated and normalised before being returned to gameplay systems. Invalid or malformed externally supplied metadata is treated as “no identity”, rather than being trusted as a Platinum item ID. This also keeps legacy content-ID fallback on a validated identity value. Added focused test source for normalisation and malformed values. Implemented (unverified); tests/build/runtime not run. Commits: `13937f1`, `29090a8`.

> **P0 HUD readiness correction (2026-11-12):** The HUD previously treated a missing SurvivalModule reference as permission to show default thirst/stamina values, which could advertise survival resources when the module constructor had failed. It now shows those fixed resource rows only when the Survival module is available and the individual feature is enabled. Added focused test source for all four availability combinations. Existing fixed thirst/stamina placement and rotating lower-priority panels remain unchanged. Implemented (unverified); no tests/build/runtime run. Commits: `680f9f2`, `f5db193`.

> **P0 platform-provider hardening (2026-11-12):** The optional Java/Bedrock identity resolver now isolates both runtime exceptions and linkage failures from optional providers, so a missing/incompatible Geyser/Floodgate-side API cannot break ordinary player login/gameplay. Provider IDs are validated and duplicate registration is synchronised; focused test source covers linkage failure followed by a healthy provider, UNKNOWN fallback and duplicate IDs. Important limitation remains: the current branch has no built-in Geyser/Floodgate identity provider registered, so client identity still safely resolves to UNKNOWN unless a compatible provider is supplied. No username-prefix guessing or unsupported Bedrock feature claims. Implemented (unverified); tests/build/runtime not run. Commits: `29e98cd`, `9fe3ec9`, `c6d1011`, `ab7abb2`.

> **P0 lifecycle documentation correction (2026-11-12):** Updated the ModuleRegistry class description to match the dependency-resolved startup and reverse actual startup shutdown order introduced in the earlier lifecycle fix. Commit: `4c7913d`.

> **P0 source correction — module dependency startup order (2026-11-12):** Found that the registry validated dependencies but still started modules in registration order. A module registered before its prerequisite could therefore be marked BLOCKED even when that prerequisite was registered and healthy. Startup now uses a stable dependency-resolved order, preserving registration order where possible; unresolved cycle members/dependants remain visible to the existing safe BLOCKED diagnostics. Shutdown now reverses the actual resolved lifecycle order. Added deterministic test-source cases for out-of-order prerequisites and cycle deferral. Implemented (unverified); no tests/build/runtime run. Commits: `f353d7e`, `9dfb7f8`, `e7d2b31`.

> **P0 source progress — property-home destination validation (2026-11-12):** Saved/public property-home destinations now use the same finite-coordinate and world-height envelope checks as spawn arrivals, in addition to the existing loaded-chunk, world-border, floor/clearance and hazard checks. This prevents malformed saved coordinates from being treated as safe arrival points. Implemented (unverified); no build or tests run. Commit: `c2849c0`.

> **P0 source progress — property furniture interaction (2026-11-12):** Corrected the player journey that previously tried to ray-trace a placement target while the furniture inventory was open. Selecting chair/table/lantern now arms a one-use placement choice, closes the GUI, and places on the block above the next right-clicked world block after rechecking claim ownership/build rights and inventory. Pending choices are cleared when the player quits. Menu instructions now match the actual interaction. Source-only; no tests/build/runtime acceptance run. Commits: `90ec269`, `ec5ad80`, `0c901e9`.

> **P0 source hardening update (2026-11-12):** Spawn-village arrival validation now rejects non-finite/out-of-world-height coordinates and refuses to inspect an unloaded destination chunk, preventing safety checks from loading chunks as a side effect. Focused unit-test source covers coordinate and height boundaries. This is **Implemented (unverified)** only; tests/build/runtime have not been run under the Owner's source-first hold. Commits: `83304e6`, `c5bf06e`, `256505d`.

# PlatinumBridge — Active Work Handover

> **Owner continuation update (2026-11-12):** Batch 14 supported companion/mount/vehicle source work and the documented Batch 18/19 source backlog are recorded complete for source scope, with runtime acceptance outstanding. The Owner's latest instruction is to finish and stabilise existing source, defer feature expansion, and keep the consolidated build/test run on hold until the source pass is closed and approval is given. Earlier hosted Gradle attempts (runs `43213174813` and `43213411562`, including one retry) failed before exposing any job steps; no compiler/test result, JAR, checksum or artifact is available. This is not evidence of a source compilation failure. Once source work is closed, request approval before running Java 25/Gradle verification. No MineKeep deployment, live config/data changes, merge or release is authorised. Future creature/monster/flying-mount/expanded-vehicle ideas remain in [Creature & Transportation Roadmap](CREATURE_AND_TRANSPORTATION_ROADMAP.md).

> **Owner source-consolidation update (2026-11-12):** The Owner has chosen to delay the next full build until as much agreed source work as practical is consolidated, to avoid repeated feature-by-feature build cycles. A source inventory and prioritised pre-build plan has been added in [PRE_BUILD_SOURCE_COMPLETION_PLAN_2026-11-12.md](PRE_BUILD_SOURCE_COMPLETION_PLAN_2026-11-12.md). This supersedes the earlier immediate instruction to run the current build now. Continue source review/implementation first; do not run builds/tests/package a JAR until the source-completion gate is reviewed and reopened. P0 existing-source stabilisation is the current target. P1 and P2 feature expansion are deferred by the Owner and must not be started during this pass. No MineKeep deployment, live config/data change, merge or release is authorised.

> **P0 source hardening checkpoint (2026-11-12):** Property claim persistence previously used permissive YAML loading, risking a malformed claims file being treated as empty and later overwritten. Added `PropertyDataStore` with strict parsing, missing/corrupt-primary backup recovery, fail-closed behaviour when no valid backup exists, preservation of the known-good backup and archiving of the damaged primary. Added focused `PropertyDataStoreTest` coverage. Also corrected furniture placement so access is checked against the target claim and the actor's build rights, rather than requiring the player to stand inside that claim; added pure-rule regression coverage. These tests are committed but have not been run because the Owner has deferred builds until source consolidation is complete. See [P0 Property Persistence Checkpoint](P0_PROPERTY_PERSISTENCE_CHECKPOINT_2026-11-12.md). Continue P0 static review and source hardening; no MineKeep/live data changes.

> **Atlas persistence hardening checkpoint (2026-11-12):** Added shared bounded, backup-aware YAML persistence for Atlas discoveries, personal waypoints and reward claims. Missing/corrupt/oversized primary files can recover from a validated backup; both-invalid states fail closed; damaged primaries are archived before a recovered save; new snapshots are validated before atomic replacement. Added focused `AtlasYamlPersistenceTest` coverage. Tests remain unexecuted under the source-first build hold. See [P0 Atlas Persistence Checkpoint](P0_ATLAS_PERSISTENCE_CHECKPOINT_2026-11-12.md).

> **Shop transaction ledger hardening checkpoint (2026-11-12):** Added bounded backup-aware persistence for the paid shop order and sale-recovery ledgers. Shop orders now receive structural validation of IDs, owners, transaction IDs, prices, item snapshots and states before loading. Added focused persistence tests. Source is committed; tests remain unexecuted under the source-first build hold. See [P0 Shop Ledger Recovery Checkpoint](P0_SHOP_LEDGER_RECOVERY_CHECKPOINT_2026-11-12.md).
> **Additional P0 hardening:** Atlas discovery history, waypoints and reward claims now share bounded, backup-aware YAML persistence with fail-closed recovery and regression coverage. Module dependency declarations are now validated before graph evaluation; malformed/null/duplicate IDs fail only the declaring module and dependent modules are blocked safely. Regression tests are committed but remain unexecuted under the source-first build hold. See [Atlas persistence checkpoint](P0_ATLAS_PERSISTENCE_CHECKPOINT_2026-11-12.md) and [module dependency validation](P0_MODULE_DEPENDENCY_VALIDATION_2026-11-12.md).

> **Property protection correction:** structurally invalid claim records no longer become unclaimed chunks; malformed owner/member/guild/world/chunk data is treated as unavailable/protected. Player and environmental protection handlers now cancel relevant actions if the property store cannot be read, and owned-entity spawn checks fail closed. Piston checks include the base/head and moved-block destinations. The property menu now reports damaged/unavailable claim data safely rather than showing a fake empty plot or surfacing a click-handler exception. Pure-rule tests added; not executed. See [P0 Property Protection Checkpoint](P0_PROPERTY_PROTECTION_CHECKPOINT_2026-11-12.md).

> **Marketplace recovery preservation:** when a valid backup is restored over a damaged marketplace ledger, the damaged primary is now archived first instead of being discarded. Added a regression test that verifies both listing recovery and archive preservation. Not executed. See [P0 Marketplace Recovery Checkpoint](P0_MARKETPLACE_RECOVERY_CHECKPOINT_2026-11-12.md).


**Last updated:** 2026-11-12  
**Active working branch:** `master`  
**Base:** `feature/standalone-core` at `df4eee82d1bb5cf4db149472f22bf03a6f138f88`  
**Latest source-code checkpoint:** `c1fbd93be649cd15944603f9225d0c88392910db` (P0 mob HUD setting refresh correction; source-only, build/test verification remains paused).
**Current work:** Source completion and reconciliation first; build/test verification is intentionally deferred under the Owner's latest instruction. The pre-build source plan is now the active checklist. P0 covers connecting and hardening existing advertised systems; P1 covers the highest-value incomplete gameplay journeys; P2 remains a deferred expansion list. No current-head build/test/JAR/Paper acceptance is claimed.
**Release status:** Not release-ready. No current-head build/test, verified JAR, disposable runtime, Java/Bedrock feature acceptance or MineKeep compatibility is claimed.
**Latest Batch 11 audit checkpoint:** `f6523f8f3b6005b46ecedc5bc20ec8c09c21e299`  
**Latest Batch 12 source checkpoint:** `6d4df3baacc99ee751ebebb14d3b23bdbdfdea19`
**Latest Batch 13 source checkpoint:** `061a5ec0091e52f426bff2c4607b25a6a6269b93`  
**Latest Batch 15 source checkpoint:** `519591fb22500acb9b2d2b9368bab1e97f7ac6f8`  
**Latest Batch 15 integration checkpoint:** `83d1a743a4764e110cdde23ae8f0cd2603b510bc`  
**Latest Batch 16 source checkpoint:** `30fee2138deafe1de7ceb3dee905702d9e4b858f`
**Batch 17 static-audit source checkpoint:** `80f79e6067d7166709b44f5efe13983bf272f0d7`
**Batch 17 current progress:** [BATCH_17_PROGRESS.md](BATCH_17_PROGRESS.md) (verification gate; current-head build, JAR and disposable Paper checks are paused by Owner instruction) · [Current Plugin Benchmark](PLATINUMBRIDGE_CURRENT_PLUGIN_BENCHMARK_2026-11-10.md)  
**Batch 18 current progress:** [BATCH_18_PROGRESS.md](BATCH_18_PROGRESS.md) (supported source review complete; GUI click-through and role acceptance remain paused)  
**Batch 19 current progress:** [BATCH_19_PROGRESS.md](BATCH_19_PROGRESS.md) (source audit and selected fixes complete; crash/restart/restore and legacy coexistence acceptance remain paused)  
**Batch 15 handover:** [BATCH_15_PROGRESS.md](BATCH_15_PROGRESS.md) · [Source completion record](BATCH_15_COMPLETION.md)  
**Batch 16 progress:** [BATCH_16_PROGRESS.md](BATCH_16_PROGRESS.md) (source complete; runtime acceptance open)  
**Batch 12 handover:** [BATCH_12_PROGRESS.md](BATCH_12_PROGRESS.md) · [Completion record](BATCH_12_COMPLETION.md)
**Batch 13 handover:** [BATCH_13_PROGRESS.md](BATCH_13_PROGRESS.md) · [Source completion record](BATCH_13_COMPLETION.md)  
**Batch 15 handover:** [BATCH_15_PROGRESS.md](BATCH_15_PROGRESS.md) · [Source completion record](BATCH_15_COMPLETION.md)  
**Saved checkpoint:** [Current Checkpoint](CHECKPOINT_SNAPSHOT_2026-11-10.md) · [Revised Roadmap](ROADMAP_REBASELINE_2026-11-10.md)
**Historical verification:** clean build/full tests passed at `457b0f4` only; no current-head build/test/JAR/Paper evidence is claimed.
**Batch 2 final source commit:** `d40b1e53fe8b1005667ee56ac3dfba206948a035`  
**Batch 3 final source commit:** `8c30457010201a8b4d78694f28d4c0802bdd9059`  
**Batch 4 first source slice commit:** `21bee6610d0d9d3dedf533582b3afd81976c5260`  
**Batch 4 recovery-log correction:** `9930454d7c61f3a4be655741931a4ee040af85a5`  
**Batch 5 source completion commit:** `16ba2811ac7cc6709d1c1edfabf0b66e4cdf265d`

## Historical roadmap notes — 2026-11-10 (superseded where they conflict with the Owner continuation update above)

- The 24-batch `PHASED_BUILD_ROADMAP.md` is historical and superseded. The current authority is the 28-batch `ROADMAP_REBASELINE_2026-11-10.md`, now updated for the Owner's 2026-11-12 source-only continuation.
- Phase 1 Batches 0–8 are source-scope complete only. No clean build, full test run, verified JAR, Paper boot or Java/Bedrock acceptance is recorded.
- Latest available Gradle run 42778043519 and source-triggered Maven run 42778444752 (followed by documentation-triggered Maven run 42778562551) failed before any job steps were exposed; the latest inspected job returned an empty step list and its log artifact was unavailable (404). No compiler/test result or artifact exists. Treat this as runner/setup failure, not evidence of a source failure.
- Batch 9 source scope is complete: Adventure/Vehicle typed config and parent-child toggle safety; module-vs-feature readiness diagnostics; spawn-village bounds, saved-destination and hazard checks; diagnostics permission/null hardening; static 44-page dispatch audit; Adventure status-card click feedback. A real build/JAR and disposable Paper boot remain open release gates.
- Current 28-batch map: Phase 1 verification/stabilisation Batches 17–19; Phase 2 cross-platform/migration Batches 20–21; Phase 3 The 5 Sleeves Batches 22–25; Phase 4 scale/operations/release Batches 26–28. Batch 14 was reopened on 2026-11-12; Batch 15/16 remain source-complete.
- Historical Owner roadmap decision (2026-11-10): Batch 14 was ON HOLD at that checkpoint. The Owner explicitly reopened it on 2026-11-12; see the current continuation update and [Batch 14 Progress](BATCH_14_PROGRESS.md). Batch 15 — Quests, exploration, dungeons and activity content — is source-complete for its initial engine/content scope; see [BATCH_15_PROGRESS.md](BATCH_15_PROGRESS.md) and [BATCH_15_COMPLETION.md](BATCH_15_COMPLETION.md). Batch 16 is the next source batch. Keep Batch 12/13/15 verification as separate release gates; do not claim any passed.
- Keep working on `feature/standalone-core`. No merge, release, production setting change, MineKeep deployment, player-data migration or legacy-plugin removal is authorised.

## Batch 9 — SOURCE COMPLETE (verification open)

- Added typed validation for Adventure and Vehicle master/sub-feature switches.
- Added bounded validation for pet limits, biome discovery caps, wildlife activity interval/duration/target/reward and racing rewards.
- Kept all Adventure and Vehicle gameplay defaults off; clarified that `core.modules.*.enabled` controls service/module loading while `core.adventure.*` and `core.vehicles.*` control gameplay.
- Added focused tests for malformed config values, safe in-memory fallbacks, disabled defaults and parent/child feature-toggle policy.
- Added a shared feature-toggle policy used by the Admin menu: child features cannot be enabled while their parent is off; changing a parent clears all child toggles first; failed saves restore the previous parent and child values. Player Adventure menu labels now reflect each individual feature's actual readiness.
- Cross-checked activity and race reward/interval limits against runtime clamps and aligned the typed schema to avoid accepting settings the gameplay code would silently clamp.
- These source changes are committed. Tests have not been executed because the latest Gradle workflow attempts (including run 42767991967) failed before any job steps were available; no compiler/test result or JAR is claimed.
- Spawn-village safety follow-up: configured cuboids now reject Y bounds outside the loaded world's height; saved spawn teleport is refused if the current region is missing or the saved destination is outside it. Added pure-rule coverage for inclusive world-height bounds. The editor still leaves the world unchanged until an explicit developer apply action. Saved arrival points now also reject hazardous feet, head or floor materials (fire, magma, campfires, cactus, berry bushes, wither roses and powder snow and pointed dripstone); focused material-rule tests were added.
- The Developer Diagnostics menu now shows per-module runtime states (enabled/degraded/failed/blocked/disabled/registered) and separate Adventure/Vehicle gameplay switches, making it clear that a loaded module does not mean its gameplay features are active.
- Static source audit: all 44 declared menu pages have a central click-dispatch case. Diagnostics detail pages recheck capability on entry/click and handle an unavailable diagnostic service; Adventure cards explain their read-only status when clicked. This is not interactive runtime acceptance.
- Focused tests are committed but unexecuted. No verified clean Gradle build, JAR/checksum, disposable Paper boot, Java/Bedrock acceptance or MineKeep compatibility is claimed.
- Batch 9 source completion record: [BATCH_9_COMPLETION.md](BATCH_9_COMPLETION.md). Next source batch: Batch 12 — survival depth and the world-event director.

## Batch 10 — SOURCE COMPLETE (verification open)

- Character build tree, specialisations, derived attributes, confirmed non-destructive respec, prestige idempotency and save-failure rollback are implemented and exposed through the Nether Star profile.
- Active profession selection/bonus/reset, persisted cooldown timestamps and linked skill/profession rollback are implemented. Static audit covers all eleven skills and all eleven professions.
- Quest and daily/weekly/monthly challenge rewards now use a shared idempotent profile claim transaction: claim marker, Platinum XP/level and first-completion achievement/cosmetic state save together or roll back together.
- Profile journey includes achievements, titles, cosmetic collection, player statistics and privacy-aware live-session leaderboards (overall XP, achievement points, combined skill levels and combined profession levels). Leaderboards currently include loaded profiles only.
- HUD now includes rotating Player/Survival panels, conservative scoreboard ownership/cleanup, owner-scoped boss bars, priority-arbitrated action bars and a per-player nearest-hostile Mob Tracker Bar preference. Mob rank/level nameplates restore for loaded entities after startup; standard entity custom names remain world-visible.
- Static menu audit: 48/48 declared pages have central dispatch cases. Focused tests were added for leaderboard ranking/privacy, atomic reward claims/rollback/overflow and profile persistence of cooldown/privacy settings.
- Completion record: [Batch 10 Completion](BATCH_10_COMPLETION.md).
- Verification remains open: tests have not been verified as executed; latest Maven/Gradle runs failed before steps/logs were available and no artifact was produced. No clean build, JAR/checksum, Paper runtime acceptance, Java/Bedrock device acceptance or MineKeep compatibility is claimed.

## Batch 11 — SOURCE COMPLETE (verification open)

- Native economy transfers are atomic across sender, recipient and optional fee account; marketplace fees can be destroyed in the same journalled transaction. Journal recovery validates saved transition metadata while allowing later transactions to advance live balances.
- Added per-account player receipt history, /platinum pay and staff economy analytics for deposits, withdrawals, transfer volume and fees destroyed.
- Added deterministic guild treasury accounts. Deposits and owner/officer withdrawals use one atomic transfer; the final guild departure is blocked if the treasury is non-zero or cannot be verified. Party departure remains unrelated to treasury funds.
- Added player marketplace listings, search/category filters, buy-now, buyer offers, seller offer management, expiry, fee burn, settlement recovery, receipts and persistent item mailbox.
- Added Nether Star marketplace browse/confirm UI; player commands for listings, offers, mailbox and receipts; staff analytics and settlement reconciliation.
- Listing item removal is saved before activation; mailbox items are saved before their parcel is marked delivered. Marketplace ledger writes are rollback-safe, forced to disk, atomically replaced and backed up. File and record counts are bounded.
- Focused test source covers journal transfers/fee burns/receipt history, summary analytics, listing settlement, offers, cancellations, duplicate offer IDs, duplicate and simultaneous reservations, backup recovery and mailbox delivery idempotency. Test execution is not verified.
- Scope boundaries: physical in-world stalls and a separate reserved-funds global buy-order book are deferred; fixed-price listings and buyer offers provide the initial sell/bid workflow. Buyer offers do not reserve funds; balance is rechecked at acceptance. Seasonal/supply-demand pricing is deferred. General item trading remains separately gated.
- Completion record: [Batch 11 Completion](BATCH_11_COMPLETION.md).
- Latest hosted build runs failed before steps/logs were available and produced no artifact. No verified clean build, JAR/checksum, Paper startup, full-inventory/disconnect/restart runtime drill, Java/Bedrock acceptance or MineKeep compatibility is claimed.

## Batch 12 — SOURCE COMPLETE (verification open)

- Event Director lifecycle/persistence, five runtime adapters (Zombie Horde, Blizzard, Heatwave, Toxic Fog and Supply Drop), player/staff commands, atomic event XP claims and regional contribution boss-bar HUD are implemented in source.
- Survival depth includes profile-backed survival history; roof/enclosure/insulation/heat/water shelter scoring; biome-based source-water risk identification, campfire boiling and food-illness treatment; and owner-bound Medical Stations with timed, cancellable, save-before-consume treatment.
- Event Director and all new event types remain disabled by default. Drought, Flood and Meteor Shower remain unavailable until a reversible world-change journal, protection/claim checks, loaded-chunk queue, strict edit budget and emergency/restart restoration are implemented and tested.
- Focused test sources are committed but have not been executed in a verified build.
- Latest inspected Gradle run `42788430786` and Maven run `42788362663` failed before exposing any job steps (empty step lists); no compiler/test diagnostics or JAR artifact exists.
- No clean build, JAR/checksum, Paper runtime acceptance, Java/Bedrock acceptance or MineKeep compatibility is claimed. No live server changes were made.
- Completion record: [BATCH_12_COMPLETION.md](BATCH_12_COMPLETION.md). Next source package: **Batch 13 — Combat, mobs, crafting and encounter director**. Source completion is recorded in [BATCH_13_COMPLETION.md](BATCH_13_COMPLETION.md); verification remains open. Next planned source batch: Batch 15 — quests, exploration, dungeons and activity content. Batch 14 — companions and vehicles — is deferred and ON HOLD by Owner decision.

## Owner rules

- Work on `feature/standalone-core`; GitHub is the source of truth.
- Do not merge, release, deploy, alter the live MineKeep server, migrate data or change production settings without explicit approval.
- No local clone or SSH workflow is required.
- Report source implementation, automated test execution, build verification and runtime verification separately.
- Continue source review and implementation independently of hosted build automation; do not wait on it or make it a development plan dependency.
- Preserve the tracked `server/` snapshot and `libs/` binaries unless a verified backup and separate Owner decision authorise a change.
- Routine gameplay actions should use the Nether Star GUI, not require chat commands.

## Batch 0 — COMPLETE

Repository navigation, agent operating guidance, generated indexes and repository hygiene dispositions are complete on this branch.

- README and `AGENTS.md` establish project navigation, source-of-truth order, safety boundaries and agent task rules.
- Development operating guide defines agent roles, indexing, parallel-work boundaries and the batch sequence.
- Markdown and JSON project indexes inventory source/test files, configuration keys, resources, workflows and retained reference JAR names.
- Deterministic index generator and project-index workflow are committed.
- PR template and structured issue forms are present.
- Removed 106 generated/local files from `.idea/`, `.gradle/` and `build/`.
- Preserved `server/` world data and `libs/` reference binaries. Gradle is canonical; `pom.xml` remains legacy metadata.

## Batch 1 — COMPLETE (source implementation)

**Tracker:** [Issue #6](https://github.com/platinumsoundz/platinumbridge/issues/6).

### Implemented

- Bounded, de-duplicated diagnostics with stable IDs, severities, phases, timestamps, recovery notes, redaction, report writing, search and pagination.
- Isolated bootstrap stage runner: a failed independent stage does not prevent later stages from running.
- Module registry catches constructor, dependency declaration, startup, rollback and shutdown failures; detects dependency cycles and blocks affected modules/dependants.
- Module resource scopes isolate task and cleanup failures.
- Per-listener event registration boundaries. Three consecutive failures disable only the affected handler; successful calls reset the failure counter.
- Periodic runtime health monitoring for module-state transitions, data-folder writability and configuration validation.
- Typed safety-critical configuration schema with range/type validation and safe in-memory fallbacks.
- Safe config reload: malformed YAML is rejected before active config reload; validation itself does not write invalid values back to disk; a later explicit save may persist corrected in-memory values.
- Named capability registry for admin/developer operations; unknown capabilities fail closed.
- Developer setting changes use typed allowlists, validation, confirmation and audit reporting.
- Audit queue overflow and write/flush failures feed into diagnostics; failed writes retain queued records.
- Nether Star diagnostics dashboard has clickable details, pagination and search via `/platinum diagnostics search <words> [page]`.
- Configuration commands provide permission-gated validation, read-only preview and controlled reload.

### Tests added (16 focused test cases; not executed in a verified build)

- Diagnostic grouping/redaction/recovery/bounds/search.
- Module dependency readiness and cycle detection.
- Event handler circuit-breaker reset/threshold.
- Independent bootstrap-stage continuation after injected failure.
- Config schema validation/fallback.
- Capability mapping and fail-closed behaviour.

### Evidence boundary

Batch 1 source implementation and test additions are committed. The tests have not been run in a verified build, and no clean Paper boot or player acceptance test is claimed. Runtime testing remains a separate verification step; it does not hold up the next source-development batch.

## Batch 2 — COMPLETE (source implementation)

### Completed in this source slice
- Added schema 6 exact `long` profile counters, generic owned-content IDs and unique per-player content instances alongside existing decimal statistics.
- Skill XP and skill levels now use exact integer counters, avoiding `double` precision loss above 2^53.
- Existing schema 0–3 skill XP/level statistics are migrated only when non-negative whole numbers are within the exact integer range of a `double` (up to 2^53); larger legacy values are treated as ambiguous and are not guessed.
- Profile saves retain a `.yml.bak` copy before replacing the primary file; a failed backup prevents replacement of the only known-good file. Isolated tests now cover schema 6 round-trip, corrupt/missing primary recovery, backup preservation, failed backup rotation and future-schema rejection.
- Profile loading can recover from a missing or invalid primary YAML file by reading the backup while preserving a damaged primary for inspection.
- Backup rotation validates the existing primary identity/schema first, so a damaged primary cannot overwrite the known-good backup.
- Added 35 focused test cases for exact long counters, overflow rejection, nested counter restoration, safe legacy migration, profile backup-source validation, reward-ledger validation, content metadata, generic ownership, item/content dependency and backup-aware profile deletion.
- Reward transaction ledger now validates canonical transaction IDs/states and keeps a `.bak` recovery copy; a damaged primary cannot overwrite a valid backup. Isolated tests cover state reload, duplicate protection, recovery of uncertain STARTED transactions without automatic replay and preservation of the good backup while replacing a damaged primary.
- The Nether Star profile now links to progression and skills; skill entries open a detail page, and the route safely reports when the skills module is disabled.
- Canonical content definitions now support namespaced IDs, kind (including a dedicated Sleeve category), schema version, display name, tags, finite numeric attributes, platform asset references and validated canonical behaviour/interaction/progression/reward extension references.
- Player profiles now persist generic owned content IDs for future creature, vehicle and equipment ownership while preserving the existing Sleeve ownership API.
- Player profiles now store multiple unique instances of the same content definition, each with its own UUID, level, exact XP, custom name, numeric attributes and string metadata. Instance IDs are stable and an instance cannot be silently retargeted to a different definition.
- Per-instance data is bounded (1,000 instances per player; 64 attribute and metadata fields per instance; 64-character custom names; 512-character metadata values). A definition cannot be released while instances still reference it, including Sleeve definitions.
- Per-player instance count and per-instance custom data sizes are bounded to protect profile files. A content definition cannot be released while player-owned instances of it remain.
- Built-in Platinum items carry both their existing legacy item ID and canonical content ID; legacy IDs can resolve through the compatibility registry.
- Content module now starts before the item module; the item module declares a hard dependency on content and uses its legacy identity registry for old-item resolution.
- Native skill actions are now connected for mining, farming, fishing, fighting, foraging, excavation, archery, defence, alchemy, enchanting and agility. Skill XP remains exact `long` profile data.
- Skill XP event handlers use the existing profile autosave/session-save path rather than forcing a synchronous YAML write for every block, hit or defensive action. A crash can therefore lose unsaved action XP up to the autosave interval.
- Block XP ignores player-placed and world-formed skill-relevant blocks during the current server session to reduce place/break and cobblestone-generator farming. This provenance cache is in-memory and resets on restart; durable block provenance remains future work.
- Alchemy XP is attributed to the most recent player who interacted with a brewing stand; the attribution is in-memory and is removed when that player quits.
- Corrected progression rollback so abilities granted by the failed transaction are removed without being converted into explicit staff/player locks.
- Profile existence now recognises recovery backups, and profile deletion removes the primary, backup and interrupted-write temporary files together. Negative schema versions are rejected.
- Added tests for schema 4 counter migration, invalid negative schemas, backup-aware deletion and the item module's content dependency.
- A YAML content loader scans `plugins/Platinum/content/*.yml`; malformed or duplicate files are rejected individually while later definitions continue loading. The field contract is documented in `docs/CONTENT_DEFINITION_SCHEMA.md`.

### Final integration completed in Batch 2
- Completed the source-level player journey across profile, action awards, progression/skills, reward transaction handling, canonical item/content identity, Nether Star profile/skills GUI, autosave/session persistence and audit/diagnostics.
- The Nether Star profile summary now displays the number of owned canonical content definitions and unique owned content instances; the skill menu exposes all 11 registered skills with individual detail pages.
- Reward-provider execution now isolates each provider failure and continues to the next independent provider. If any provider fails, the transaction is marked FAILED, the outcome is audited, and automatic replay remains blocked because a provider may already have applied a side effect.
- Economy audit-writer exceptions no longer convert an already-persisted balance transaction into a reported failure that could prompt a duplicate retry.
- Profile load/save failures are added to the diagnostics collector. Failed unload saves keep the profile loaded; autosave intervals are bounded to 30–3,600 seconds.
- Added an unversioned schema-0 migration fixture and a failed-reward non-replay test. Batch 2 now contains 35 focused test cases added or extended.
- Per-content behaviour/progression/reward engines and creature/vehicle lifecycle implementation remain future shared-content work (Batch 7), not a hidden Batch 2 dependency.
- Reward-ledger compaction is deliberately not automatic: pruning idempotency keys without a safe event horizon could allow old reward triggers to pay twice.

**Batch 2 source exit:** COMPLETE. The source journey is implemented and statically reviewed. The 35 focused tests are committed but have not been executed in a verified build. No clean build, verified JAR, Paper runtime boot, Java/Bedrock acceptance test or live-server change is claimed.

## Batch 3 — COMPLETE (source implementation)

### Survival, RPG and environment integration
- Existing thirst, stamina, body temperature, injury/condition, medical item, Blood Moon and Acid Rain foundations are now driven by elapsed-time-safe simulation calculations. The simulation interval is configurable from 5–300 seconds (10-second default); per-minute rates are scaled consistently rather than assuming each scheduler run represents one minute.
- Infection exposure and stage progression preserve elapsed time across configured stage boundaries; periodic infection damage uses interval crossing instead of floating-point modulo. Food-poisoning recovery, injury recovery, temperature changes, dehydration damage and thirst drain are time-scaled. Bleeding has its own one-second scheduler and configurable damage interval.
- Added independent switches for thirst, stamina, temperature, injuries, food illness and world events. Blood Moon, Acid Rain and medical recipes retain separate switches.
- Added 9 focused test cases: 7 survival simulation math cases and 2 survival configuration validation cases. Tests are committed but not executed in a verified build.
- Added typed configuration validation for survival rates, thresholds, probabilities, intervals, durations, protection values and feature switches. Invalid known values use safe in-memory fallbacks; no silent YAML rewrite.
- Survival event/player failures are reported through diagnostics. Per-player Acid Rain checks, per-world event processing and event HUD updates are isolated so an individual failure does not cancel the whole simulation task.
- Medical treatment now uses main-hand-only interactions, ignores cancelled events, snapshots affected conditions, persists the treated profile before consuming a supply, and restores in-memory condition values when saving fails.
- Medical recipes are tracked and removed at module shutdown. The Admin & Developer → Survival & Environment Nether Star page can toggle all six feature switches, Blood Moon, Acid Rain and medical recipes; recipe registration is reconciled immediately.
- The Survival menu shows disabled features clearly. The HUD now shows temperature and active condition count alongside enabled thirst/stamina values.
- Hot/cold biome classification covers Nether heat and additional ice/taiga/cold-ocean biomes. Temperature is bounded before simulation to recover safely from out-of-range stored values.
- Documentation added/updated: docs/SURVIVAL_CORE_BATCH_7.md, docs/PLATINUM_SURVIVAL_SYSTEM.md, docs/CONFIG_AND_FEATURE_MAP.md, ROADMAP.md, README.md, docs/START_HERE.md and this handover.

**Batch 3 source exit:** COMPLETE. The 9 focused tests are committed but have not been executed in a verified build. No clean build, verified JAR, Paper runtime boot, Java/Bedrock gameplay acceptance or live-server change is claimed.

## Next batch — Batch 4

Complete the native economy and commerce journey: durable transaction journal and idempotency, shop purchase/sale rollback, inventory delivery safety, Auto-Sell Chest and spawner transactions, and restart-safe two-player trade escrow. Keep public trading disabled until the transaction and restart recovery paths are implemented and verified.

## Preserved data and release boundary

- `server/`: 182 tracked files including three world folders. Preserve until a verified backup and separate Owner decision.
- `libs/`: 52 JARs plus two non-JAR files. Not declared as Gradle dependencies or packaged. Provenance/licences remain unverified; do not bundle or redistribute.
- `pom.xml`: retained as legacy compatibility metadata.
- No Git history rewrite, live MineKeep change, player/world data change, merge, release or deployment has occurred.


## Roadmap reconfiguration — 2026-11-10

A pre-Batch-4 completeness review expanded and clarified the remaining work. The authoritative detailed plan is [Master Roadmap](../ROADMAP.md); the feature inventory is [Master Feature-Gap Register](MASTER_FEATURE_GAP_REGISTER.md).

- **Batch 4:** economy, shops, marketplace, durable transactions, offline-safe delivery and restart-safe trading.
- **Batch 5:** combat, equipment, crafting, gathering, professions and encounter depth.
- **Batch 6:** onboarding, tutorial/handbook, configurable spawn village, quests, achievements/challenges, parties/guilds, homes/property and community.
- **Batch 7:** world/adventure systems, creatures/pets, ecology, vehicles/garages/racing and dynamic activities.
- **Batch 8:** Java/Bedrock presentation, accessibility, admin/operations, security, backups/restore, staging and private release candidate.

### Spawn village decision and implementation boundary

The plugin can place blocks and build first-party structures through Paper's world API. The planned village is a native, versioned blueprint/palette, not a mandatory WorldEdit schematic. It will include a configurable spawn anchor, plaza/fountain, welcome/tutorial building, merchant street, blacksmith, adventurers' guild, notice board and reserved stable/garage area.

This is planned for Batch 6, not built yet. Structure placement must be staff-previewed and confirmed, bounded per tick, restricted to an explicitly selected safe footprint, idempotent, protection-aware and reversible. It must never silently overwrite existing player builds or mutate the live MineKeep world. Initial acceptance belongs on a disposable staging world. Spawn routing and structure generation are separate toggles.

**Current development remains Batch 4 next.** This documentation update does not start Batch 4 or authorize live changes.

### Spawn village editor requirement added

The Batch 6 plan now explicitly requires a Nether Star Developer Centre **Edit Mode** toggle and **Save Changes** action, plus unsaved-change warnings, versioned blueprint snapshots, backup, undo/redo, preview, discard and restore. Blueprint saving is separate from world rebuilding. Dedicated developer permission is required; moderator role alone does not grant village editing. See the Master Feature-Gap Register.


## Batch 4 — IN PROGRESS (first implementation slice)

### Durable native economy journal
- Added an append-only, SHA-256-checksummed transaction journal at `plugins/Platinum/economy/transactions.log`.
- Each journal event records a canonical transaction ID, account UUID, direction, amount and exact before/after balances.
- A complete newline-terminated record is forced to disk before the provider reports the transaction as applied.
- Exact duplicate journal entries are idempotent; reusing an ID with different details is rejected.
- Startup replays journal entries missing from the YAML snapshot only when the stored balance exactly matches the recorded before-balance. Conflicting state fails closed instead of guessing.
- An incomplete final append is truncated to the last complete record. A checksum mismatch or malformed complete record fails closed and is preserved for investigation.
- If the journal append succeeds but the YAML snapshot refresh fails, the transaction remains committed and in-memory; startup can reconcile the durable journal into the snapshot. This avoids telling a caller that a committed transaction failed and prompting a duplicate retry.
- Added 6 focused journal tests for ordered reload, duplicate identity, conflicting reuse, torn-tail recovery, checksum corruption and balance-transition validation. Tests are committed but not executed in a verified build.

### Known boundaries / next work
- Journal compaction is deliberately not automatic. Removing old transaction IDs without a durable retention horizon could re-enable duplicate payments.
- The current YAML snapshot is not yet backup-rotated; malformed snapshot recovery and operator reconciliation tooling remain to be implemented. Complete journal corruption fails closed.
- Shop purchase/sale inventory changes still need durable offline-safe item delivery and compensation records; an in-memory inventory rollback is not crash-safe.
- Auto-Sell Chest ownership/stock/hopper/reclaim lifecycle still needs full restart and overflow acceptance.
- Spawner ownership, placement, reclaim and anti-farm controls need transaction-level verification.
- Two-player trade remains an in-memory session and must stay disabled until durable escrow and restart recovery are implemented and verified.
- No verified build, test execution, JAR, runtime or live-server change is claimed.


### Batch 4 — Auto-Sell Chest payout recovery hardening
- Auto-Sell Chest now computes a deterministic transaction ID from its world/block location, persisted sale sequence and eligible inventory fingerprint.
- Wallet credit occurs before stock removal. If the server stops after the durable credit but before the chest's empty state is saved, the next cycle repeats the same transaction identity; the native economy rejects it as a duplicate and the chest can safely finish clearing without paying twice.
- A successful or already-committed duplicate outcome is treated as paid; non-committed failures leave stock untouched.
- The sale sequence advances with the post-sale chest state. If the tile-state update fails, stock is restored in memory and the old sequence is retained so the same durable transaction can be reconciled.
- Added 3 pure identity tests. They are committed but not executed in a verified build.


### Batch 4 — crash-recoverable shop purchase delivery
- Added a durable purchase-order ledger at `plugins/Platinum/shop/purchases.yml`, storing order ID, owner, economy transaction ID, price, serialized item snapshot and state.
- Purchase intent is persisted before charging. A successful charge is recorded as PAID before item delivery.
- Delivered items carry a temporary per-order PDC receipt. The ledger is marked DELIVERED before that receipt is stripped; if the process stops between insertion and ledger acknowledgement, the next join can detect the receipt and avoid issuing another copy.
- PAID orders that have no receipt are retried on player join; if the inventory is full, the order remains pending and the player is notified.
- PREPARED orders are reconciled against the durable economy journal: committed debit becomes PAID; absent debit is cancelled.
- The shop module registers the delivery recovery listener. Purchase flow has a distinct PENDING_DELIVERY result.
- Added strict order-state transitions and a 100,000-order safety ceiling. Ledger corruption fails module startup rather than discarding purchase history.
- This is source-level recovery logic; actual Paper inventory/world save crash testing is still outstanding.


### Batch 4 — current implementation checkpoint
- Native economy: checksummed append-only write-ahead journal, forced durable commits, duplicate identity checks, torn-tail repair and conservative startup reconciliation. Journal lookup is exposed to dependent recovery workflows.
- Shop purchases: persistent PREPARED/PAID/DELIVERED/CANCELLED order ledger with serialized item snapshot, economy journal reconciliation, temporary item receipt marker and join-time retry for paid deliveries. Inventory-full orders remain pending rather than being silently refunded or discarded.
- Auto-Sell Chests: deterministic location/sequence/content transaction IDs; payout before stock clear; duplicate committed retries finish the clear without a second credit.
- Spawners: existing native owner-tagged whitelist and reclaim path retained; explosion/piston protection and anti-farm acceptance remain to be finished.
- Player trading: TradeModule is registered but explicitly disabled by `core.modules.trade.enabled: false`; persistent escrow source now records offers, return/transfer recipients, item receipts and restart cancellation. The Nether Star menu presents it as Coming Soon until tests and Paper restart acceptance pass. Durable two-player escrow is still a Batch 4 exit requirement.
- Marketplace sales now persist a sale intent and original slot/item snapshots before wallet credit. Exact source stacks receive a sale receipt; recovery checks the durable economy journal and completes the item removal or cancels an uncommitted sale. Source-level crash reconciliation is implemented but not runtime-tested.
- Tests added for journal, Auto-Sell identity, shop purchase/sale ledgers and spawner ownership. None are claimed as executed.
- No verified build, JAR, Paper runtime, Java/Bedrock acceptance, or live-server modification.


### Batch 4 — latest implementation update
- Marketplace pending paid deliveries now appear in yellow in the Nether Star menu, not as failed purchases.
- ShopModule registers the player-join delivery recovery listener. Purchase receipt markers remain attached until the DELIVERED state is durably saved.
- Native spawners resist entity/block explosions, fire and piston movement. Missing or malformed owner metadata fails closed; only the recorded owner or a Platinum administrator may reclaim a tagged spawner.
- Added tests for shop order reload/state transitions and spawner ownership rules. Tests remain unexecuted.
- Player trading remains disabled in config and unregistered. Marketplace sale crash recovery, durable two-player escrow, economy snapshot backup/reconciliation and journal retention/compaction remain unfinished Batch 4 exit work.


### Batch 4 — durable marketplace sale recovery (latest)
- Added a separate persistent sale-intent ledger at `plugins/Platinum/shop/sales.yml`, storing the owner, stable economy transaction ID, payout, source inventory slots, original item snapshots and sale state.
- Marketplace sales now persist PREPARED before touching player inventory, mark the exact source stacks with a temporary PDC sale receipt, and credit the wallet through the native idempotent economy journal.
- Recovery checks whether the wallet transaction committed. Uncommitted PREPARED sales are cancelled and their receipts cleared; committed sales reconcile exact source slots and remove the sold quantity without paying again.
- Partial-stack receipts remain until APPLIED/COMPLETE is durably recorded. If the inventory reduction was saved before the ledger state update, recovery recognises the reduced amount instead of removing it twice.
- Sale and purchase ledgers build per-owner pending indexes at startup, so player join/Marketplace recovery does not scan every completed transaction. Journal transaction lookup is now constant-time.
- Added tests for sale intent snapshot reload, state transitions and invalid sale quantities. Tests remain unexecuted.
- The Marketplace menu now retries pending paid deliveries and sale reconciliation when opened, in addition to player-join recovery.
- Known limits: both shop ledgers have bounded 100,000-record retention but no safe compaction yet; actual Paper inventory save ordering and crash/restart acceptance remain unverified.


### Batch 4 — economy snapshot recovery and limits
- Native economy balance snapshots now rotate a verified prior `balances.yml` into `balances.yml.bak` before replacement.
- Startup validates stored account UUIDs and non-negative, two-decimal balances. If the primary snapshot is malformed or semantically invalid, it is preserved as a uniquely named `.corrupt-<id>` file and the backup is restored without overwriting that backup.
- A missing primary can also be restored from the backup. If both primary and backup are invalid, startup fails closed rather than inventing balances.
- Snapshot writes preserve the last known-good backup when the current primary is corrupt.
- The transaction journal now enforces its 64 MiB limit before appending; it will reject new writes at the limit rather than create a journal that cannot be loaded at startup.
- No journal compaction is enabled. A safe retention/checkpoint scheme must preserve old transaction IDs so duplicate purchases/sales cannot be replayed.
- These recovery paths are source-implemented but not yet fault-injection or Paper-runtime tested.


### Batch 4 — persistent two-player trade escrow (source implementation)
- Replaced the unsafe in-memory-only item handoff with a durable YAML escrow ledger. Each offer is persisted before the source inventory is changed, with the source slot, owner, full item snapshot and a unique offer ID.
- Cancelling or restarting an OPEN session returns items to their original owners. A committed trade persists both recipient mappings before delivery begins.
- Temporary PDC escrow and delivery receipts allow recovery to distinguish items still in the original inventory from items already removed or delivered. Delivery is retried on login and periodically while players are online; full inventories leave items pending.
- Removing an offer creates a durable return operation. A returned offer is excluded from any later session commit.
- Ledger mutations roll back their in-memory state if the durable write fails, preventing a failed write from creating a phantom offer or partial commit.
- Added tests for restart cancellation, committed recipient routing, returned-offer exclusion and default-disabled configuration. Tests are committed but not executed.
- Trade remains disabled in `core.modules.trade.enabled: false` until source tests and Paper crash/restart acceptance are complete.


### Trade activation safety gate
- `core.modules.trade.enabled` defaults to false.
- `core.trade.escrow-verified` separately defaults to false.
- TradeModule refuses to start unless both gates are explicitly enabled. This prevents a config toggle alone from exposing unverified item-transfer code.
- Neither setting has been enabled on the live server.


### Batch 4 — final source checkpoint for this work pass
- Persistent trade escrow now has explicit rollback of in-memory YAML state when a durable write fails. A failed offer write cannot leave a phantom offer that a later commit could transfer.
- Committed transfers clean up stale source receipts on the original owner's next login; returned offers strip their escrow receipt; delivered item receipts are cleaned only after the ledger records DELIVERED.
- Trade activation requires both `core.modules.trade.enabled: true` and `core.trade.escrow-verified: true`. Both remain false by default.
- Auto-Sell Chest and native spawner protections remain source implemented; spawner engine limits use bounded spawn count, delay, nearby-entity cap and player range.
- Latest focused test additions cover economy journal, Auto-Sell transaction identity, shop order/sale ledgers, spawner ownership and trade escrow restart/recipient routing. None have been executed in a verified build.
- Latest trade hardening commit: `47fb26091ec0eb3c22eeb7255f333183d6083f71`.
- Current Batch 4 exit work remains: economy/admin reconciliation and suspicious-transaction monitoring; safe compaction/retention for journal and YAML ledgers; full failure-injection tests and Paper restart/dupe/overflow acceptance. No JAR or live deployment.


### Batch 4 — economy anomaly monitoring and trade cancellation hardening
- Added an advisory `EconomyRiskMonitor` for configurable high-value transactions and rapid transaction bursts. Signals are written to the existing audit log as `economy.suspicious.*` with `REVIEW_REQUIRED`; it does not block payments or automatically punish players.
- Defaults: high-value threshold 10,000.00; 8 transactions within 60 seconds. Both are configurable under `core.economy.monitor`.
- Monitoring memory is bounded to 20,000 tracked accounts and rapid-burst alerts trigger at the threshold crossing rather than on every subsequent transaction.
- Added focused unit tests for large-transaction signals, rapid bursts and invalid threshold configuration. Tests are committed, not executed.
- Hardened trade cancellation: the live session and escrow UI are no longer discarded until the cancellation/return state is durably written. Failed writes keep the escrow session locked and schedule bounded retries while the plugin remains enabled; startup recovery remains the final safety net.
- Added a failure-injection test proving a failed escrow write rolls back the in-memory offer instead of leaving a phantom transfer.
- This remains advisory monitoring, not a complete admin reconciliation dashboard. The append-only economy journal and YAML ledgers still need a safe, backup-coordinated retention/compaction design; the journal's 64 MiB limit currently fails closed rather than deleting history.


### Latest Batch 4 checkpoint — 2026-11-10
- Economy risk monitor is now wired into successful native transactions. Its thresholds are included in typed ConfigSchema validation, with safe defaults restored in memory if invalid.
- The separate trade escrow verification switch is also in ConfigSchema and remains false by default.
- Added tests for monitoring thresholds and safe config fallback.
- Added a trade cancellation failure-injection test. It verifies that a failed ledger write does not leave a phantom offer in memory.
- Latest branch HEAD observed: `dfa7225db362f7bf5ed5a5c67827fca8f62afbd9`.
- Source-level brace/string balance checks were clean for the files touched in this pass. This is not a Java compile or test result.
- No build/test execution, JAR creation, Paper runtime test, or MineKeep changes are claimed.


### Batch 4 follow-up — shop ledger failure consistency

`ShopOrderLedger` now snapshots its in-memory YAML state before creating an order or changing an order state. If the atomic file replacement fails, it reloads the prior snapshot before returning the error. This prevents later calls in the same server session from observing a phantom PREPARED/PAID/DELIVERED transition that was never persisted.

This is a source-level consistency fix only. The shop ledger still needs backup/recovery and bounded retention policy, and the new failure path has not been executed in a verified test run. It does not close Batch 4 acceptance.

### Current Batch 4 exit gate

Source implementation is substantially advanced, but Batch 4 remains **IN PROGRESS** until all of the following are addressed:
- Read-only economy/admin reconciliation report and staff-facing access path.
- A backup-coordinated checkpoint/retention design for the economy journal and shop/sale/trade ledgers. Do not truncate the journal or delete idempotency keys until replay from every retained backup is proven safe.
- Failure-injection coverage for shop ledger create/state transitions, economy snapshot/journal interruption, sale recovery and trade cancellation/delivery.
- Private Paper staging acceptance for purchase/sale crash windows, Auto-Sell Chest payout/stock recovery, spawner ownership/reclaim, trade restart cancellation, committed delivery, disconnects, inventory overflow and duplication.
- Review and verify the interactions between the native spawner, shop, economy and inventory systems.

Tests currently committed remain unexecuted; no clean build, JAR, Paper runtime verification or live MineKeep change is claimed. Trading stays disabled by both default-off activation gates.

### Batch 4 completion checkpoint — source implementation scope

The remaining staff reconciliation surface is now present as a read-only command: `/platinum economy reconcile`. It is gated by `admin.config`, summarizes the native append-only journal's transaction count, deposit/withdrawal counts and totals, and records a staff-view audit event. It does not edit balances, replay transactions, truncate records or mutate ledgers. The summary calculation has a focused unit test.

The shop order ledger now restores its prior in-memory YAML state when a durable create/state write fails. Existing trade escrow rollback/retry protections remain in place.

**Retention decision:** automatic journal/ledger compaction is deliberately NOT enabled. The current journal and ledgers preserve idempotency and recovery evidence; deleting history without a verified coordinated checkpoint across every backup could cause duplicate transactions or lost balances. The 64 MiB journal limit therefore remains fail-closed and requires operator maintenance before further transactions. This is an explicit safety decision, not an unfinished destructive cleanup task.

**Batch 4 source scope is considered implemented.** This does not mean release acceptance is complete:
- The committed automated tests have not been executed in a verified build.
- Paper staging restart/crash/overflow/duplication acceptance has not been performed.
- Java/Bedrock runtime behaviour has not been verified.
- Player trading remains disabled behind both default-off gates.
- No JAR has been produced or installed; no live MineKeep changes have been made.

Next stage is verification and defect correction, not production activation. Keep all production changes behind separate explicit approval.


## Batch 5 completion checkpoint — 2026-11-10

**Source implementation status: complete for the Batch 5 native gameplay tranche.** The branch now contains the following connected systems:

- **Combat rules:** profile-backed PvP combat tags with configurable duration and logout policy; tagged players cannot teleport by default, death clears the tag, and the default logout policy retains the remaining tag until expiry/reconnect.
- **Safe zones:** configurable world-space cuboids cancel player-vs-player damage when either participant is inside. The default region list is empty and must be configured with real world coordinates before any area is protected.
- **Damage and equipment:** the existing Platinum Sword continues to scale through Fighting mastery; an optional matching four-piece armour set mitigation modifier is available but disabled by default; elemental/environmental damage multipliers are configurable and neutral (1.0) by default.
- **Boss encounters:** persistent health-threshold phases for vanilla bosses and entities marked with the native `boss` mob rank; target-acquisition warnings; bounded, in-memory player contribution tracking with a maximum 50 Fighting XP total per encounter (only online contributors are paid when the boss dies); configurable bonus loot tables, empty by default.
- **Mob rank integration:** the existing native rank roller now recognises the `boss` rank. Boss rank spawning remains disabled by default; its chance and health/damage multipliers are configurable.
- **Gathering:** optional bounded vein mining and tree felling use the player's normal `breakBlock` path so each extra block still produces a normal block-break event for protection plugins. Both actions require sneaking, survival/adventure mode and a preferred tool; they are disabled by default pending staging acceptance, and chain size/radius are bounded.
- **Professions:** eleven profile-backed tracks (blacksmith, engineer, chef, alchemist, hunter, farmer, miner, fisher, merchant, explorer and forager), with configurable XP and anti-farm cooldowns. Rewards are linked to mining, mature crop harvest, logs/leaves, fishing, hostile kills, crafting, furnace refining, anvil repair, smithing, potion use, exploration and completed Marketplace purchases/sales.
- **Player UI:** the Skills page in the Nether Star menu now links to a profession progress page. The Admin & Developer Systems page also links to a Combat, Equipment & Professions control page for live feature switches (safe zones, boss phases, elemental affinities, armour bonuses, gathering, professions, boss-rank spawns, plugin teleports and logout policy). The page respects independent feature toggles.
- **Equipment progression:** the existing Forge upgrade identity and enchanting skill paths remain the native upgrade/enchantment foundation; vanilla anvil/grindstone repair is preserved. No new melee weapon catalogue was introduced.

**Safety defaults and limitations**
- Safe-zone cuboids are not pre-populated; configure `core.combat.safe-zones.regions` before expecting protection in a spawn area.
- Chain gathering and armour set bonuses remain off by default until private Paper acceptance.
- Boss rank generation remains off by default; bonus boss loot tables are empty by default.
- Elemental multipliers are neutral by default, so the new affinity layer does not alter existing balance until configured.
- The combat logout policy is non-punitive: `keep-tag` by default or `clear-tag` when configured. No automatic death or item-loss penalty is applied.
- The existing approved equipment scope remains Platinum Sword and Sleeve prototype; no expanded melee catalogue is included.
- Crafting/refining XP is implemented through vanilla crafting, furnace extraction, anvil and smithing station events; no new custom recipe catalogue is enabled in this batch.

**Tests added (not executed):** profession progression/curve, safe-zone bounds, combat-tag expiry/reconnect and boss phase/contribution calculations. No successful clean Gradle build, test run, Paper runtime test, Java/Bedrock acceptance or JAR is claimed.

**Production boundary:** no merge, release, deployment, MineKeep file change, config change or live data change has been performed or authorised. Keep all newly configurable systems on their safe defaults until the Owner has reviewed a verified private test candidate.


## Batch 6 pre-close checkpoint (superseded) — 2026-11-10

**Status: superseded by the Batch 6 completion entry below.**

Additional Batch 6 work now committed on `feature/standalone-core`:

- Spawn-village editor: dedicated developer capability; visible Edit Mode and unsaved-change count; save, undo, redo, discard, preview, confirmed air-only apply, blueprint backups, previous-version selection and backup restore. Session edits revert on logout, world change, inactivity, permission revocation and shutdown. Save and apply remain separate.
- Spawn safety: saved arrival point must have solid ground, two clear non-liquid blocks and be inside the configured region/world border. First-time onboarding can route to the configured spawn. Apply checks loaded chunks before block access, refuses to overwrite claims, invokes build/place protection events, refuses to apply while the editor has unsaved changes, and validates saved world/footprint.
- Player journey: first-join welcome and Player Handbook; three event-driven starter quests; daily, weekly and monthly challenges with stable UTC calendar keys; achievement milestones and durable achievement points; challenge/quest XP and bounded guild XP progression.
- Community: friends, parties, guilds, configurable guild size, owner/officer ranks, shared guild progression, collective daily/weekly guild challenges, mailbox and private player reports. A separate `platinum.moderator.reports` permission grants report review without granting `platinum.admin` or `platinum.developer`.
- Property: chunk claims, trusted builders, homes, furniture placement/pickup, opt-in public home visits and protection. Claims cannot overlap any part of the configured spawn-village footprint; unknown spawn protection fails closed. Home and public-visit teleport validate that the claim still exists and the arrival space is safe. Public visits default OFF and do not grant build access. Guild-shared build access ends if the property owner leaves that guild.

**Focused tests added (not executed):** `GuildProgressionTest`, `ChallengePeriodsTest`, and a moderator capability separation case in `CapabilityServiceTest`. These verify pure progression/period rules and permission separation only; they do not replace a build or Paper acceptance.

**Moderator workflow extension:** the separate `platinum.moderator.warn`, `mute`, `kick`, `tempban` and `reports` permissions now provide a least-privilege staff layer. `/platinum moderate` supports reason-recorded warnings, persistent timed chat mutes (up to 7 days), kicks, Paper profile temporary bans (up to 30 days), and removal of mutes or bans created by this moderation system. Moderators cannot sanction operators, administrators or developers; administrators retain override access. Reports, recent staff actions and warn/mute/kick/tempban selection are available in Nether Star Community pages. Moderators select a target and action in the GUI, then enter the reason privately in chat; `/platinum moderate` remains a staff shortcut. Granting `platinum.moderator` assigns the moderator role and its child capabilities; individual nodes can also be assigned separately. Staff permissions are assigned by the server permission system; Platinum does not auto-promote players.

**Remaining Batch 6 scope at this earlier checkpoint:** the guild bank and GUI acceptance were still open. Title unlocks/selections and cosmetic ownership were implemented in the later completion commits. The guild bank remains deliberately deferred until a durable atomic two-account transfer and recovery tests exist.


## Batch 6 source completion — 2026-11-10

Batch 6's scoped player journey, spawn village, quests, achievements, community and property source implementation is complete. The branch now also includes achievement title unlocks, persistent title selection/clearing, chat display application on join, and cosmetic collection entitlements persisted as canonical owned-content IDs. The Nether Star menu exposes the title collection and server-authoritative selection.

The spawn-village editor, property claims/protection/homes/furniture, quests/challenges, community/guilds, mailbox/reports and moderator workflows are implemented in source. This is not a claim of build, runtime or feature verification.

**Explicit safety deferrals:**
- Guild bank is moved to the economy transaction extension. The current provider commits one account mutation per transaction; a chained debit/credit is not an atomic transfer and could strand funds after a crash. Do not expose it until a single durable two-account journal transaction and recovery tests exist.
- Cosmetic entitlements are saved, but resource-pack visual rendering/equipping moves to the presentation batch.
- End-to-end property, spawn editor, community and title GUI acceptance moves to Batch 8 staging verification.

See [Batch 6 Completion](BATCH_6_COMPLETION.md) for the full implementation inventory, evidence labels and acceptance checklist.

**Batch 6 handoff (superseded):** Batch 7 has since been source-completed; see the Batch 7 completion entry below. Build/test execution, Paper runtime acceptance, JAR creation, merge/release and MineKeep changes remain separate and are not authorised by Batch 6 completion.


## Batch 7 source completion — 2026-11-10

**Status: first playable world/adventure vertical slice complete; verification pending.**

Implemented on `feature/standalone-core`:
- Native Adventure module: hostile creature bestiary, first-discovery tracking, biome exploration, registered vanilla tameable companions with owner checks, configurable companion cap and sneak-interact sit/follow control.
- Rotating Wildlife Survey activity with bounded target catalogue, duration/interval/goal clamps, profile-backed per-player progress and save-before-reward completion.
- Native Vehicle module: profile-owned starter minecart, rail-only deployment, clear-space check, persistent owner marker, owner-only entry/damage/destruction and duplicate prevention across loaded worlds.
- Marker-based racing: gold start → emerald checkpoint → diamond finish, persistent completion/best-time counters and save-before-XP reward. Pure checkpoint-order rules have three focused tests committed.
- Nether Star Adventure & Bestiary page, Garage action and Admin & Developer Adventure/Vehicle toggles.
- All Batch 7 feature switches default OFF. No world blocks are generated or changed.

**Explicit future expansion:** authored custom creature models/spawn tables, pet storage/recall/loyalty/abilities, full habitat ecology/migration/seasons, invasions/meteor/world-boss director, custom free-driving vehicles/physics/fuel/repair/upgrades, course editor and race leaderboards remain in the master feature-gap register. Current vehicle is a rail-bound minecart, not a car.

See [Batch 7 World & Adventure](BATCH_7_WORLD_ADVENTURE.md) for implementation inventory, boundaries and staging acceptance.

**Verification remains outstanding:** clean Gradle build, full tests, disposable Paper 26.1.2 boot, Java/Bedrock acceptance and a verified JAR. No merge, release, production config change or MineKeep deployment was made.

**Historical checkpoint:** Batch 8 was next at this earlier Batch 7 checkpoint and is now source-complete. Current handover: Batch 11 source-complete; Batch 12 is next. Keep release and live-server operations separate and Owner-approved.


## Batch 8 source completion — 2026-11-10

**Status: source hardening and release-preparation documentation complete; verification remains open.**

- Legacy mechanics startup now runs as an isolated bootstrap stage; its failure is recorded without suppressing the native module registry or later startup stages.
- Native reward-ledger construction is independently guarded and diagnosed so unrelated modules can continue if it fails.
- Reviewed module wiring, feature defaults, menu/permission safety boundaries, profile/economy recovery notes, pack tooling and the private build workflow.
- Added [Batch 8 Completion](BATCH_8_COMPLETION.md) with the integration audit, cross-platform boundaries, backup/restore procedure, private candidate acceptance gates and explicit deferrals.
- Updated the master roadmap and release-readiness handover to reflect Batch 7 and Batch 8.

**Not claimed:** successful clean build/test, verified JAR/checksum, Paper runtime acceptance, Java/Bedrock device acceptance, or automated whole-server backup orchestration. The workflow is prepared to retain evidence when a runner executes successfully; a runner setup failure with no job steps is skipped as infrastructure noise, not treated as a code result.

**Release status remains NOT READY.** No merge, release, public publication, production config change, player-data migration or MineKeep deployment was performed or authorised.


## Branch consolidation checkpoint — 2026-11-12

**Active branch:** `master`

**Source-only commits in this checkpoint:**
- `00a3cf2c98442acaed77e65226c188a2cfba26b3` — main Platinum menu now opens as a 54-slot double-chest inventory.
- `9161a474ea4e105de3620878ff4acb411c02beb5` — thirst and stamina are fixed HUD rows above the rotating PLAYER/SURVIVAL panel.
- `1f484c6d167fd0d052ebe1b3977d016ce4eebb38` — branch comparison and selective-recovery findings recorded in UI preservation audit.

**Branch comparison results:** the dual-world legacy architecture line has 160 unique commits / 64 changed files; the compile-fix line has 77 unique commits / 34 changed files; the pre-test snapshot has 48 unique commits / 29 changed files. The cross-platform foundation branch is already an ancestor. No branch was merged wholesale.

**Selective recovery priorities:**
1. Explorer/World Atlas package (43 Java files and 17 focused tests in the legacy architecture comparison), subject to current API/registration/config/permission compatibility review.
2. Legacy Platinum menu parity: old menu routes include VIP Ender Chest, Sell Items and suicide confirmation; actual old DeluxeMenus export is still required to prove the complete list. Existing current routes must be retained.
3. EconomyShopGUI migration: uploaded export has 1,580 product entries, 1,452 sell-enabled, 1,571 buy-enabled, with metadata variants. Do not flatten or overwrite current native catalogue.
4. Dedicated SellGUI deposit workflow with preview, confirm/cancel and restart/disconnect recovery. Current shop's ordinary menu click/drag protection remains intentional until this dedicated page exists.
5. Review old spawn/survival/shop-ledger changes individually; current implementations are newer in several places and must not be overwritten by snapshot files.

**Verification boundary:** no Gradle build, tests, JAR packaging, disposable Paper runtime, MineKeep deployment/install/restart, live configuration change, or player-data migration was performed. The build hold remains active. The 54-slot menu and static HUD changes are committed source but remain unverified until an Owner-approved verification window.


## Continued consolidation — shop migration design — 2026-11-12

- Current native shop source was inspected. `ShopService` supports configured product IDs, categories, material, bundle amount, buy/sell prices, display name and spawner type. Its current sell matcher explicitly skips metadata-bearing stacks, so it cannot safely cover the complete EconomyShopGUI export.
- Current menu click/drag handlers intentionally cancel player-inventory movement for every normal `MenuHolder`. This is correct for browse/navigation pages; a dedicated SellGUI page needs a narrowly scoped exception rather than weakening all menus.
- Current `ShopSaleLedger` protects exact main-inventory slot snapshots for single-product sales. It must not be naively reused for a separate deposit inventory. SellGUI needs durable escrow and cancel/close/disconnect/restart return handling.
- Added `docs/SHOP_CATALOGUE_MIGRATION_AND_SELLGUI_PLAN.md` specifying the 1,580-entry migration, metadata-aware identities, exact decimal prices, buy/sell flags, deterministic reconciliation, escrow states and acceptance tests.
- No EconomyShopGUI entries have been imported into the live native catalogue; no live server configuration or economy values changed.
- Next code slice should be a versioned metadata-aware product identity model and deterministic importer/parser with report-only output. Only after that should the dedicated escrow SellGUI be implemented. This avoids losing the 128 sell-disabled entries, variant distinctions, or source prices.
- Build/test/JAR/Paper/MineKeep verification remains paused.


## Explorer / Atlas recovery checkpoint — 2026-11-12

**Recovered into standalone source:**
- Explorer discovery registry/service/store and record models.
- World Atlas landmark catalogue/listener and reward ledger.
- Personal waypoint store and `/atlas` command.
- Explorer's Scope listener/service.
- Conservative loaded-chunk scanner interfaces, budget/scheduler and deny-all protection adapter.
- Nine focused Explorer/Atlas regression tests.

**Native integration:**
- `ExplorerModule` registered with the first-party module registry.
- `/atlas` bound during command bootstrap.
- `platinum.explorer.atlas` permission added with default player access.
- Safe opt-in config defaults added: landmark discovery disabled; Scope disabled.
- Automatic chunk scanning remains dormant and protection adapter denies all scan access. No forced chunk loads or background discovery scans are enabled.

**Verification:** source has been committed but not compiled or tested. Nine recovered tests are present but unexecuted. Build/test/JAR/Paper/MineKeep hold remains in force.

**Next source consolidation slices:** legacy menu parity and original DeluxeMenus import; then metadata-aware EconomyShopGUI catalogue migration/importer; then dedicated SellGUI escrow/confirmation workflow. Continue comparing old spawn/survival and economy changes without replacing newer current implementations.


## Atlas main-menu integration — 2026-11-12
- Added World Atlas to the main Platinum menu and a read-only player journal page for current-world discoveries and waypoint count.
- Normal menu click/drag protection is unchanged. The Atlas page is navigation-only.
- Build and runtime acceptance remain pending Owner approval.


## Metadata-aware shop product source slice — 2026-11-12
**Implemented in `ShopService.java`:**
- Optional serialized Bukkit ItemStack template for metadata-bearing variants.
- Product buy/sell enable flags and per-product permission.
- Template material/amount validation at catalogue load.
- Sell matching now checks item similarity against the product template rather than base material alone.
- Existing plain vanilla catalogue behaviour and old ShopProduct constructor shape are retained.

**Not complete:** no EconomyShopGUI ZIP importer/report, no migration of the 1,580 legacy entries, no SellGUI deposit escrow. Metadata round-trip is not verified until the supported Paper version's serialization is tested. Build and tests remain on hold.


## Legacy VIP perk recovery — 2026-11-12
- Restored the permission-gated VIP Ender Chest menu destination from the legacy menu branch.
- Added the `core.vip.ender-chest.enabled` config switch; default enabled, still requires `platinum.vip`.
- Did not restore the legacy suicide action. Existing server shop selling remains catalogue-based; SellGUI drag/drop remains outstanding.


## Additional legacy menu parity — 2026-11-12
- Restored the VIP Ender Chest shortcut (requires `platinum.vip`, plus `core.vip.ender-chest.enabled`).
- Confirmed the current HUD/display settings shortcut already existed; avoided adding a duplicate.
- Restored Jobs & Professions at its own main-menu slot with module/profile checks.
- Kept the old suicide-confirmation action out of the current menu.
- Dedicated SellGUI drag/drop remains outstanding; current catalogue selling is still bundle-based.

> **Profile/reward/property persistence follow-up (2026-11-12):** Added parent-directory path validation to profile load/save/delete and reward ledger load/persist; property storage now has a 16 MiB bound and parent/temp/backup checks. Profile primary backup rotation now checks the no-follow safe-file helper instead of following a symlink when deciding whether to rotate the current file. Added tests for profile symlink-primary recovery without reading/rotating its target, profile/reward/property symlinked parents and oversized property recovery. Commits: `54c5afb`, `7f09710`, `a176bde`, `0a72ac6`, `a9e5e81`, `13f5399`, `90503b3`, `96dfae5`, `4e2e34a`. Source-only/unverified.


> **V2-01 Part 8 feature evidence audit (2026-11-12):** Added [Part 8 — Feature Evidence and Acceptance Baselines](PLATINUMBRIDGE_V2_01_SOURCE_AUDIT_PART_8_FEATURE_EVIDENCE_2026-11-12.md). Concrete source and authored test paths were checked for character builds, skills, professions, item identity, mob profiles, survival, quests/dialogue, dungeon waves, Atlas bookmarks and spawn-village editing. Key distinction: progression engines exist, but the full gameplay catalogue and player journeys are not yet complete; current Crypt/Arena activities are wave challenges, not isolated instances. No code changes, build/tests, runtime, merge, deployment or MineKeep changes. Continue V2-01 on this same branch.


> **V2-01 Part 9 consolidated remaining audit (2026-11-12):** Added [Part 9 — Consolidated Remaining Source Audit](PLATINUMBRIDGE_V2_01_SOURCE_AUDIT_PART_9_CONSOLIDATED_REMAINING_AUDIT_2026-11-12.md). This brings together module lifecycle/resource ownership, dependency graph risks, command/menu/capability routing, persistence and cross-store recovery, world ownership, Java/Bedrock and adapter limits, and stale-document reconciliation. Static audit findings are consolidated; no builds/tests/runtime/deployments/merges/MineKeep actions were performed. V2-01 must not be called release-verified. Next step, when authorised, is disposable staging verification.


## Owner-facing Phase 2 started — Character Progression and RPG (2026-11-12)

The Owner approved starting Phase 2 from the new 12-phase roadmap. This owner-facing Phase 2 is Character Progression and RPG. It maps to the detailed technical V2 plan's V2-08 work package; preserve the existing technical batch numbering rather than renumbering historical V2 phases.

Added [Phase 2 — Character Progression and RPG Source Audit](PLATINUMBRIDGE_PHASE_2_CHARACTER_PROGRESSION_RPG_AUDIT_2026-11-12.md). The initial read-only pass inspected overall XP/levels, independent skills, the fixed six-node character build, three specialisations, derived attributes, prestige, ability unlocks, gameplay award hooks, profile persistence, commands/menus, leaderboards and adjacent profession progression.

Initial findings include overlapping skill-XP award paths between progression gameplay and professions; configurable skill catalogues can disagree with fixed award hooks; progression reward paths rely on a global reward manager that can be unavailable; the build tree and specialisations are hard-coded; prestige is not a repeatable player journey; XP-cap policy and derived-stat consumers need decisions/tracing.

**Phase 2 status:** started; initial source inventory/gap identification complete. Current estimate 15%. Detailed reward-source mapping, attribute/class/build design, prestige policy and feature acceptance criteria remain open. No source code, build, tests, Paper/Bedrock runtime, merge, deployment, MineKeep or live data changes were performed. Continue documentation/source inspection only until a separate implementation or verification approval.


> **Phase 2 follow-up source pass (2026-11-12):** Extended the RPG audit to quest rewards, daily/weekly/monthly challenges, Event Director participation rewards, boss contribution calculations and staff XP adjustments. Quest/challenge/event XP uses `ProfileRewardTransaction`; movement and hostile-mob progression rewards use `RewardTransactionLedger`; staff adjustments use direct save-and-rollback logic. Boss contribution calculation is present, but complete runtime reward wiring was not established. Updated Phase 2 estimate to 20%. No code, build, test, runtime or live-server changes.


> **Phase 2 follow-up — derived stats and test-source coverage (2026-11-12):** Traced the six derived attributes into selected combat, survival, profession, ability, forge and HUD sources. No runtime consumer was found in those inspected paths; the character-build menu displays the values. A shared stat-provider and explicit gameplay-consumer design is required before these bonuses can be considered functional. Existing unit-test sources cover progression curves, skill curves, build arithmetic/respec/prestige, professions, leaderboards and reward transactions, but were not executed. Default profession catalogue has 12 entries while the fixed leaderboard profession list has 11, omitting at least one profession. Phase 2 estimate updated to 25%. Repository-wide consumer search and remaining design work stay open.


> **Phase 2 follow-up — classes, skill definitions and caps (2026-11-12):** No dedicated class/subclass/multiclass service or authoring catalogue was found in the inspected source inventory. The generic content registry has no CLASS or SKILL_TREE kind and is not yet a class framework. Skills currently load a configurable ID list with one shared curve, not rich per-skill definitions. Overall and skill levels cap, but cumulative XP may continue increasing; prestige is a one-time maximum-level milestone rather than a repeatable cycle. These policies are added to the Phase 2 design backlog. Estimate remains 25%.


> **Phase 2 follow-up — reward-source and anti-farming audit (2026-11-12):** Extended the source trace across Native Skills, Professions, QuestService, Event Director and boss rewards. Confirmed same-action skill-XP overlaps for mining, farming, foraging, fishing, fighting and enchanting because ProfessionModule awards linked skill XP on actions already handled by ProgressionGameplayModule. Confirmed the profession Hunter path does not apply the general hostile-mob spawner exclusion, and the profession block-break path does not consult the Native Skills placed-block tracker. Custom bosses that are Bukkit Monsters can stack general kill, Hunter-linked Fighting and boss-contribution Fighting rewards; vanilla bosses use the separate contribution route. Quest/challenge XP, Guild XP, achievements and Event Director claims were separated as distinct reward layers. Added a reward ownership matrix and a shared reward-source registry requirement to the Phase 2 audit. Phase 2 estimate updated to 30%. Documentation/source inspection only; no code, build, tests, runtime, merge, deployment or MineKeep changes.


> **Phase 2 follow-up — XP currency boundaries and attribute consumers (2026-11-12):** Vehicle race completion grants vanilla Minecraft XP via Bukkit `Player.giveExp` (default 25; configurable 1–250), while Forge upgrade costs consume Platinum XP. These currencies must be labelled separately; do not silently convert the race reward. Additional bounded consumer inspection found Combat uses weapon/armour/elemental modifiers, Survival maintains a separate 0–100 stamina pool, Movement abilities check independent Agility skill level and charge that separate stamina pool, and no CharacterBuildService-derived health, stamina, damage, defence, mining-speed or gathering-yield consumer was found in the inspected paths. Phase 2 estimate updated to 32%. Source inspection and documentation only; no code, build, tests, runtime, merge, deployment or MineKeep changes.


> **Phase 2 follow-up — dungeon reward audit (2026-11-12):** Dungeon clear awards 50 Platinum XP per online participant through `ProfileRewardTransaction` using a unique run claim key; accepted Dungeon Delver quest completion adds a separate 150 Platinum XP reward. Dungeon mobs are Monsters and can also receive ordinary kill XP plus Hunter-linked Fighting rewards. Found an offline participant gap: participants offline at final completion are skipped with no pending reward or join-time recovery path. The 50 XP transaction and quest progress are separate commits, so quest-progress save failure can leave the direct XP reward committed without the quest progress. Phase 2 estimate updated to 34%. Source inspection/documentation only; no code, build, tests, runtime, merge, deployment or MineKeep changes.


> **Phase 2 follow-up — additional reward destinations and leaderboard scope (2026-11-12):** Continued source inspection found distinct Guild XP, companion XP, Atlas points and two vanilla Minecraft XP reward paths. Quest completion grants Platinum XP/achievement progress and separately attempts +10 Guild XP; challenge completion separately attempts +5 Guild XP. Guild daily/weekly challenges award 100/250 Guild XP. Nearby active companion progression awards default 5 companion XP per qualifying monster kill to the nearest eligible companion, stored on its profile content instance. Atlas landmark discovery grants default 1 durable Atlas point through a separate world/profile/player/discovery ledger, explicitly separate from global currency and shared character XP. Vehicle races (default 25) and Wildlife Survey completion (default 50) award vanilla Minecraft XP through Player.giveExp after their progress/stat save, leaving a potential crash gap before delivery; messages currently say only XP. Leaderboards are live-session only, honour profile opt-out, and hard-code catalogues (profession list omits enchanting). Phase 2 estimate remains 34% pending remaining reward call-site closure and design work. Source inspection/documentation only; no code, build, tests, runtime, merge, deployment or MineKeep changes.


> **Phase 2 follow-up — shared reward-provider pipeline (2026-11-12):** Inspected the legacy RewardProvider/RewardsManager path and confirmed it shares the durable RewardTransactionLedger used by native movement/hostile-mob progression and boss reward transactions. Stable transaction IDs are at-most-once: STARTED/FAILED entries are not auto-replayed, and partial provider success requires operator reconciliation. The legacy compatibility overload creates a random transaction ID per call and therefore does not protect retrying callers. RewardsManager computes a generic 10.0 base value with step-count multipliers and passes it to providers; it is not inherently Platinum XP. Platinum.java constructs the manager, but no first-party provider registration was found in the inspected bootstrap; external registration remains unverified. LevelAPI and SkillsAPI are read-only. No implementation/build/test/runtime/deployment work.


> **Phase 2 follow-up — quest objective and commerce source audit (2026-11-12):** Traced native QuestService objective listeners: wood/log breaks, Monster kills, fishing catches, ore breaks, crafting events, first-time biome discoveries, Villager interactions, bed sleep, brushing suspicious blocks, buried-treasure chest discovery; plus dungeon, event participation and mailbox message-send adapters. A single activity can advance accepted quest + matching rotating challenge + matching Guild challenge. New anti-farm gaps: QuestService monster objective has no spawner exclusion; wood objective has no placed-block provenance check, so corresponding Guild challenges inherit those gaps. AdventureModule and QuestService separately record biome discoveries. Merchant profession receives default 1 XP after successful player shop buys and sells; Auto-Sell Chest, player marketplace settlement and Guild Bank transfers do not call that callback in inspected paths. Property/social actions award first-time achievements (+10 achievement points and cosmetic), not Platinum XP. Phase 2 estimate 36%; source/docs only, no code/build/test/runtime/deployment.


> **Phase 2 follow-up — progression UI and catalogue audit (2026-11-12):** Current menus show overall Platinum XP/level, individual skill progress, character build/derived values, professions/active job and live-session leaderboards, but no unified reward history/activity timeline or pending-reward inbox was found in the inspected progression UI. Handbook incorrectly says completed quests award vanilla XP; QuestService actually grants Platinum XP. Profession menu has 11 slots for a 12-profession default catalogue and therefore hides the final sorted entry (Miner); leaderboard hard-coded profession totals separately omit Enchanting. Future screens and rankings should derive from active catalogues and include transparent reward history/source labels. Phase 2 estimate 37%; documentation/source inspection only.

> **HUD/navigation follow-up — 2026-11-12:** AtlasCommand already supports `/atlas waypoint add|list|remove|compass`; the compass action directly calls `Player.setCompassTarget` with the caller's saved waypoint. Atlas waypoints are private and scoped to player + world + world profile, with bounded durable storage (25 per player/scope). Configured Atlas landmarks currently trigger proximity discovery and Atlas points but the inspected listener does not expose landmark compass selection. No central navigation-target coordinator or restore/stop flow exists in this Atlas path. Separate player-finding compass behaviour has not yet been located; full source search remains open. HUD spec now proposes a display-only Platinum XP bar overlay that must never mutate real vanilla XP, plus explicit navigation ownership and Java/Bedrock acceptance tests. Phase 2 RPG estimate remains 37%; this is an additional HUD/navigation specification update, not Phase 2 implementation. Source/docs only; no build/test/runtime/server changes.


> **Autonomous batch workflow adopted (2026-11-12):** The Owner asked to stop requiring a separate “continue” prompt after every small task. Follow [Autonomous Batch Workflow and Master Checkpoint](PLATINUMBRIDGE_AUTONOMOUS_BATCH_WORKFLOW_AND_CHECKPOINT_2026-11-12.md): progress through dependency-ready source-audit/planning batches consecutively, group routine documentation updates, and checkpoint at meaningful gates. V2-00 is complete; V2-01 has consolidated parts 1–9 but remains distinct from runtime/release verification. Owner-facing RPG Phase 2 remains 37%. Exact resume point: complete the repository-wide player-finding compass trace and verify pinned Paper display-only XP-bar API; then continue remaining V2-01 audit gaps. No source implementation, builds, tests, merges, releases, deployments or MineKeep changes are authorised.


> **Build work started — V2-02A (2026-11-12):** Added the shared `FeatureRegistry` foundation and integrated feature declarations/resolution into `PlatinumModule`, `ModuleRegistry` and `ModuleContext`. It resolves owner-module state, config defaults/overrides, feature dependencies, missing dependencies and cycles; exposes immutable snapshots and a feature-gated listener registration helper. Added focused JUnit coverage. Existing gameplay modules have not yet migrated their nested config switches, so no existing feature behaviour/configuration has been changed. CI compile/test/JAR verification is pending. The Owner explicitly authorised source implementation and build verification on this active branch; no merge, release, paid service or MineKeep/live-server change is authorised. Next: V2-02B representative feature migration and disabled-resource checks, then V2-02C; proceed toward V2-05 (technical Phase 2, player identity/profile/onboarding) as the session target. 5 Sleeves remains excluded.


> **V2-02B — representative feature migration (2026-11-12):** HUD now declares `hud.core`, sidebar, nameplates, player health, mob tracker, boss bars and action bars through FeatureRegistry. The global HUD-off state skips its shared listener and refresh task; individual channels respect resolved feature state plus existing per-player preferences. Explorer now declares Atlas landmark discovery and Explorer Scope with their existing opt-in config defaults; their dedicated listeners use `registerFeatureListener` and are not registered when disabled. No config paths/defaults, world ownership, compass tracking, XP display, reward, economy or player-data behaviour was changed. Added declaration tests. Full CI compile/test/JAR verification remains pending because the first workflow attempts failed before a runner began; retry status is being checked. Next: V2-02C readiness/diagnostics and dependency impact, then V2-03/04 toward V2-05. 


> **V2-02C1 — module readiness and dependency impact (2026-11-12):** ModuleRegistry now retains the startup dependency graph and exposes required/dependent module queries. The existing capability-protected `/platinum modules` report now includes feature readiness; `/platinum modules <module-id>` gives a read-only dependency impact view and lists owned features/reasons. Added focused dependency-query tests. This is not a hot-reload or module-toggle command. Full CI verification remains blocked because GitHub Actions jobs are failing before runner steps start; local JDK21 smoke checks do not replace the Java25/Paper project build. Next: V2-02C2 readiness/health and profile foundations, then V2-03/04 toward V2-05.


> **Phase 1 V2-02 source implementation complete (2026-11-12):** V2-02A FeatureRegistry, V2-02B HUD/Atlas feature migration and V2-02C1 read-only module/feature readiness plus dependency-impact diagnostics are committed. Server-mode presets/first-run setup have been moved to V2-07A to keep V2-02 focused on module architecture. Full Java25/Paper CI remains unverified because Actions jobs fail before runner steps begin.
>
> **Phase 1 V2-03A — canonical identity contract (2026-11-12):** Added typed IdentityKey for player, content definition, item, content instance, world, server and server-scoped player identities. Added adapters to PlayerProfile, ContentInstance, ItemIdentityService and WorldProfileContext. Existing persisted UUIDs, PDC keys, ContentIds, world assignments and legacy mappings are unchanged. Added unit tests and a limited local JDK21 smoke compile/run; full Java25/Paper CI remains pending. Current model still has one player profile/character per UUID and no complete cross-server identity provider. Next: V2-03B schema/migration contracts, then V2-03C transaction/idempotency contracts.


> **Phase 1 V2-03B — schema migration contract (2026-11-12):** Added `SchemaMigration` and `YamlSchemaMigrationChain` with sequential N-to-N+1 migration steps, strict version validation, immutable result reporting and in-memory-only transforms. Tests cover sequencing, no-op current schema, future/negative/malformed versions, missing/duplicate/non-sequential steps and failure handling. Existing PlayerProfile schema6 compatibility, economy journal record versions and Atlas/community/property/shop/marketplace persistence formats are deliberately unchanged. Full Java25/Paper CI remains blocked before runner startup. Next: V2-03C transaction/idempotency contract and cross-store recovery audit.


> **Phase 1 V2-03C1 — typed transaction IDs (2026-11-12):** Added namespaced `TransactionId` with random and deterministic constructors, stable parsing, a maximum serialized length compatible with existing ledgers, and profile-safe claim keys. Added typed overloads to RewardTransactionLedger, EconomyJournal and ProfileRewardTransaction while retaining all String APIs. Tests cover deterministic retry IDs, namespace separation, typed ledger/journal/profile paths and invalid IDs. Existing stored IDs were not rewritten. Limited JDK21 smoke compile/run passed; full Java25/Paper CI remains blocked before runner steps. Next: V2-03C2 cross-store recovery and crash-boundary audit.


> **Phase 1 V2-03C2 — cross-store recovery audit (2026-11-12):** Inspected Marketplace settlement and parcel delivery, Shop purchase/sale, PlayerTrade escrow, Guild Bank transfers, Forge upgrades, Property claims/furniture and profile reward commits. Existing systems already use several good intent-before-effect and recovery patterns. Main gaps are short-window Guild Bank operation IDs, typed IDs not yet adopted across major call sites, lack of fault-injection coverage, and Forge compensation/refund state not being a durable first-class workflow. No persisted formats changed. Next: V2-03C3 typed ID adoption, then V2-03C4 crash-point tests.


> **Phase 1 V2-03C3 — typed transaction IDs at safe call sites (2026-11-12):** Added typed EconomyService overloads for deposit, withdraw, transfer and transaction lookup. Adopted TransactionId at Shop purchase and Forge debit while preserving exact existing serialized IDs `shop:<uuid>` and `forge:<uuid>`. Added wire-format regression coverage. Marketplace settlement, Shop sale and Guild Bank were deliberately left on existing String IDs because their current wire formats/semantics are not directly representable without changing persisted keys. Full Java25/Paper CI pending. Next: V2-03C4 crash/fault-injection recovery tests.


> **Phase 1 V2-03C4 — recovery test coverage (2026-11-12):** Added ShopTransactionRecoveryTest covering purchase PREPARED/PAID/DELIVERED and sale PREPARED/APPLIED/COMPLETE state across independent ledger instances, exact transaction IDs and inventory snapshots, and invalid transition rejection. Existing MarketplaceLedgerTest already covers durable settlement reservations, parcel receipts, concurrency and backup recovery. Tests are authored but not yet executed; full service-level crash injection for economy/inventory/PDC boundaries, Trade and Forge remains open.


> **V2-03 phase exit (2026-11-12):** Shared identity, schema migration and transaction primitives are in place; typed IDs are adopted at safe Shop purchase and Forge debit call sites; Marketplace/Shop/Trade/Guild Bank/Forge/Property recovery boundaries are documented; Shop ledger recovery tests have been authored. Decision: do not add a global transaction coordinator because Bukkit inventory, economy providers, profile storage and domain ledgers cannot be made one atomic store. Preserve store-specific recovery and receipts. Full Java25/Paper26.1.2 verification and service-level fault injection remain open. Next phase batch: V2-04 shared permissions, events, API and configuration.


> **Phase 1 V2-04A — platform contract audit (2026-11-12):** Existing module lifecycle, FeatureRegistry, ModuleContext resource cleanup, CapabilityService, command gates, GuardedEventRegistrar, Bukkit event registration, public API and config validation were inspected. Strong foundations exist in module/feature lifecycle and guarded listener registration. Gaps: authorization remains mixed between capabilities and direct permission/role checks; no versioned root API; no dedicated public custom domain events; ConfigSchema covers typed primitive values but not every service-specific string/list/enum; reload has no general module prepare/rollback lifecycle. Recommended V2-04B–F batches are recorded in the platform audit. No code changes in this audit.


> **Phase 1 V2-04B — capability catalogue and authorization boundaries (2026-11-12):** Added 13 domain-specific admin capability IDs, mapped to the existing `platinum.admin` permission so no server grants/defaults change. Staff commands now request specific IDs for survival supplies, events, economy, marketplace, shop, skills, progression, abilities and plugin inventory. Confirmed service-level gates in Community moderation, SpawnVillage editing, DeveloperSettings and AbilityService; Atlas retains its player permission. Added role-separation regression tests. Source implemented; CI pending. Next: V2-04C versioned read-only PlatinumApi.


> **Phase 1 V2-04C — versioned public API (2026-11-12):** Added public `com.platinum.api.PlatinumApi` v1.0 and an internal read-only implementation registered through Bukkit ServicesManager after module startup and unregistered during shutdown. Exposes immutable module/feature snapshots, feature-enabled checks, current capability checks and progression snapshots (self or admin-authorised inspection only; loaded profile only; server-thread enforced; no profile I/O). Added contract tests and integration documentation. Existing RewardProvider, LevelAPI and SkillsAPI remain intact. Source implemented; automated verification pending. Next: V2-04D Bukkit custom domain events.


> **Phase 1 V2-04D — Bukkit domain events (2026-11-12):** Added four stable public Bukkit events: cancellable `PlatinumAbilityPreActivateEvent`, post-success `PlatinumAbilityActivatedEvent`, post-commit `PlatinumQuestCompletedEvent` and post-commit `PlatinumChallengeCompletedEvent`. Ability eligibility is rechecked after pre-event listeners run. Quest/challenge events fire only after the existing reward transaction commits; they cannot cancel or roll back completed rewards. Added MockBukkit contract tests. Existing Bukkit event bus retained; no second event system. Source implemented; automated verification pending. Next: V2-04E typed config/reload contracts.


> **Phase 1 V2-04E — typed config and safe reload policy (2026-11-12):** Exposed immutable ConfigSchema definitions (type, bounds, fallback and reload policy). All current settings and unknown extension keys default to restart-required until an owning service has a safe reload contract. Added read-only file-vs-active change-impact preview; generic reload now refuses changed candidates instead of partially replacing Bukkit config while services retain constructor-time settings. Admin preview reports changed paths and restart requirement. Shop reload reports the same safe refusal. Added config metadata and change-impact contract tests. Source implemented; automated verification pending. Next: V2-04F public extension guide and acceptance coverage.


> **Phase 1 V2-04F — extension developer guide and sample (2026-11-12):** Added a standalone Java 25/Paper 26.1.2 example plugin demonstrating ServicesManager discovery, API major-version checking, module status reads, cancellable ability pre-activation and post-success/quest events. Added the public extension developer guide. Added the missing MockBukkit test dependency to Maven so it matches Gradle's test classpath; no runtime dependency was added. Source/docs implemented; automated verification pending. V2-04E dependency-policy consolidation remains partial: legacy path-based FeatureTogglePolicy and module-ID FeatureRegistry remain distinct pending a compatibility-safe migration. Next: V2-04 acceptance review and then V2-05 first player journey batch.


> **V2-05A — Player identity/profile/onboarding audit (2026-11-12):** Completed source baseline for identity, profile model, YAML schema 6 persistence/recovery, session loading/autosave and existing profile menu. Confirmed one UUID-backed profile per player; no multi-character slots. Identified missing lifecycle timestamps, onboarding state and general preferences/privacy contract. Added strict rule: storage failure must never be mistaken for first join or trigger starter rewards. No source/runtime changes. Next: V2-05B profile lifecycle metadata with backward-compatible schema migration and explicit load outcome.


> **V2-05B — Profile lifecycle metadata (2026-11-12):** Source implemented: schema 7 adds created/first-join/last-join/last-seen timestamps; schemas 0–6 default these to zero. Added explicit load origins NEW/PRIMARY/BACKUP/ALREADY_LOADED while retaining the old load API. Profile join/leave records timestamps and persists them. Storage errors remain exceptions and cannot become first-join events. Added source tests for origin classification, timestamp round-trip and legacy schema defaults. Verification pending; no build/test or live server run. Next: V2-05C versioned idempotent onboarding progress, with rewards explicitly excluded until separately designed.


> **V2-05C — Versioned onboarding progress (2026-11-12):** Profile schema 8 adds onboarding contract version and a bounded map of completed step IDs to timestamps. New profiles start at version 1; legacy profiles default to version 0 with no invented completions. Completion is idempotent (first timestamp retained), step IDs are validated and capped, and the exposed map is immutable. No automatic rewards or player-facing flow yet. Tests added; verification pending.


> **V2-05D — Privacy preference storage (2026-11-12):** Profile schema 9 adds PRIVATE/PUBLIC profile visibility, show-online-status and show-progression preferences. New and legacy profiles default to PRIVATE with status/progression hidden. Invalid visibility strings fail closed to PRIVATE. Existing leaderboard-hidden counter is untouched and separately tested. These preferences are persisted only; no public profile display route is enabled until read paths enforce the policy. Tests added; verification pending.


> **V2-05E — First-join and recovery welcome flow (2026-11-12):** Profile session startup and join now share one load path. Only a confirmed NEW result shows the first-time welcome and /platinum route; backup recovery gets a separate one-time notice. Both notices are recorded as idempotent onboarding steps. Load failure explicitly says no new profile or starter rewards were created. No forced menu opening, inventory changes or reward grants. Source/tests implemented; verification pending.


> **V2-05F — Player-facing privacy controls and batch acceptance (2026-11-12):** Added a Profile & Privacy Settings page reachable from the existing profile screen. Players can explicitly switch PRIVATE/PUBLIC, online-status visibility and progression visibility; changes are saved immediately and reverted in memory if persistence fails. The settings clearly state that these flags govern future public profile surfaces; no public viewer exists yet. V2-05 implementation sub-batches A–F are source/documentation complete; automated verification and Java/Bedrock runtime acceptance remain open.

> **Verification note (2026-11-12):** Push-triggered Actions runs for the V2-05 commits are failing very early. Latest run ID `43300688258` had no exposed step summaries or downloadable job log. Cause is unclassified; do not assume a Java compile failure or a green build. Manual Gradle build/test remains pending explicit approval.


> **V2-06A — Menu route and HUD ownership audit (2026-11-12):** Static inspection found 61 menu pages; the six category pages are grouped through one explicit dispatcher branch, so all enum pages are covered. Updated the route matrix count. HUD display ownership is currently split between HudModule (scoreboard/nameplates, its own boss-bar and action-bar claims) and UIService (action-bar/title and owner-priority boss-bar arbitration). This is a concrete consolidation risk: two coordinators can compete for the same client channels. The audit documents the source paths, existing player toggles, conservative scoreboard attachment, missing shared channel contracts and next design steps. No source changes or runtime verification.


> **CI status refresh (2026-11-12 20:48 UTC):** Workflow run `43301599675` failed on both attempts (the original run and one retry) within roughly 2–3 seconds of start. GitHub exposes no step summaries or job logs for either attempt, so the failure remains unclassified; it is not evidence of a Java compilation or test failure. Do not repeatedly rerun the same job. V2-05 remains source-implemented but unverified. The next meaningful verification route is a manual Gradle `clean test build` in an available Java 25 environment, with output captured, after approval.


> **V2-06B — Shared UI channel contract and caller map (2026-11-12):** Added `docs/PLATINUMBRIDGE_V2_06_BATCH_B_SHARED_UI_CONTRACT_AND_CALLER_MAP_2026-11-12.md`. Source inspection confirms duplicate transient display ownership: UIService owns action-bar/title entries and an owner-priority boss-bar queue; HudModule owns a separate action-bar claim map and independent owner-keyed boss bars. Confirmed caller paths include MovementAbilityModule, MobBehaviourModule, SurvivalModule, MobProfileModule, BossPhaseListener and AerialTraversalModule; UIModule is the UIService lifecycle owner. QuestService inspected paths use chat messages. The caller map is explicitly partial pending a repository-wide direct-call scan. Defined owner-scoped ACTION_BAR/TITLE/BOSS_BAR contract, lifecycle and priority requirements, persistent scoreboard separation, and a proposed (not approved) interface preset model. No Java/config/player-data/live-server changes. Next: V2-06C complete call-site scan and begin reversible coordinator migration with tests.


> **V2-06C1 — Owner-scoped transient UI coordinator (2026-11-12):** Source implemented on the active branch. Added pure `UIRequestRules` selection logic and four focused tests (priority, equal-priority recency, expiry and deterministic tie-break). `UIService` now stores owner-scoped ACTION_BAR and TITLE requests, renders the highest-priority live request, supports per-player and cross-viewer owner cancellation, bounds transient owners per channel and caps leases at 12,000 ticks. Existing `actionBar`/`title` methods remain compatibility wrappers. Existing boss-bar arbitration is retained and now observes the HUD feature gate. Added the independent `hud.titles` feature gate and updated HUD feature tests. `HudModule` action-bar and boss-bar compatibility methods now delegate to UIService; its duplicate transient maps were removed. HUD, mob profiles, mob behaviour, survival, combat and aerial traversal declare their UI dependencies where needed. Migrated known direct feedback paths in MovementAbilityModule, MobBehaviourModule, SurvivalModule, MobProfileModule, BossPhaseListener, AerialTraversalModule and TeleportCountdownService. This is not yet the complete repository-wide caller migration; the remaining direct-display scan is still required. No scoreboard/nameplate ownership was changed. No manual Gradle build, test run or Paper runtime test has been completed.

> **CI blocker (2026-11-12 21:12 UTC):** Push-triggered workflow run `43307988921` failed after approximately two seconds. Its job has `runner_id: 0`, an empty `steps` array and no runner name, matching the earlier infrastructure failures. The workflow did not reach a compile/test step; this is not evidence of a Java source failure or a passing build. Do not repeatedly rerun identical push workflows. Manual build/test remains pending an available Java 25 environment.


## V2-06C2 — shared UI coordinator hardening (in progress)

- Replaced transient action-bar/title owner maps with a small owner-indexed registry that supports owner replacement, isolated cancellation, bounded capacity, expiry and deterministic selection.
- Added focused registry tests for owner replacement, owner-only cleanup, capacity limits and expiry fallback. Existing priority/recency/tie-break tests remain.
- Hardened cleanup so quit/plugin shutdown clears only transient channels that Platinum actually has registered for that player; it no longer sends unconditional empty action-bar/title packets for unrelated channels.
- Centralised per-channel feature/config checks and ensured disabled feature gates clear active action-bar/title/boss-bar requests during the coordinator's expiry pass.
- Added the same bounded owner limit to boss-bar requests.
- Repository-wide caller inventory is still in progress; the confirmed callers inspected so far include UIService, HudModule, MovementAbilityModule, AerialTraversalModule, MobBehaviourModule, MobProfileModule, SurvivalModule, BossPhaseListener and TeleportCountdownService.
- Verification: tests authored but not run; no Java 25 build or Paper/Java/Bedrock runtime acceptance yet. No MineKeep changes, merge or release.
- Next: complete the remaining Java-source display-call scan, migrate any remaining Platinum-owned direct transient calls, then run tests/build when a Java 25 runner is available.


## V2-06C2 continuation — complete main-source scan and registry edge case (2026-11-12)

- Completed a line-level scan of all **262 Java files under src/main/java** on the active branch for direct transient display APIs and related coordinator calls.
- No additional Platinum-owned raw action-bar/title/boss-bar send sites were found outside the existing UIService coordinator and the migrated wrapper/delegation paths. The remaining matches are expected calls through UIService/HudModule ownership methods, not separate raw display implementations. Ordinary chat sendMessage feedback is intentionally outside this transient-channel migration.
- The scan also reconfirmed the known migrated paths in movement, aerial traversal, mob behaviour/profile, survival, boss phase and teleport countdown code. Scoreboard/sidebar/nameplate and vanilla XP surfaces remain separate and untouched.
- Fixed a boss-bar registry edge case: owner IDs longer than 64 characters are now rejected before a per-player request map is allocated; expired boss-bar requests are pruned before checking the 32-owner capacity, so stale requests cannot temporarily block a new owner.
- Added a ninth pure registry test proving expired owners release capacity for new requests. The suite now covers replacement, owner-isolated removal, capacity, expiry/fallback, priority, recency and deterministic tie-break behaviour.
- **Not yet complete:** service-level tests against MockBukkit, Java 25 Gradle build/test, Paper runtime, Java/Bedrock UX and live server acceptance. No merge, release or MineKeep changes.
- **Exact next step:** add service lifecycle tests for action-bar/title/boss-bar owner cleanup, feature toggles, expiry rendering and compatibility wrappers; then run `./gradlew --no-daemon clean test build` on a Java 25 runner.


## V2-06C2 service-test coverage added (2026-11-12)

Added six MockBukkit-backed UIService tests covering per-viewer owner isolation, cross-viewer owner cleanup, action-bar feature-toggle cleanup, boss-bar owner removal, the legacy compatibility owner and service shutdown/rejection after close. Together with the nine pure UIRequestRules tests, 15 focused UI tests are now authored. They have not yet been executed; a Java 25 Gradle build/test result is still required before acceptance.


## V2-06C2 test expansion (2026-11-12)

Expanded `UIServiceTest` to eight MockBukkit-backed tests. The added cases cover title owner isolation and real service expiry after the one-tick lease elapses and the coordinator's five-tick pass runs. Combined with nine pure `UIRequestRulesTest` cases, **17 focused UI tests are authored**. They remain unexecuted because the latest GitHub Actions job failed before allocating a runner (zero steps; no job log was available). Do not report a passing build.


## V2-06C2 boss-bar arbitration edge case (2026-11-12)

Corrected the no-arbitration path so it clears previous boss-bar owners before applying the 32-owner capacity check. This ensures the configured single-owner replacement behaviour still works when the registry had previously reached its limit. Added a MockBukkit test that fills the registry to capacity, disables arbitration, and confirms a replacement owner is accepted. **18 focused UI tests are now authored** (nine pure registry tests and nine UIService tests); none has been executed yet.


## V2-06C2 latest checkpoint and verification blocker (2026-11-12 22:26 UTC)

- Main-source audit is complete: all 262 `src/main/java/**/*.java` files were scanned for transient action-bar/title/boss-bar APIs and related ownership calls. No additional raw Platinum-owned transient send sites were identified beyond the central coordinator and already-migrated compatibility/delegation paths.
- Added registry edge-case coverage and corrected boss-bar no-arbitration replacement ordering.
- Current focused tests authored: **9 UIRequestRules tests + 9 UIService MockBukkit tests = 18**.
- Latest source commit: `3643db5be48bb81f5558542e3da2193f7467ad9f`.
- Latest CI run `43319877404` failed almost immediately. GitHub reports a completed failed job with no step list; the workflow never produced a Gradle log or artifacts. The preceding runs show the same pre-runner failure pattern. This is still an infrastructure/runner blocker, not a source compile/test result.
- V2-06C2 remains **source implemented, verification pending**. No successful Java 25 Gradle run, Paper runtime, Java/Bedrock client acceptance, merge, release or MineKeep change.
- **Exact resume:** run `./gradlew --no-daemon clean test build` in an available Java 25 environment; resolve any actual compile/test failures; then verify the Paper runtime before accepting V2-06C2.


## V2-07B18 — read-only approval review (2026-11-13)

- Added configured-owner-only `/platinum setup approvals` to list stored individual approval records, their timestamps, 15-minute validity state and abbreviated plan/snapshot fingerprints. The output is capped at 20 records per view.
- Added configured-owner-only `/platinum setup review <profile> <spawn-mode> <respawn-mode>` to reconstruct the explicit proposal and run the existing read-only readiness gate against a fresh configuration snapshot and the saved approval store.
- Both commands fail closed on owner mismatch or approval-store read/validation failure. Neither command changes, renews, prunes or applies configuration or approvals.
- Corrected proposal reason consistency across preview, approve and review. Since proposal reason text participates in the plan fingerprint, this alignment is required for approvals to match the same displayed preview.
- No tests/builds/CI were run. No apply, reload, restore, rollback, merge, release or live-server action was performed.
- **Next:** review and design the complete backup-protected apply/rollback/audit transaction before enabling any configuration writes.


> **V2-08B24 — final read-only execution gate (2026-11-13):** Added a final evidence gate that binds the authenticated configured owner, exact approved plan, fresh individual approvals, original captured config bytes, a fresh live-file capture parsed from those exact bytes, and a verified backup containing the exact original bytes. It compares source path, file identity, size, modification time, source digest, snapshot digest/fingerprint and byte content; any mismatch blocks readiness. Added immutable-result tests. This gate issues no write token and does not save, reload, restore or audit a transaction. The future durable writer must revalidate source identity immediately before atomic replacement; capture metadata checks are not a universal filesystem lock. Tests/build/CI/runtime verification deferred. No merge/release/live-server changes. See [V2-08B24](PLATINUMBRIDGE_V2_08_BATCH_B24_FINAL_EXECUTION_GATE_2026-11-13.md) and [V2-08 progress](V2_08_PROGRESS.md).


> **V2-08B25 — safe durable configuration save (2026-11-13):** Added a bounded durable writer for a prepared setup candidate. It checks the exact expected allowlisted result snapshot, independently verifies the original backup bytes/digest, enforces prepared-write expiry, stages and forces a same-directory temporary file, re-parses and byte-verifies it, then freshly recaptures the live source and requires its identity/metadata/digest/snapshot/bytes to remain unchanged. Uses a persistent sibling OS lock for cooperating writers and mandatory atomic replacement; no non-atomic fallback. Added tests for successful save, changed-source refusal and altered-candidate refusal. The writer is not wired into a command or plugin lifecycle and does not reload, rollback or audit. The lock cannot stop unrelated processes that ignore it. Tests/build/CI/runtime verification deferred; no merge/release/live-server changes. See [V2-08B25](PLATINUMBRIDGE_V2_08_BATCH_B25_SAFE_DURABLE_SAVE_2026-11-13.md) and [V2-08 progress](V2_08_PROGRESS.md).


> **V2-08B26 — post-save reload and runtime verification (2026-11-13):** Added a post-save verifier that recaptures and parses the exact persisted bytes, matches byte count/digest/snapshot fingerprint to B25's save result, invokes a caller-supplied settings-safe reload action only after persisted verification, and compares a caller-supplied active runtime snapshot with the saved result. Any failed stage after the durable replacement reports recovery required; no automatic rollback or command/lifecycle wiring. Added five source tests. The verifier deliberately does not call `JavaPlugin.reloadConfig()`: existing `ConfigurationEngine.reloadValidated()` refuses changed paths until safe owning-module reload lifecycles exist, and constructor-cached service state needs separate verification. Tests/build/CI/Paper runtime/client verification deferred; no merge/release/live-server action. See [V2-08B26](PLATINUMBRIDGE_V2_08_BATCH_B26_POST_SAVE_VERIFICATION_2026-11-13.md) and [V2-08 progress](V2_08_PROGRESS.md).


> **V2-08B27 — exact-byte rollback and recovery (2026-11-13):** Added an explicit rollback primitive that independently verifies the original backup and original snapshot evidence, then restores only if the live file still exactly matches the failed B25 save. Stages and forces the exact backup bytes, requires atomic replacement, verifies the restored file, and delegates reload/runtime verification to caller-supplied safe actions. External edits are preserved; any incomplete recovery is a critical recovery-failed result. Added five source tests. Tests/build/CI/runtime verification remain deferred. No command/lifecycle wiring, merge/release or live-server action. See [V2-08B27](PLATINUMBRIDGE_V2_08_BATCH_B27_EXACT_BYTE_ROLLBACK_2026-11-13.md) and [V2-08 progress](V2_08_PROGRESS.md).


> **V2-08B28 — terminal transaction audit integration (2026-11-13):** Added distinct `RECOVERY_FAILED` audit outcome and `ServerSetupTransactionAuditor` mapping terminal coordinator states to APPLIED, ROLLED_BACK, FAILED or RECOVERY_FAILED records. Records retain transaction UUID, owner, plan/snapshot fingerprints and backup evidence. Non-terminal states are rejected; append errors propagate and must not be mistaken for success. Four source tests added. Adapter is not yet wired to a command/lifecycle; tests/build/CI/runtime verification remain deferred. See [V2-08B28](PLATINUMBRIDGE_V2_08_BATCH_B28_AUDIT_INTEGRATION_2026-11-13.md) and [V2-08 progress](V2_08_PROGRESS.md).


> **V2-08B29 — owner execution command safety review (2026-11-13):** Reviewed the existing owner identity, individual approvals, exact-byte capture, backup verification, isolated candidate writer, final gate, durable save, post-save verifier, rollback, coordinator, terminal auditor, setup command and plugin lifecycle. **No executable `/platinum setup apply` command was added.** The required production exact-byte parser/serializer, settings-safe reload lifecycle for module-owned settings, and one complete transaction orchestrator are not yet available. A generic Bukkit config reload cannot prove cached module state has refreshed. B29 remains blocked; the current setup commands remain preview/approval/review only. The required sequence and unblock criteria are recorded in [V2-08B29](PLATINUMBRIDGE_V2_08_BATCH_B29_OWNER_EXECUTION_COMMAND_REVIEW_2026-11-13.md) and [V2-08 progress](V2_08_PROGRESS.md). No build/test/CI/runtime, merge/release/deployment or live-server actions.


> **V2-08B30 — transaction safety review (2026-11-13):** Reviewed B21–B29 as one workflow. Documented failure windows before/after atomic replacement, crash/restart ambiguity (the coordinator is in-memory; no durable transaction journal), module-aware reload requirements, audit-store limits (bounded local history, no integrity chain/cross-process lock, transaction ID only in detail), retention/archive, audit-pending reconciliation and cooperating-writer lock boundaries. Defined B29 unblock acceptance criteria and B31/B32 integration/recovery test scenarios. B29 remains blocked; no apply command or source execution wiring. No tests/build/CI/runtime, merge/release/deployment or live-server actions. See [V2-08B30](PLATINUMBRIDGE_V2_08_BATCH_B30_TRANSACTION_SAFETY_REVIEW_2026-11-13.md) and [V2-08 progress](V2_08_PROGRESS.md).


> **V2-08B31 — transaction integration contract tests (2026-11-13):** Added four isolated test scenarios for verified application/audit, reload failure with exact-byte rollback, external-edit refusal with critical recovery outcome, and audit persistence failure propagation. Uses temporary directories and fake parser/reload/runtime callbacks. Explicit limitation: the fixture models the already-tested durable-writer output with a direct file write; it does not prove a production executor or atomic save integration. Crash/restart journal recovery remains unimplemented. Tests authored, not run. No build/Gradle/CI/runtime, merge/release/deployment/live-server actions. B29 remains blocked and apply stays disabled. See [V2-08B31](PLATINUMBRIDGE_V2_08_BATCH_B31_TRANSACTION_INTEGRATION_TESTS_2026-11-13.md) and [V2-08 progress](V2_08_PROGRESS.md).


> **V2-08B32 — recovery-focused tests (2026-11-13):** Added three isolated tests for missing backup, truncated backup, and runtime-reader failure after exact restore/reload. Existing coverage also exercises exact restore, external-edit refusal, wrong digest, reload failure and runtime mismatch. Durable journal/startup recovery tests remain blocked because those production components do not exist; restart classifications are documented as future acceptance scenarios, not passing tests. Not run. No build/CI/runtime/merge/release/deployment/live-server actions. B29 remains blocked; apply stays disabled. See [V2-08B32](PLATINUMBRIDGE_V2_08_BATCH_B32_RECOVERY_TESTS_2026-11-13.md).


> **V2-08B40 — protected setup transaction executor (2026-11-13):** Connected the exact-byte YAML codec, allowlist-only Paper-thread reload lifecycle, configured-owner transaction executor, backup/final-gate/durable-save/post-save verification/guarded rollback/journal/audit flow, `/platinum setup apply`, and read-only startup plus `/platinum setup journal` classification. Added the distinct `WRITE_NOT_APPLIED` terminal outcome and hardened journal identity/backup evidence. Tests authored but not run; no builds/CI/runtime/client checks or live changes. Audit history remains bounded without a tamper-evident chain or cross-process append lock; backup retention remains bounded and not transaction-pinned. See [B40](PLATINUMBRIDGE_V2_08_BATCH_B40_PROTECTED_TRANSACTION_EXECUTOR_2026-11-13.md).

**B41 complete:** final V2-08 source/readiness audit and roadmap reconciliation recorded in [B41](PLATINUMBRIDGE_V2_08_BATCH_B41_FINAL_SOURCE_READINESS_AUDIT_2026-11-13.md). Owner-run build/tests/Paper runtime/Java/Bedrock verification remains outstanding. **Next planned feature batch:** V2-02C2 — server-profile preset model and read-only preset preview.


> **V2-08B41 — audit reconciliation and exact-byte reload hardening (2026-11-13):** Added configured-owner `/platinum setup reconcile` to verify/reuse or restore terminal audit records and journal markers without touching `config.yml`; RECOVERY_FAILED remains blocked for manual recovery. Added cross-process audit append locking and bound reload allowlist checks plus activation to the same captured YAML bytes. Regression tests authored, not run. No builds/CI/runtime/client checks or live changes. See [B41](PLATINUMBRIDGE_V2_08_BATCH_B41_AUDIT_RECONCILIATION_2026-11-13.md).

**Next:** B42 — final V2-08 source/readiness audit and roadmap reconciliation. Owner-run verification remains outstanding.


> **V2-08B42 — final source readiness audit (2026-11-13):** V2-08 source/documentation batches are complete through B42. The earlier B29 “apply unavailable” blocker is superseded by the B40/B41 owner transaction executor and audit reconciliation; the B36 category-routing issue is fixed by B38 and covered by B39. This is 100% source-batch authoring, not runtime or release certification. Owner-run build/tests, Paper runtime, Java/Bedrock compatibility, permissions, persistence and restart verification remain outstanding. No live changes, build/test/CI, merge/release/deployment. See [B42](PLATINUMBRIDGE_V2_08_BATCH_B42_FINAL_SOURCE_READINESS_AUDIT_2026-11-13.md).

**Next:** after owner-run verification, open a separate feature-upgrade roadmap. V2-08 remains closed to new feature scope.

> **LP-05 scheduled gathering coordinator — 2026-11-13:** Added a bounded rotating `PopulationGatheringCoordinator` and exposed it through `PopulationModule.tickGathering`. It checks the active GATHER schedule, shares the population tick budget, examines at most eight candidate blocks per NPC, and refuses cross-world, unloaded-chunk, out-of-reach, tile-entity and non-allowlisted candidates. Candidate discovery and natural-resource provenance are injected by trusted server code; no guessed natural-block classifier or automatic world scan is enabled. Focused source test authored only. No tests/builds/CI/server changes.

> **CP-02 rescue encounter tokens — 2026-11-13:** Added a 256-entry, owner-bound, one-use rescue encounter service with duplicate prevention, strict catalogue/encounter validation and a 30-minute maximum lifetime. AdventureModule exposes trusted begin/complete APIs and reuses the same durable proof on retry after profile-save failure; the token is consumed only after the companion grant succeeds. A real server-owned quest/event handler still needs to open the encounter after its own completion checks. Source tests authored only. No tests/builds/CI/server changes.
> **LP/CP source-batch closure — 2026-11-13:** Completed the remaining LP-03–LP-07 and CP-02 source increments on `feature/standalone-core`. LP-03 now has rotating bounded solo/patrol loops and safe local side-step detours (not a general pathfinder). LP-04 now has hostile player pursuit/melee, mob-target protection, receipt-backed hostile death loot, and a durable pre-spawn RECOVERY_REVIEW protocol with loaded-entity adoption; unresolved no-entity cases stay manual-review. LP-05 now runs bounded scheduled gather selection from an already-loaded local candidate scan when a trusted natural-resource provenance classifier is configured, and preserves vanilla drops if hostile loot cannot be committed. CP-02 now has quest-gated two-step friendly-NPC rescue begin/claim actions for all four companion families. LP-06 now exposes quest board/accept, read-only bank balance, recruitment/rescue and guide actions through the owner-bound menu with declared permission nodes. LP-07 now reports loaded index/queued chunk/gathering readiness metrics and enforces world/chunk caps for respawns. Focused test source authored only; **no tests, builds, compilation, CI, deployment or server changes were performed**.

> **Source-only completion boundary:** LP-01–LP-07 and CP-01–CP-03 are marked source complete. This is not runtime or release certification. Gathering remains dormant until a trusted natural-resource classifier is configured; Mannequin movement remains local physics steering rather than full pathfinding; uncertain respawn attempts with no matching loaded entity remain manual-review; and the separate Bukkit entity/chunk store plus YAML life-state store do not provide a mathematically atomic exactly-once commit. Do not run builds/tests/CI or make server changes unless the Owner explicitly changes that instruction.
> **LP-01/LP-02/LP-07 admin spawn path — 2026-11-13:** Added operator-permission-gated `/platinum population create <role> <faction-id> <display name>` and `/platinum population spawn <npc-uuid>`. Creation persists a stable identity, finds a safe already-loaded home point, respects configured world/chunk caps, and uses a durable RECOVERY_REVIEW spawn intent before creating the entity. The loaded-entity index now queues chunk-load work instead of scanning synchronously and blocks respawns until the startup index is complete. No build/test/CI/server operations were run.
> **LP-04/LP-07 bounded scheduling hardening — 2026-11-13:** Replaced per-tick full life-state scans with a deadline priority queue for due respawns and a rotating queue for RECOVERY_REVIEW entries. Loaded chunk indexing now processes a configured bounded page, and roaming/gathering/combat rotate subsystem priority across shared tick-budget passes. No tests/builds/CI/server operations were run.
> **LP-04 stable-identity respawn adoption — 2026-11-13:** The respawn coordinator now checks the bounded loaded-entity index for the exact stable NPC UUID before searching near the home anchor. A matching entity that has roamed away can be adopted instead of duplicated; multiple or marker-mismatched matches remain in review. No tests/builds/CI/server operations were run.


