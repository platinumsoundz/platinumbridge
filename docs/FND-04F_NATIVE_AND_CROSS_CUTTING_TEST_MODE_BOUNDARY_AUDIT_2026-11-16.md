# FND-04F — Native and cross-cutting Test Mode boundary audit

Date: 2026-11-16  
Branch: `feature/standalone-core`  
Scope: source inspection only; no runtime claims.

## Result

The Test Mode boundary inventory has been widened beyond PlatinumBridge's named YAML/ledger stores. Several important state domains live outside the plugin's own profile/economy files or cross multiple stores and delayed operations. These are now explicit fail-closed entries in `TestModeIsolationRegistry`.

The registry is still an assessment checklist, not a mode controller or storage router. Every entry remains `UNVERIFIED` by default. No subsystem has been marked isolated. Test Mode is not switchable and must not be activated.

## Additional source-confirmed persistence owners

| Area | Source owner / confirmed location | Test Mode implication |
|---|---|---|
| Companion purchases | `CompanionPurchaseJournal`; `adventure/companion-purchases.yml` with backup | Purchase status, inventory grants, refunds and reconciliation must share one test scope |
| Audit records | `AuditLogService` / `AuditLogStorage`; daily JSONL segments under the plugin `audit` directory | Test activity must not contaminate the permanent live audit trail; any test audit needs an explicit segregated sink and retention policy |
| Atlas rewards | `AtlasRewardLedger`; `atlas/rewards.yml` | Reward claims must not suppress or duplicate a real-world claim |
| Atlas exploration | `AtlasWaypointStore` / `DiscoveryStore`; `atlas/waypoints.yml` and `atlas/discoveries.yml` | Waypoints and discovery flags must be scope-aware across player, world and profile |
| Forge compensation | `ForgeCompensationJournal`; Forge transaction service also saves player profiles during completion/compensation | Forge journal, wallet debit/refund, item mutation and profile save must be one recoverable scope |
| Population extraction | `PopulationExtractionJournal`; `population/extractions.yml` with backup | World-block extraction and NPC inventory delivery are a cross-domain transaction |
| Population state | `PopulationBehaviourRepository`, `PopulationNpcInventoryRepository`, `PopulationNpcLifeRepository`, `PopulationNpcRepository`; population YAML files | NPC identity, schedules, inventories and life state must move together |
| Boss stewardship | `BossStewardshipLedger` and boss-specific ledgers; per-boss `stewardship.yml` | Test defeats must not affect live first-defeat records or reward eligibility |
| Guild storage | `GuildStorageService`; `community/guild-storage.yml` | Item storage and guild membership/permissions need a consistent scope |
| Guild bank requests | `GuildBankService` / request journal under `guild-bank/requests.yml` | Request, treasury transfer and receipt must share a scope |
| Moderation | `ModerationStore`; `moderation.yml` primary/backup persistence | Test moderation actions must not alter live sanctions or evidence |
| Property state | `PropertyDataStore`; cached YAML plus primary/backup/temporary files | A path switch alone is insufficient; cached state and recovery must use the same scope |
| Setup approvals and audit | `ServerSetupApprovalStore`, `ServerSetupAuditStore`, `ServerSetupTransactionJournal` | Owner approvals, setup history and transaction state are control-plane data, not player test data |
| Setup backups | `ServerSetupConfigBackupStore` | Test configuration previews must not overwrite or restore live configuration backups |
| Shop ledgers | `ShopOrderLedger`, `ShopSaleLedger`, `ShopLedgerPersistence` | Order, sale, stock, wallet and delivered-item state must remain transactionally aligned |
| Spawn-village blueprints | `SpawnVillageBlueprintStorage` | Test construction/blueprint edits must not write into the live spawn setup |

The earlier audit already identified native economy, player profiles, community/mail, marketplace, player trade escrow, properties, shop purchase/sale, tombstones, dungeon runs/instances, event director and other gameplay persistence. This pass adds cross-checks and records additional store owners that must be included in a complete scope map.

## New fail-closed boundaries

The registry now additionally requires explicit assessment for:

- `VANILLA_PLAYERDATA_AND_ENDERCHESTS`: Bukkit/Minecraft player data, inventory, ender chest, location and other native player state. These are not automatically redirected by changing PlatinumBridge's plugin data folder.
- `WORLD_CHUNKS_AND_GENERATED_WORLD_FILES`: world folders, chunks, block changes, entities, structures, generated content and world-provider side effects.
- `SERVER_CONFIGURATION_AND_SETUP_APPROVALS`: plugin/server configuration, setup approval records, setup transaction journals and backups.
- `RESOURCE_PACKS_AND_CLIENT_DELIVERY`: pack archives, manifests, hashes, prompts and any proxy/client delivery state.
- `SCHEDULED_TASKS_CACHES_AND_IN_MEMORY_STATE`: delayed/repeating tasks, service caches, pending callbacks and in-memory snapshots that can outlive a mode transition.
- `EXTERNAL_ECONOMY_AND_NETWORK_PROVIDER_STATE`: third-party economy providers, proxy/network state and external plugin-owned persistence.

## Important cross-boundary findings

