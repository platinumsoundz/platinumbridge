# PlatinumBridge V2-01 — Source-to-Feature Audit (Part 1)

**Audit date:** 2026-11-12  
**Reviewed branch:** `work/batch-14-and-source-backlog-2026-11-12`  
**Reviewed source head:** `fb02d43b740dc8f588bd5e37e89976b6fa990445`  
**Audit status:** IN PROGRESS — repository/module/bootstrap inventory and first cross-cutting findings only  
**Method:** Read-only GitHub source and documentation inspection. No source code was changed, and no Gradle build, tests, Paper startup, live-server operation or MineKeep action was performed.

## 1. Executive result

The repository already contains a substantial first-party gameplay foundation. It is not an empty plugin or merely a collection of planned features. However, the current source is a transitional platform: a newer module system coexists with older managers, commands, event registration and UI flows. Some features are deliberately gated, some have only service/coordinator foundations, and some V2 catalogue families have no dedicated implementation module yet.

The correct status is therefore **mixed: implemented foundations, partial journeys, missing systems and unverified runtime behaviour**. This audit does not promote any feature to Build Verified, Runtime Verified or Feature Verified.

## 2. Repository inventory at the reviewed commit

| Inventory item | Observed |
|---|---:|
| Tracked repository files | 729 |
| Main Java source files | 248 |
| JUnit test classes | 120 |
| First-party module implementation classes | 33 (plus the shared module interface) |
| Modules registered in `Platinum.onEnable()` | 33 |
| Top-level plugin.yml commands | 3 (`platinum`, `menu`, `atlas`) |

These are repository inventory counts, not a measure of feature completeness or test success.

## 3. Registered module inventory

The following 33 module IDs are explicitly registered through `ModuleRegistry.registerSafely` in `Platinum.java`:

| Group | Registered modules |
|---|---|
| Core identity and foundations | `profiles`, `content`, `items`, `platform`, `abilities`, `ui`, `audit`, `admin`, `placeholders` |
| RPG and progression | `skills`, `character-build`, `progression-gameplay`, `professions` |
| Combat and world threats | `combat`, `mob-profiles`, `mob-behaviours`, `survival` |
| Economy and player activity | `economy`, `shop`, `forge`, `trade`, `marketplace` |
| World, community and content | `spawn-village`, `quests`, `community`, `properties`, `adventure`, `vehicles`, `explorer` |
| Movement and presentation | `movement-abilities`, `aerial-traversal`, `hud` |
| Deferred prototype | `sleeves` |

**Important:** a registered module is not proof that every feature within that family is complete. Some modules contain multiple independently gated features; some service classes are not exposed as a dedicated module.

## 4. Confirmed architecture findings

### 4.1 Module lifecycle foundation — implemented in source, verification pending

Evidence:
- `src/main/java/com/platinum/core/module/ModuleRegistry.java`
- `src/main/java/com/platinum/core/module/PlatinumModule.java`
- `src/main/java/com/platinum/core/module/ModuleContext.java`
- `src/main/java/com/platinum/core/module/ResourceCleanup.java`
- `src/main/java/com/platinum/core/module/TaskFailureGate.java`

Observed capabilities:
- Stable module IDs and duplicate-ID rejection.
- Declared dependency graph, topological startup order and cycle detection.
- Disabled modules are skipped before their `enable()` method runs.
- Missing/disabled dependencies block dependent modules with a reason.
- Failed or intentionally blocked module startup triggers cleanup.
- Module context tracks listeners, tasks and other closeable resources for reverse-order cleanup.
- Module shutdown follows reverse startup order.
- Repeating task failures are isolated and the failing task is cancelled.

Remaining audit:
- Verify every module declares its real dependencies rather than relying on an empty default.
- Verify every listener/task/storage resource is registered through its module context or otherwise cleaned up.
- Find global listeners/tasks and command routes that bypass module ownership.
- Confirm module-level configuration covers all 33 IDs and that disabled modules leave no reachable UI or command actions.
- Confirm module health state and readiness are visible to players/admins without presenting a blocked feature as usable.

### 4.2 Module toggles and feature toggles — present, but configuration ownership is layered

Evidence:
- `ModuleRegistry.enableAll()` reads `core.modules.<module-id>.enabled`.
- `src/main/resources/config.yml` contains explicit module entries for the registered module IDs.
- Several modules also have separate feature switches, such as `core.adventure.enabled`, `core.vehicles.enabled`, `core.dungeons.enabled`, `core.professions.enabled`, `core.hud.enabled`, movement switches and shop/forge sub-features.