1. **A plugin data-directory namespace is not enough.** Bukkit player data and world/chunk files are managed by the server. They require a separate world/player isolation strategy or must be disabled in Test Mode.
2. **Transactions cross multiple stores.** Examples include Forge debit + profile save + item upgrade + compensation journal, and population block extraction + NPC inventory + extraction journal. Each participating store and recovery path must share the same scope.
3. **Caches and scheduled work matter.** A mode change while a repeating task, queued write, delayed reward or cached YAML snapshot is active could write into the wrong environment. Future activation must drain/cancel or scope these operations and reject stale work.
4. **Audit and moderation need deliberate policy.** Test events may need a separate test audit trail, but must not erase or alter the authoritative live audit or moderation record.
5. **External integrations cannot be assumed isolated.** Until an adapter proves it can select a separate provider/account/namespace, external economy, proxy and other plugin features must be disabled in Test Mode.
6. **Setup-control state is protected owner state.** Test Mode must not rewrite setup approvals, owner identity, transaction journals or configuration backups.

## Next implementation gates

Before a real Test Mode namespace is implemented:

1. Complete the store-owner inventory for every module and all direct Bukkit/player/world mutation points.
2. Map each writer to its readers, caches, scheduled tasks, transaction journals, backups, restore paths and startup recovery.
3. Define an immutable operation scope captured when work starts; do not read a mutable global mode flag midway through a transaction.
4. Prove that scope is propagated through all stores and callbacks, including restart recovery and compensation.
5. For server-managed player/world state and external integrations, either provide a genuinely separate disposable environment or mark the feature disabled in Test Mode.
6. Keep the activation gate closed until every boundary has evidence-backed `ISOLATED` or `DISABLED_IN_TEST` status.

## Verification and limits

- Added six new enum blockers to `TestModeIsolationRegistry` and assertions that they start unverified.
- Focused tests have not been run.
- No Gradle build, Paper runtime, Bedrock device acceptance or MineKeep verification was performed.
- No live data was copied, migrated, redirected or modified.
- No Test Mode controller, mode switch or store router was added.
- No CI, JAR publication, merge, release, deployment or live-server operation was performed.


## FND-04G — module lifecycle and cross-store mutation trace

A further pass inspected the module owners that construct several of the audited stores:

- `AdventureModule` creates the companion purchase journal and runs repeating activity/recovery tasks; its gameplay handlers save through the shared `PlayerProfileService`, including delayed recovery callbacks.
- `ExplorerModule` creates and loads the discovery store, Atlas reward ledger and waypoint store, and owns a chunk-scan scheduler.
- `PopulationModule` constructs the NPC, behaviour, life-state and inventory repositories plus the extraction journal. It also schedules extraction recovery, roaming and respawn work.
- `ForgeModule` creates the Forge transaction service. The service's transaction path writes the compensation journal and saves the player's profile during upgrade/compensation.
- `AuditModule` creates `AuditLogService`, which owns a repeating flush task and append-only daily JSONL storage.
- `ShopModule` creates the shop service and auto-sell chest service, which has a repeating transaction tick.
- `SpawnVillageModule` owns an idle-session expiry task.
- `DungeonChallengeService` persists run state, accesses the shared player-profile service and schedules delayed work around instance lifecycle.

These are examples, not a complete caller inventory. They demonstrate why the scope must be captured by the operation and passed through module services, scheduled callbacks, journals, profile writes, item/world changes and recovery. A mode flag read only at the start of a command would not be enough if the callback executes after a mode transition.

### Owner tester cleanup

After FND-04E removed the automatic owner join-time live profile/economy mutation calls, this pass removed the now-unreferenced private `applyMaximumTesterProgress` and `topUpTesterBalance` implementations from `PlayerProfileModule`. The legacy offline restore/reconciliation path remains for older tester sessions. This prevents the old top-up/max-progression implementation from being casually reconnected, but the configured owner permission attachment remains a separate authority boundary and is not evidence of Test Mode isolation.


## FND-04H — immutable operation-scope contract

Added `TestModeStorageScope`, an immutable value with two valid forms:

- `LIVE`: no test-session ID and a fixed `live` namespace segment.
- `TEST`: requires a unique test-session UUID and yields a distinct `test-<uuid>` namespace segment.

Invalid combinations are rejected. The intended future rule is to capture this value once when an operation starts and pass it through every store, cache, callback, journal, compensation and recovery action. A delayed task must not re-read a mutable global mode and silently change scope halfway through a transaction.

Focused tests were added for validation, identity and namespace distinction. They have not been run. This type is not wired into any existing store or service, does not create directories, and does not provide isolation by itself. The activation registry remains entirely unverified and Test Mode remains unavailable.


## FND-04I — first plugin-owned scoped persistence adapters

Added `TestModeStoragePaths`, a plugin-relative path resolver that preserves the exact historical data location for LIVE scope and places TEST scope data beneath a unique `test-<session-uuid>` directory. It rejects absolute paths, empty paths and traversal segments. It does not create directories or weaken the existing persistence layer's symlink, backup, validation or atomic-write checks.

Integrated explicit scope-aware constructor overloads into the three Atlas stores:

- `DiscoveryStore`
- `AtlasWaypointStore`
- `AtlasRewardLedger`

Their existing constructors still select LIVE scope, preserving the current production path and behaviour. New overloads accept a captured `TestModeStorageScope`. Focused tests were added to prove that a test session's discoveries, waypoints and reward claims remain separate from LIVE and from another test session.

**Important limitation:** `ExplorerModule` still constructs these stores through their existing LIVE-default constructors. No runtime Test Mode selection or module-wide scope propagation is wired. Therefore Atlas has explicit isolated-store construction support, but the live application does not currently enter it, and the broader exploration boundary remains `UNVERIFIED`. Tests have not been run.


## FND-04J — module-wide immutable scope propagation

The captured scope is now carried by `ModuleRegistry` into each `ModuleContext` and exposed as a read-only value for the module's full lifecycle. Existing `ModuleRegistry` constructors still default to LIVE. A new explicit constructor accepts a scope, and the registry passes that same immutable value to every module context. `ExplorerModule` now supplies its context scope to all three Atlas stores.

The normal `Platinum` bootstrap still uses the existing default constructor, so the running application remains LIVE-only. No Test Mode switch or owner command can select a TEST scope. This creates a controlled future injection point without reading a mutable global flag. A focused MockBukkit test was added for registry-to-module identity propagation; it has not been run.

Correction to FND-04I: ExplorerModule no longer calls the LIVE-default store constructors directly. It now passes `context.storageScope()`; because the production bootstrap supplies LIVE scope, existing runtime file paths remain unchanged.


## FND-04K — companion and population journal adapters; module fail-closed guards

Added explicit scope-aware constructors for:

- `CompanionPurchaseJournal` — TEST sessions use `test-<session>/adventure/companion-purchases.yml`; LIVE keeps the historical `adventure/companion-purchases.yml`.
- `PopulationExtractionJournal` — TEST sessions use `test-<session>/population/extractions.yml`; LIVE keeps the historical `population/extractions.yml`.

`AdventureModule` and `PopulationModule` now pass their captured `ModuleContext.storageScope()` into those journals. Focused tests were added to verify a purchase/extraction record in one TEST session is not visible from LIVE or another TEST session.

**Fail-closed module boundary:** the journal is only one part of each gameplay subsystem. Adventure still shares live player profiles, entity/inventory state and other progress. Population still has unscoped NPC repositories, world-block mutation, entity state, inventory and recovery. Both modules now return without enabling their gameplay when given a TEST scope, logging why. This prevents the newly scoped journal from creating a false impression that either entire gameplay subsystem is safe to run in Test Mode.

The new journal constructors and tests are source changes only. No Test Mode session is currently selected by the normal Platinum bootstrap. No test/build/runtime verification has been performed. The relevant registry boundaries remain unverified until all related state is isolated or the module is formally disabled by the Test Mode activation assessment.


## FND-04L — Forge compensation journal scope and module guard

The Forge compensation journal now receives a path resolved from the module's captured scope. `ForgeTransactionService` has a scope-aware constructor while retaining LIVE as the compatibility default. `ForgeModule` passes its module scope and refuses to enable Forge gameplay for TEST scope.

A focused test verifies that a compensation record written under one TEST session is not visible from LIVE or a second TEST session. Forge remains disabled in TEST because the compensation journal is only one part of its transaction: the module still depends on live player profiles/XP, native economy, inventory, item identity/PersistentDataContainer state and compensation/recovery. No Forge isolation status is claimed.


## FND-04M — spawn-village blueprint and property-claim paths; world modules disabled

Added scope-aware path resolution for the spawn-village blueprint/backup pair and the property-claim YAML store. `SpawnVillageService` resolves its blueprint path using the immutable `ModuleContext` scope. `PropertyService` accepts a scope-aware constructor and resolves `properties/properties.yml` through the same helper. Existing LIVE paths remain unchanged.

These stores back world-affecting gameplay, so their modules now fail closed under TEST scope:

- `SpawnVillageModule` does not construct/register the builder in TEST scope; its block placement, blueprint apply/undo and world rollback state are not isolated.
- `PropertyModule` does not construct/register claims in TEST scope; chunk protection, homes, furniture entities, siege runtime state and world effects are not isolated.

A focused property-store test checks separation of claim documents between LIVE and distinct TEST sessions. Spawn-village path resolution is covered by the shared scoped-path tests; no world-edit simulation was run. Neither world module is considered isolated.


## FND-04N — global module-start barrier for TEST scope

A critical safety correction: individual module guards are defence in depth, but they cannot guarantee safety while any other registered module may still write to LIVE player, economy, world or external state. `ModuleRegistry` now rejects construction with a TEST storage scope until the complete isolation assessment and activation gate are integrated. Existing constructors still use LIVE scope. A focused test asserts that a TEST-scoped registry cannot start.

This means no module graph can currently be started under TEST scope through the standard registry, even if some individual stores already have TEST path support. Store-level separation tests remain useful in isolation, but they are not evidence that a running Test Mode server is safe. The activation barrier is intentionally unconditional for TEST scope until the registry can consume durable, evidence-backed assessments for every boundary.