Important distinction:
- A module toggle controls whether the module starts.
- A feature toggle controls whether a feature inside an enabled module is ready/active.
- Both layers must be reconciled in the UI, setup wizard, dependency display and diagnostics. A green module state must not imply every internal feature is available.

Known deliberate gates in the current configuration:
- `core.modules.sleeves.enabled: false`.
- `core.modules.trade.enabled: false`, with escrow verification also false.
- `core.modules.vehicles.enabled: false` and vehicle feature gates false.
- Adventure, dungeon, forge-upgrade, gathering-chain and other sub-features include separate off switches.
- These settings are not evidence of defects; several are intentionally held pending safe acceptance.

### 4.3 World profiles and feature ownership — foundation exists; default assignments are empty

Evidence:
- `WorldProfileConfiguration`, `WorldProfileRegistry`, `WorldProfileContextResolver`.
- `FeatureOwnershipRegistry`, `FeatureOwnershipService`, `FeatureOwnership`, `FeatureProvider`.
- `ModuleContext.isPlatinumFeatureEnabled(...)`.

Observed default:
- Fallback world profile is `legacy`.
- The configured world assignments are empty.
- `core.feature-ownership` is empty.
- The module context's native feature guard returns false when no explicit Platinum ownership rule exists.

Implication:
- The architecture can separate legacy-owned and Platinum-owned behaviour, but the current default configuration does not automatically assign existing worlds to Platinum ownership.
- V2-01 must map every feature that uses this guard, document the safe activation path and ensure the future setup wizard makes ownership choices understandable.
- Do not mass-assign live worlds or change ownership as part of this audit.

### 4.4 Bootstrap still contains transitional non-module systems

Evidence in `Platinum.java`:
- `MechanicsManager` is initialized through a separate guarded legacy startup stage.
- `RewardsManager` is constructed outside the module registry.
- `EventsRegister` registers the event collection outside individual module contexts.
- `PlatinumCommand`, `PlatinumMenu` and `TeleportCountdownService` are wired outside the 33 registered gameplay modules.
- Runtime health monitoring is a separately owned scheduled service.

Implication:
- The plugin is not yet fully module-isolated. Disabling one module may not disable all legacy listeners, command paths or related event handling.
- The next audit pass must trace every legacy handler and event registration to an owning module or explicitly documented shared core service.
- Avoid removing old handlers until a replacement passes behaviour and data-parity checks.

## 5. Player access, commands and UI findings

### Commands
`plugin.yml` declares three top-level commands:
- `/platinum` — main player menu and a large subcommand surface for diagnostics, admin, economy, marketplace, guild bank, trade, moderation, survival, events, progression, skills, abilities and settings.
- `/menu` — main menu.
- `/atlas` — World Atlas and personal waypoints.

The command root has many more subcommands than the three top-level declarations. V2-01 must enumerate all subcommands, permission/capability checks, tab completion, console/player behaviour and disabled-module responses.

### Menus
`PlatinumMenu` is a substantial multi-page inventory UI, with a main menu and player, progression, world, community, economy, utilities, developer, Atlas, adventure, companions, HUD, movement, quests, achievements, titles and other pages. It uses persistent item metadata for its Nether Star access key and protects the key against common inventory movement/drop paths.

Remaining audit:
- Match every menu slot/action to a real service, permission and module state.
- Identify placeholders, dead routes and unavailable/gated actions.
- Verify no inventory item can be lost, duplicated or overwritten through all click/drag/swap/death/respawn paths.
- Remove or hide 5 Sleeves-specific routes from the universal player journey while preserving historical prototype code safely.
- Confirm all UI routes are safe for Java and Bedrock clients.

### HUD
A dedicated `HudModule` exists and exposes configuration/controls for sidebar, nameplates, health, mob tracker, boss bars and action bars. This supersedes older source-audit statements that said no central HUD implementation existed. Those historical documents must be marked stale or updated after the complete channel-by-channel audit; do not assume the new module owns every channel until each renderer is traced.

## 6. Persistence and transaction foundations

Confirmed source evidence includes:
- UUID-keyed `PlayerProfile` and `PlayerProfileStore`.
- Profile schema version checks, compatibility handling for older schemas, bounded file sizes, safe-path checks and backup recovery.
- Native economy service/provider with append-only journal, transaction IDs, idempotency checks, transfer outcomes and receipt history.
- Audit service/module and profile reward transaction abstractions.
- Dedicated persistent stores/ledgers for several domains (community, properties, marketplace, shop, Atlas, event director and others).