## FND-04O — shop order/sale ledger scope and module guard

`ShopService` now accepts the captured storage scope and resolves its paid-order and sale ledgers under that scope. `ShopModule` passes the module scope and refuses to enable in TEST scope. The module guard is necessary because shop operations also debit the economy, mutate player inventories, deliver item snapshots, and run auto-sell chest transactions; isolating only the two ledgers would not be safe.

Added `ShopScopedLedgerTest` covering purchase-order and sale-record separation across LIVE and independent TEST sessions. The Shop subsystem remains disabled/unverified in Test Mode until wallet, inventory, item delivery, auto-sell chest and recovery boundaries are all handled.


## FND-04P — player profile store scope and profile-module guard

Added scope-aware construction through `PlayerProfileStore` → `PlayerProfileService` → `PlayerProfileModule`. LIVE keeps the existing `profiles/<uuid>.yml` paths. TEST stores resolve beneath the session namespace, and the existing profile backup, temporary-write and export-directory logic remains rooted under that scoped profile directory. A focused test verifies separate profile records and profile exports for LIVE and two TEST sessions.

`PlayerProfileModule` itself now refuses to start under TEST scope. This is deliberate: the module also owns owner identity resolution, tester permission attachments, profile import/export/reconciliation and join/quit/periodic save side effects. Those authority and control-plane boundaries are not yet isolated. This means the profile adapter can be tested independently, but the central profile module is not yet available in a Test Mode runtime.


## FND-04Q — native economy namespace and module guard

`NativeEconomyProvider` now has a scope-aware constructor that places both `balances.yml` and `transactions.log` (plus its existing snapshot/backup/recovery files) under the captured scope. `EconomyModule` passes its module scope and refuses to start under TEST scope. A focused test verifies balance and processed-receipt separation across LIVE and independent TEST sessions.

The complete economy module remains disabled in TEST because its service also owns transaction/audit side effects, profile-linked transfers, risk monitoring and potentially other provider integrations. A separate balances/journal namespace is not sufficient evidence that all economic effects are isolated.


## FND-04R — audit log scope

`AuditLogService` now accepts the captured storage scope and resolves its append-only JSONL audit directory through `TestModeStoragePaths`. `AuditModule` passes the same immutable scope. Existing constructors retain LIVE as their default. A focused storage test verifies that a TEST audit event is written only to its own session directory and is not visible in LIVE or another TEST session.

This gives audit persistence a segregated storage destination, but the broader audit/control-plane policy is not complete: setup approvals, moderation records, owner/security events and external audit integrations still require explicit classification and review. No activation boundary is marked isolated solely by this store adapter.


## FND-04S — community and moderation document scope; social module guard

`CommunityService` now resolves its community and moderation document directory through the captured scope. A focused `CommunityStore` test verifies document separation across LIVE and independent TEST sessions.

`CommunityModule` refuses to start in TEST scope because it also owns guilds, parties, mail, reports, moderation, faction/town/nation state, guild storage/banking, treasury/economy operations and delayed settlement tasks. Several of those stores/services still have independent constructors and side effects. The one community document's scoped path must not be mistaken for complete social-system isolation.


## FND-04T — trade, marketplace, guild-bank and tombstone transaction storage scope — 2026-11-16

Added captured-scope path resolution for the player trade escrow ledger, marketplace ledger and Guild Bank request journal. `PlayerTradeService` now uses the scope carried by its `ModuleContext`; `GuildBankService` receives the same immutable scope from `MarketplaceModule`. Existing LIVE paths remain unchanged.

`TradeModule` and `MarketplaceModule` explicitly refuse TEST startup. This is required because the transaction paths still touch server-managed player inventories and item PersistentDataContainer markers, `Player#saveData`, marketplace mail/parcels, economy settlement, guild treasury state, delayed settlement and restart recovery. A scoped YAML journal alone is not enough to isolate those effects.

`TombstoneRepository` and `TombstoneTransactionJournal` now provide explicit scope-aware constructors while preserving LIVE-default constructors. Added `TombstoneScopedStorageTest` for record and transaction-journal separation between LIVE and a distinct TEST session. This is storage-adapter support only: there is no integrated tombstone gameplay module or proof that player inventory, world marker/block state, delivery and recovery are isolated.

No subsystem is marked ISOLATED by this batch. The global `ModuleRegistry` TEST-scope barrier remains unconditional. Tests were added but not executed; no build, runtime, Bedrock or MineKeep verification was performed.


## FND-04U — dungeon history, return anchors and challenge moderation scope — 2026-11-16

Added explicit scope-aware constructors for `DungeonRunStore`, `DungeonInstanceReturnStore` and `PlayerChallengeGovernance`. Their primary, backup and temporary files now resolve beneath the captured TEST session namespace while preserving the historical LIVE paths. `QuestModule` passes its immutable `ModuleContext` scope to these stores and refuses to start quests, dungeons, arenas and endgame in TEST scope. The guard runs before challenge-store loading, dungeon recovery and orphan-entity cleanup.

Added `DungeonScopedStorageTest` covering separation of run history, instance return anchors and player-created challenge governance between LIVE and two independent TEST sessions.

This does not isolate the actual Bukkit world, player inventories, entity/PDC state, profile/quest rewards, NPCs, scheduled callbacks or external instance/world providers. The dungeon wave activity uses loaded server terrain and shared player/profile state; no isolated disposable dungeon world is available from this work. The quest/dungeon module remains disabled in TEST and no isolation status is promoted. The global `ModuleRegistry` TEST barrier remains unconditional. Tests were authored but not run; no build or runtime verification was performed.


## FND-04V — event director and boss stewardship scope; survival module guard — 2026-11-16

Added scope-aware storage to `EventDirectorStore` for event schedules, participation and reward claims. `SurvivalModule` passes its captured context scope to the store and now blocks TEST startup before loading event history, initialising player survival state, registering recipes/listeners or scheduling world/event tasks. This is necessary because survival effects, medical stations, event mobs/drops, player state and event rewards are not isolated.

Added scope-aware constructors through `BossStewardshipLedger`, the Dragon/Wither ledger facades and their endgame services; `QuestModule` passes the captured scope to those services. The wider QuestModule remains fail-closed in TEST as recorded in FND-04U, so this does not enable boss progression or world interaction in Test Mode.

Added `EventDirectorScopedStorageTest` for separation of event schedule/reward-claim storage between LIVE and independent TEST sessions. No boss or event subsystem is marked ISOLATED: actual world state, player state, spawned entities, item drops, event reward/profile effects and scheduled work still require end-to-end isolation and acceptance. The global `ModuleRegistry` TEST barrier remains unconditional. Tests were authored but not run; no build/runtime verification was performed.


## FND-04W — bootstrap-owned gameplay and task lifecycle boundary — 2026-11-16

A second bootstrap audit found important gameplay services that sit outside the registered module graph. `TombstoneService` is created in the global events bootstrap and directly captures vanilla death drops, writes durable tombstone records, places protected world markers and restores items into vanilla player inventories. It now receives the exact immutable `ModuleRegistry.storageScope()` value and rejects TEST scope until vanilla player data, world marker state and claim/restart recovery can be isolated. A focused pure guard test covers LIVE acceptance and TEST rejection.

`TeleportCountdownService` also receives the registry scope. It refuses to begin player/world teleport operations in TEST scope; a focused guard test covers both scope outcomes. This prevents shared-world movement from silently crossing the Test Mode boundary.

The plugin now constructs `ModuleRegistry` immediately after configuration loading, before legacy mechanics, rewards, progression bootstrap and dungeon recovery. Its immutable scope is then passed to the dungeon instance bootstrap, which explicitly skips loading the LIVE lease registry or creating a world provider under TEST scope. This closes an ordering hole where live gameplay bootstrap could run before the registry's global TEST barrier had a chance to reject activation. `ModuleRegistry.storageScope()` is now the single scope accessor for bootstrap-owned services as well as registered modules.

**Remaining bootstrap gap:** the two-argument `ModuleRegistry` constructor still defaults to LIVE, and no owner-controlled Test Mode selector or durable activation workflow exists. Legacy `MechanicsManager`, `RewardsManager`, progression services, menus, player quality-of-life and several global command/event services still need explicit scope-aware review before a future TEST scope can be selected. The unconditional registry TEST barrier remains in place; this batch does not enable Test Mode.

**Task ownership audit:** module-owned timers/delayed work should use `ModuleContext` so partial startup rollback and module shutdown cancel them. The source scan also found older direct scheduler paths in legacy mechanics, menus, quest dialogue, spawn/community callbacks and mob-profile callbacks. Marketplace join recovery and player-trade retry recovery were rechecked in the current source and already use their owning `ModuleContext`; they are not counted as outstanding escapes. Some global services have their own `AutoCloseable` shutdown owners (UI, audit and runtime health); the remaining direct callbacks still need explicit task handles, failure handling and cancellation. This list is a follow-up audit inventory, not a claim that every callback has been migrated. Tests were authored but not run; no build, runtime, Bedrock or MineKeep verification was performed.



## FND-04AC — scheduler ownership source recheck — 2026-11-16

A follow-up source read corrected the outstanding-task inventory above. The following paths already use their owning `ModuleContext` and should not be counted as unowned scheduler escapes:

- `QuestService` dialogue continuations and quest task scheduling.
- `SpawnVillageService` delayed work and repeating block-application jobs.
- `CommunityService` chat and social callback scheduling.
- `MobProfileModule` entity refresh and nameplate scheduling.
- Marketplace join recovery and player-trade retry recovery, as already noted above.

The current source pass then added explicit task ownership/close handling for the outstanding global UI paths:

- `PlayerQualityOfLife`: the repeating task and both one-shot join/food feedback tasks are cancelled on disable.
- `PlatinumMenu`: all six scheduler call sites route through one tracked task owner; `close()` cancels outstanding tasks, clears pending chat state and unregisters listeners. `Platinum.onDisable()` invokes it.
- `FeedbackCentre`: the asynchronous chat handoff is tracked; `close()` cancels it, clears pending state and unregisters listeners. `Platinum.onDisable()` invokes it.