Still unconfirmed by this source inventory:
- A single consistent asynchronous persistence policy for every store.
- Full backup scheduling, off-server backup and restore drills.
- End-to-end crash/restart guarantees for each multi-step item/currency/reward workflow.
- Cross-module atomicity for rewards that combine profile progression, currency and item delivery.
- Full migration coverage for every current and future schema.

## 7. V2 catalogue families with no dedicated registered module yet

The following families do not appear as standalone registered modules in the 33-module bootstrap, even though some related helper classes or partial workflows exist:

| V2 family | Source observation | Initial classification |
|---|---|---|
| NPC framework and service hub | Dialogue graph and starter-village NPC-related code exist; no dedicated NPC module/service family is registered in the bootstrap inventory. | Partial / audit dialogue and interactions |
| Dungeon/instance engine | Dungeon run/challenge coordinators exist and are used by other workflows; no dedicated dungeon module ID appears in the 33-module list. | Partial; isolated instance lifecycle not confirmed |
| Party/friends/social graph | Community/party-related rules and group workflows exist; a complete friends/blocking/private-chat/party service journey is not established by this inventory. | Partial |
| World generation and lifecycle | World/profile APIs and spawn template support exist; no dedicated world-generation/reset module is registered. | Missing/adapter candidate pending deeper audit |
| Cross-server/network layer | Platform identity abstraction exists; no complete proxy/network service module or durable cross-server coordination layer is confirmed. | Missing/adapter candidate |
| Public extension/content-pack developer platform | Content definitions/loader/registry exist; no complete versioned public module API, developer packaging/signing/distribution toolchain is confirmed. | Partial |
| Towns/nations/factions/territory wars | Guild/community/property foundations exist; complete settlement/nation/faction lifecycle is not confirmed. | Partial / missing sub-systems |
| Advanced anti-cheat and packet protection | No dedicated native anti-cheat module is registered; specialist providers should remain optional adapters. | Adapter candidate |
| First-run server setup wizard | Spawn village and configuration foundations exist; no complete interactive multi-mode setup wizard is confirmed. | Missing/partial |
| Full server-mode templates | Shared foundations exist; complete Skyblock, Prison, OneBlock, minigame and creative mode packages are not confirmed. | Content-pack/future module work |

These are first-pass classifications. V2-01 must inspect all relevant source before a final missing/partial decision is recorded.

## 8. Cross-document inconsistencies discovered

- `docs/PLAYER_DATA_AND_UI_AUDIT.md` describes an older UI baseline and says no central action-bar/title/boss-bar owner was found. The current branch now contains `HudModule`; update the old audit with a dated supersession note after verifying each channel.
- `docs/CONFIG_AND_FEATURE_MAP.md` includes historical command/menu observations that predate the current `PlatinumCommand` and `PlatinumMenu` wiring.
- `docs/DEPENDENCY_AND_SOURCE_REGISTER.md` records a different historical branch/commit. Its dependency/provenance facts need to be rechecked against the active V2 branch before being treated as current.
- Historical references to a Sleeve prototype remain in profile schemas, command handling, menu pages and the disabled module. These are residual implementation references, not approval to expand The 5 Sleeves.

## 9. Immediate V2-01 follow-up audit queue

1. Trace every command/subcommand, permission/capability, menu route and module readiness condition.
2. Build a listener/task/command ownership matrix, including legacy managers and event registration outside ModuleContext.
3. Inspect every registered module's declared dependencies and feature-level gates.
4. Audit each persistence store, schema, migration, backup and recovery path.
5. Complete feature-by-feature status for RPG, combat, items, professions, survival, mobs, quests, travel, economy, social, property, spawn, events, UI, admin and integrations.
6. Complete Java/Bedrock support matrix; pack-manifest code alone is not proof of Bedrock gameplay/UI compatibility.
7. Reconcile old audit documents and attach exact source/test evidence to the V2 Feature Register.
8. Keep all unknowns explicitly marked; do not run builds/tests or change live services without a separate approval.

## 10. Safety and approval boundary

This is a read-only source audit. It does not authorise:
- Gradle build or test execution.
- Paper server startup or player acceptance testing.
- Feature activation or world ownership changes.
- Live MineKeep installation/configuration/data changes.
- Removing legacy handlers or prototype code.
- Branch creation, merging, release or deployment.

**Part 1 conclusion:** the modular architecture and several important gameplay/data foundations are present. The largest architectural issue to resolve before broad feature expansion is the transitional ownership boundary between the 33 modules and the legacy bootstrap. The largest product gap is the number of V2 families that currently exist only as partial helpers or planned modules rather than complete, discoverable player journeys.