The remaining known legacy boundary is `MechanicsManager` listener registration and its handler lifecycle (no direct scheduler call was found in the eight handler files during this pass). Its bootstrap remains LIVE-only. Other global services still need a repository-wide callback/API scan before the task inventory can be called complete.

This correction supersedes the older wording that described Quest, SpawnVillage, Community and MobProfile callbacks as outstanding direct scheduler paths. It does not claim every asynchronous callback across the plugin has been audited. Tests/build remain unexecuted; no runtime verification was performed.


## FND-04X through FND-04AH — consolidated follow-up — 2026-11-16

Since FND-04W, the following source-only safeguards have been added:

- **Command control plane:** `TestModeCommandPolicy` permits only owner setup-session actions (`start`, `resume`, `status`, `answer`, `preview`, `cancel`, `catalogue`) and the safe setup catalogue. Separate diagnostics roots are deliberately blocked because their existing output is not redacted for Test Mode. `PlatinumCommand` applies this before dispatching any command route. Focused policy tests were added but not run.
- **Global bootstrap:** TEST scope skips legacy mechanics/reward manager startup, legacy progression services, global event/death/teleport listeners, Feedback Centre, player quality-of-life and the inventory menu. Progression gameplay module registration is also LIVE-only. Each skip emits a reason.
- **LIVE-only rewards:** `RewardsManager` now accepts an explicit storage scope and rejects TEST scope before constructing its reward ledger/provider pipeline. Platinum passes the registry's immutable scope.
- **Listener/task ownership:** `MechanicsManager` listener registration is tracked and rolled back transactionally on partial failure; shutdown unregisters all owned listeners. `PlayerQualityOfLife`, `PlatinumMenu`, `FeedbackCentre` and `AdaptivePerformanceService` now track their one-shot/delayed tasks and expose cleanup paths called by `Platinum.onDisable()`. The global plugin-inventory refresh task is also explicitly cancelled at shutdown.
- **Audit correction:** current source confirms QuestService, SpawnVillageService, CommunityService and MobProfileModule already use their owning `ModuleContext` for the previously flagged callback paths. Those are no longer counted as unowned direct scheduler escapes. Marketplace join recovery and player-trade retry recovery also remain ModuleContext-owned.

**Important:** these are defence-in-depth boundaries only. `ModuleRegistry` still rejects every TEST storage scope before a TEST runtime can start. No owner-controlled Test Mode switch, durable mode transition, full data isolation proof, or subsystem activation has been added. The normal plugin bootstrap remains LIVE-only.

All new tests remain authored but unexecuted. No Gradle build, CI, JAR, Paper runtime, Bedrock acceptance, MineKeep operation, deployment, merge or release was performed.

## FND-04AM — diagnostics and runtime health boundary — 2026-11-16

`DiagnosticService` now accepts and retains one immutable `TestModeStorageScope`; report output resolves through `TestModeStoragePaths`. LIVE keeps its existing path; TEST reports are isolated by session UUID. Report writing rejects symbolic-link scope roots and report paths before atomic replacement. `Platinum` captures the scope before diagnostics are created and passes the same value to `ModuleRegistry`. The scope remains hard-coded LIVE; no selector or activation workflow exists. `RuntimeHealthMonitor` is explicitly LIVE-only because it reads shared configuration and checks the root plugin data directory; TEST bootstrap skips it and direct TEST construction fails closed. Added a focused storage-path test, not executed. This does not isolate Bukkit/server logs, shared configuration, setup transaction journal inspection or external provider diagnostics.

## FND-04AN — setup wizard control-plane draft isolation — 2026-11-16

The owner setup wizard is intentionally the only retained command control surface in a future TEST runtime, but its durable draft must not be shared with LIVE. `ServerSetupWizardSessionStore` now resolves its file using the captured `TestModeStorageScope`; `PlatinumCommand` passes the registry scope, preserving one shared store for console and in-game access within that scope. LIVE retains the historical `setup-wizard.session` location; TEST and each session use separate namespace paths. Added a focused cross-scope persistence test, not run. The allow-list does not include setup approval, review/apply or config mutation.

## FND-04AO — bootstrap storage-scope consistency — 2026-11-16

`ModuleRegistry` now requires its `DiagnosticService` to carry an equal immutable storage scope. A mismatch fails construction before modules are registered or enabled. The TEST-scope barrier still rejects activation before this consistency check. A focused test was added but not run. The main bootstrap passes one captured LIVE scope to both services.

## FND-04AP — command policy grammar verification — 2026-11-16

Corrected the Test Mode command allow-list to match the real `PlatinumCommand` dispatcher. Only `/setup catalogue [category] [page]` and `/setup wizard` with the supported start/resume/status/profile/spawn/respawn/answer/preview/cancel actions are allowed, with exact argument counts. Both direct `/setup` and `/platinum setup` are covered. Setup apply/reconcile/journal, wizard help, extra arguments and separate unredacted diagnostic roots remain blocked. Tests rewritten but not run.

## FND-04AQ — command suggestion information boundary — 2026-11-16

`PlatinumCommand.onTabComplete` now applies the Test Mode policy before invoking the normal LIVE suggestion engine. TEST suggestions are limited to the setup root, safe catalogue categories/pages and static owner wizard/questionnaire choices. Online player names, tombstone identifiers, moderation targets, diagnostics, module failure details, plugin inventory and other LIVE suggestions are not queried or returned. Focused tests added but not run.

## FND-04AR — register the new control-plane and observability boundaries — 2026-11-16

Expanded `TestModeIsolationRegistry` with five additional required boundaries: diagnostic reports/runtime health, setup wizard drafts, command/tab-completion surface, external API/direct plugin callers, and server logs/external diagnostics. Every new entry begins UNVERIFIED and blocks activation. Public Bukkit API registration is disabled under TEST, but direct plugin-instance references/public getters remain unverified and are not claimed to be blocked. Registry tests were extended but not run.

## FND-04AS — shared config and protected setup recovery — 2026-11-16

Closed the remaining setup transaction bootstrap escape for a future TEST runtime: `ConfigurationEngine` receives the captured scope, refuses to create a missing shared config under TEST, blocks config inspection/reload/save entry points, and keeps LIVE defaults unchanged. `Platinum` skips startup inspection of the LIVE setup journal/config digest/backups under TEST. `ServerSetupTransactionExecutor` rejects TEST before it constructs any LIVE approval/backup/audit/journal stores and rechecks before apply. Focused scope-policy tests added but not run. The shared `config.yml` is still a LIVE read-only dependency, not isolated; the central `SERVER_CONFIGURATION_AND_SETUP_APPROVALS` boundary stays UNVERIFIED and Test Mode remains unavailable.

## FND-04AT — direct config writers

Targeted source search found `AdminModule`, `SpawnVillageService`, `PlatinumMenu` and `PlatinumCommand` direct config writes. Admin developer settings are now not registered in TEST. SpawnVillage spawn/region config writes now refuse TEST at the service method as well as the module-level TEST skip. PlatinumMenu remains skipped; PlatinumCommand direct config-writing command routes remain denied by the TEST command allow-list and its inventory listener is absent. This is not an exhaustive scan; the public plugin instance and `getConfig()` API remain an unresolved external caller path. `SERVER_CONFIGURATION_AND_SETUP_APPROVALS` remains UNVERIFIED.

## FND-04AU — inherited Bukkit configuration entry points

`Platinum.getConfig()` now returns a detached in-memory snapshot under TEST, after loading only an existing regular LIVE config file. The inherited JavaPlugin `saveConfig`, `reloadConfig`, `saveDefaultConfig` and root `saveResource("config.yml")` entry points are overridden to refuse TEST writes/reloads. A normalized resource-path test was added but not run. This is not a sandbox against direct filesystem/reflection calls; the public plugin-instance and server-configuration boundaries remain UNVERIFIED.

## FND-04AV — content definitions and pack delivery

`ContentModule` now resolves external `content/` and `content-packs/` directories through the captured storage scope, preserving LIVE paths and separating TEST session directories. Added a focused path test, not run. The resource-pack code currently contains manifest/archive builders only; no first-party player/client delivery API call or proxy publication integration was found in the inspected source. This does not establish Bedrock/Geyser delivery support or isolate third-party delivery paths. The resource-pack/client-delivery boundary remains UNVERIFIED.

## FND-04AW — first-party module fail-closed inventory

Corrected module guards to use `ModuleContext.markBlocked()` instead of returning as though enable succeeded. Added early TEST blocks for the previously unguarded player/world-facing modules: UI/HUD, item identity/equipment mastery, combat/encounters, sleeves/abilities, builds/skills/professions, mob profiles/behaviour, movement/aerial traversal, vehicles, vitality, starter kits, majority sleep, Explorer and placeholders. The guards execute before service construction, listener registration and scheduled tasks. Platform detection remains read-only; Content and Audit are scope-aware. This is not an activation approval and no isolation status was promoted. The central TEST barrier remains.

## FND-04AX — shared diagnostic log and bootstrap inventory containment

Scoped diagnostic report files alone were insufficient because `DiagnosticService` also emitted detail/recovery messages to the global server logger. TEST scope now suppresses those detailed logger writes while retaining the session report. `Platinum` emits only a generic report-updated message. Scope capture now precedes data-directory preparation, and TEST skips LIVE legacy data-directory migration. Plugin inventory and legacy adapter scanning are skipped in TEST. A focused no-shared-logger test was added but not run. Host, Paper, Geyser, third-party and other direct logger/file access remain outside this guard; the relevant isolation entries stay UNVERIFIED.

## FND-04AY — explicit registry boundaries

The isolation registry now separately tracks external content/custom packs and module-registry/feature-readiness lifecycle. Both are UNVERIFIED by default and covered by the initial-blocker test. Added a ModuleRegistry lifecycle regression proving an intentionally blocked module is reported BLOCKED and its tracked resources are rolled back exactly once. Tests are authored but not run; the activation barrier remains.

## FND-04AZ — diagnostic scope consistency and shared-log containment

A nullable diagnostic collector could previously cause `ModuleContext.registerListener()` to create a default LIVE collector even when the context held a TEST scope. The context now creates a scope-matched fallback collector and rejects a collector with a different scope. `AuditLogService` also validates scope agreement and suppresses direct logger fallbacks for TEST. Content-definition and content-pack loader details are routed through a non-parenting logger to session-scoped diagnostics instead of the shared server log. Tests cover fallback scope and mismatch rejection, but are not run. Third-party loggers, Bukkit/Paper/Geyser host logs and direct external file access remain outside these first-party safeguards.

## FND-04BA — all JavaPlugin resource copies blocked in TEST

The earlier `saveResource` guard blocked only root `config.yml`, leaving other shared LIVE files potentially targetable. `Platinum.saveResource()` now rejects all JavaPlugin resource copies in TEST because the inherited API always writes under the normal plugin data folder. The guard also rejects calls before scope capture; LIVE delegates unchanged. Updated focused test covers TEST, LIVE and missing-scope behavior, not run. Future test resources require an explicitly scoped and path-safe copy implementation.

## FND-04BB — core diagnostic fallback consistency

The optional diagnostic dependency in `ConfigurationEngine` and `ModuleRegistry` could have allowed fallback diagnostics to use LIVE storage or the shared logger. Both now create fallback collectors with their captured immutable scope and reject mismatched collectors. `ModuleContext` uses the same rule. The TEST activation barrier in `ModuleRegistry` remains in force. No dedicated test for these new constructor paths was added or run.

## FND-04BC — shutdown configuration boundary

Shutdown no longer attempts a guarded server-wide config save under TEST scope. It records an informational session diagnostic and leaves the shared LIVE config untouched. LIVE save behavior is unchanged; the lower-level `ConfigurationEngine` and `JavaPlugin` mutation guards remain defense-in-depth. No test/build/runtime verification performed.

## FND-04BD — explicit player/world gameplay boundaries

Expanded the fail-closed registry with 11 module-specific boundaries covering HUD/preferences, item identity/PDC, combat, abilities/movement, mob AI/entity metadata, health/attributes, world time/weather/sleep, vehicles, starter-kit delivery, placeholders and plugin migration/shutdown writers. Every new entry starts UNVERIFIED and is asserted in the registry test. No isolation status was promoted; test not run.

## FND-04BE — detached config snapshot test

The Test Mode config-copy operation is now a small testable helper. A focused regression test mutates the detached YAML object and asserts the loaded LIVE config remains unchanged while defaults remain available in the detached copy. Test not run. This does not establish direct plugin-caller or filesystem isolation.

## FND-04BF — setup draft failure logs

The TEST-scoped setup wizard now routes draft-store `IOException` evidence through the session-scoped diagnostic collector instead of writing raw filesystem details to the shared server logger. LIVE logging is unchanged. The owner-facing error remains generic. No runtime/test verification performed.

## FND-04BG — diagnostic report failure logging

A report-write failure could still leak TEST filesystem details through the shared server logger. `Platinum.writeDiagnosticReport()` now records a generic error in session-scoped diagnostics when in TEST; LIVE retains its existing detailed log behavior. No tests/runtime verification performed.

## FND-04BH — owner-visible Test Mode readiness status

Added a safe synthetic catalogue entry `testmode.isolation` in the diagnostics category. It reports BLOCKED/CRITICAL and the count of unverified source-defined boundaries, while explicitly disclosing that assessments are not yet durable or connected to an owner approval workflow. No action or private diagnostic details are exposed. Catalogue test updated, not run; the global activation barrier remains.

## FND-04BI — scope-aware convenience constructors

Convenience constructors that accepted a Platinum plugin instance previously selected LIVE unconditionally. They now inherit `Platinum.storageScope()` for ModuleRegistry, ConfigurationEngine, AuditLogService, RewardsManager and TombstoneService. MechanicsManager also refuses TEST construction. This prevents an accidental LIVE-default path from being created by a first-party service constructor. Path-only stores and arbitrary third-party filesystem/API callers remain outside this guarantee; the external-caller boundary stays UNVERIFIED. No tests/runtime performed.

## FND-04BJ — public component constructor boundaries

Known public constructors for the default Platinum API facade, Atlas command, Feedback Centre, player inventory menu and player quality-of-life listener now reject TEST scope directly. This complements bootstrap skips and reduces bypass by direct third-party construction. It is not a sandbox against arbitrary plugins, reflection, Bukkit APIs or path-only stores; the external caller boundary remains UNVERIFIED. No tests/runtime performed.

## FND-04BK — plugin-bound constructor scope inheritance

Plugin-bound convenience constructors now inherit Platinum's captured storage scope instead of defaulting to LIVE: PlayerProfileService, PlayerProfileStore, NativeEconomyProvider, PropertyService, ShopService, ForgeTransactionService and BossStewardshipLedger. ModuleContext convenience constructors also inherit scope; its redundant LIVE diagnostic fallback was removed. Explicit scope overloads remain authoritative. Path-only compatibility constructors cannot infer scope and must be passed a scope by any future TEST-capable first-party caller. The detached Test Mode configuration snapshot now clones Bukkit defaults and nested mutable values. Focused test updated, not run. No registry entry promoted.