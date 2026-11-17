# PlatinumBridge V2-01 — Consolidated Source Audit Part 9

**Date:** 2026-11-12  
**Repository:** platinumsoundz/PlatinumBridge  
**Branch:** work/batch-14-and-source-backlog-2026-11-12  
**Audited source commit:** a1cadf9e59ca3d38c501c9f62b69d0700898f309  
**Audit type:** consolidated static source, configuration, test-inventory and documentation reconciliation  
**Status:** source audit consolidated; runtime/build acceptance remains open

## 1. Scope and evidence boundary

This pass consolidates the remaining V2-01 audit areas: module lifecycle/resource ownership, service dependencies, command/menu/capability access, persistence/recovery, world ownership, platform/integration support, stale-document reconciliation and release acceptance.

The audit is read-only with respect to gameplay code. No Gradle build, JUnit execution, Paper/Bedrock runtime, MineKeep action, deployment, merge or player-data/configuration mutation was performed. Test classes listed below are authored evidence only, not proof that tests pass.

Evidence was read from the current V2 branch at the audited source commit above. Where older audit documents describe earlier commits, their statements are treated as historical unless rechecked against current source.

## 2. Consolidated findings

### 2.1 Module lifecycle and resource ownership

**Confirmed foundations**
- `ModuleRegistry` validates IDs, rejects duplicate/late registration, resolves dependencies, detects dependency cycles, skips disabled modules, blocks modules whose dependencies are unavailable, and starts modules in dependency order.
- Modules shut down in reverse actual startup order.
- A module that fails startup has its tracked resources rolled back without preventing independent modules from starting.
- `ModuleContext` provides tracked listener registration, scheduled tasks and closeable resources.
- Listener registration uses the guarded event registrar; scheduled tasks use a task failure gate.
- `ResourceCleanup` closes all tracked resources in reverse order and continues after individual cleanup failures.
- `TradeModule` explicitly blocks itself unless persistent escrow has passed staging acceptance.

**Important limitations / risks**
- The lifecycle contract only protects resources registered through `ModuleContext`. A listener, task, repeating runnable, service or external resource created directly by a module can escape automatic cleanup.
- Some legacy managers and global entry points are constructed/registered outside the module registry. These include the command/menu roots and older manager/event paths already identified in Part 1. They require their own explicit shutdown and module-readiness routing.
- Several modules use nested gameplay switches after module startup. A loaded module can therefore register some resources while its actual gameplay switch is false. This is not inherently wrong, but diagnostics must distinguish module state from feature readiness.
- A service lookup/import is not automatically a declared module dependency. The dependency graph must be checked against actual service calls, not just each module's declared list.
- Module disable/re-enable at runtime is not established as a supported operational workflow. Treat module toggles as startup configuration unless runtime reconfiguration is separately implemented and tested.
- No complete proof exists yet that all 33 module classes use the context for every listener/task/closeable they own.

**Required acceptance**
1. Every module resource is registered with its context or has a documented global owner and shutdown path.
2. A deliberately failing module leaves no listener, task, entity marker, file handle or service registration behind.
3. Disabling a module prevents all its player actions, rewards, listeners and scheduled work, including alternate command/menu/NPC routes.
4. A dependent module reports the exact blocked dependency and does not partially expose unusable actions.
5. Shutdown is safe when called twice and continues after one resource fails to close.
6. No module is advertised as playable solely because its lifecycle state is ENABLED.

### 2.2 Dependency graph and modularity

The 33-module inventory and declared dependencies are documented in Part 5. The most important dependency design questions remain:
- Quests currently depends on profiles, combat, community, properties and spawn-village. Some objective adapters may be optional; avoid disabling the entire quest journal because an unrelated optional world/social system is off.
- Marketplace depends on community as well as economy. Confirm whether community is required for core listing/settlement or only seller/social metadata.
- Movement abilities depend on UI. Gameplay should ideally remain usable if presentation is disabled, with feedback degraded gracefully.
- Forge depends on skills. Determine whether skills are essential to all upgrades or only mastery bonuses.
- Trade declares no module dependencies despite its multi-party inventory workflow. It must declare and validate its actual dependencies before ever being enabled.
- Explorer and mob modules have no declared dependencies. Verify their actual use of profiles, content, world context and scheduler services.
- A future module dependency declaration should distinguish **required services** from **optional integrations/objective adapters**.

**Required acceptance:** automated dependency graph tests cover missing IDs, disabled dependencies, cycles, startup exceptions, optional adapters and reverse-order shutdown. Setup diagnostics explain the impact before an administrator disables a dependency.

### 2.3 Command, menu, NPC and permission routing

**Command surface**
- `plugin.yml` declares `/platinum`, `/menu` and `/atlas`.
- `PlatinumCommand` contains the broad subcommand router previously inventoried in Part 3.
- `plugin.yml` usage/help text is shorter than the actual router surface.
- No tab-completion implementation was identified in the inspected root command class. A repository-wide completion provider should be explicitly confirmed before this is labelled a definitive absence.
- Command roots and menu listeners are registered globally from bootstrap rather than owned by individual optional modules.

**Permission foundation**
- `CapabilityService` is an allowlist mapping capability IDs to Bukkit permission nodes.
- Unknown capability IDs fail closed.
- The standard registry separates admin, moderator and developer capability groups.
- `plugin.yml` defines admin/developer as operator-default, moderator sub-capabilities as false by default, Atlas access as true, and VIP as a non-staff reward/cosmetic flag.

**Menu surface**
- `PlatinumMenu` remains a very large central inventory router.
- It includes player, progression, world, community, economy, utilities and developer pages, alongside numerous subpages.
- The menu source still contains Sleeve-specific constants and handlers even though Sleeves is excluded from V2 and the module is disabled. Preserve prototype source/data, but the player-facing routes must be hidden/blocked in a separately reviewed cleanup.
- A visible menu icon is not proof that its target module/service is ready.
- A global menu listener can remain active when individual gameplay modules are disabled; each action must resolve module state, feature gate, world ownership, capability and service availability at click time.

**Unfinished security matrix**
The complete per-action matrix still needs a line-by-line pass across every command and menu handler. The required columns are: action ID, entry point, service owner, module dependency, feature gate, world/provider ownership, capability ID, permission node/default, player/console policy, target scope, confirmation, transaction/idempotency rule, audit event and failure feedback.

**Required acceptance**
- Every action uses the same service method and policy regardless of command, Nether Star, NPC, sign or future API entry point.
- Service methods enforce sensitive permissions and ownership; UI-only checks are insufficient.
- Disabled, blocked, locked, unconfigured, unsupported and permission-denied states are distinguishable.
- Moderator access never implies admin/developer access.
- All mutation actions have confirmation where destructive or financially significant, and produce audit evidence.
- No Sleeve routes are visible to ordinary players while that project is on hold.

### 2.4 Persistence, transaction safety and recovery

**Strong existing foundations**
- Player profiles use UUID-scoped files, bounded YAML, primary/backup recovery, temporary writes, atomic moves where available, and symlink/unsafe-path checks.
- Economy uses a checksummed append-only write-ahead journal, transaction IDs, idempotency, bounded records, forced writes, torn-tail repair and fail-closed handling for complete corruption.
- Marketplace, community, moderation, property and shop persistence include bounded files, temporary/backup paths and recovery handling.
- Event Director and reward transaction storage use versioned/bounded state and recovery helpers.
- Atlas waypoint/discovery/reward storage has bounded records and dedicated persistence helpers.
- Multiple authored JUnit test classes cover profile, economy, marketplace, shop, community, moderation, property, reward transactions, Atlas, config and module cleanup.

**Remaining system-level risks**
- Many stores are synchronous file operations. `PlayerProfileStore` explicitly documents that calls must remain on the server thread until an asynchronous storage adapter exists. Large files or slow storage can therefore affect tick performance.
- Atomic rename/replace support varies by filesystem; fallback behaviour and power-loss durability must be tested on supported hosts.
- Per-file safety is not the same as cross-file transaction atomicity. A feature touching profile + economy + inventory + mailbox must have a transaction/recovery protocol spanning all of them.
- The existence of a journal does not prove every caller handles duplicate retries, partial success, restart recovery and concurrent requests correctly.
- Shop, marketplace, property, community and profile ledgers need a unified crash-point matrix and repeated restart drills.
- Atlas points are intentionally a separate world/profile/player-scoped discovery score, not the shared currency. They must not be presented as spendable money unless a future design explicitly converts them through the central economy.
- File bounds and record caps need operational maintenance/archival policies before servers accumulate long-running histories.

**Required acceptance**
1. For every store: missing file, malformed primary, valid backup, malformed backup, truncated temp, symlinked parent, oversized file, disk-full, permission denied and interrupted atomic move are covered.
2. For every multi-store transaction: crash before prepare, after prepare, after debit, after item escrow, after delivery, before receipt and after receipt is tested.
3. Retrying the same request never duplicates currency, items, rewards, listings or mail.
4. Concurrent requests cannot overspend, double-claim, double-settle or race inventory changes.
5. All writes have bounded inputs and predictable retention/maintenance behaviour.
6. Large persistence operations do not block the Paper main thread beyond an agreed budget; async boundaries never access Bukkit state unsafely.
7. Recovery is observable, produces an audit record and never silently discards valid player data.

### 2.5 Trade readiness

The trade module is intentionally disabled because `core.trade.escrow-verified` is false. The service source has a durable escrow ledger and delivery markers, but its own documentation states that currency is excluded because the economy did not yet have an atomic two-account trade operation at the time of implementation.

Do not treat the existence of `TradeEscrowLedger` as release readiness. Keep the module blocked until:
- item escrow is verified across disconnect/restart/dupe attempts;
- both players' inventories are reconciled before and after commit;
- both sides explicitly confirm the same immutable offer revision;
- cancellation, timeout, plugin shutdown and player disconnect return items exactly once;
- no GUI close or inventory drag can bypass escrow ownership;
- a future currency exchange uses one atomic multi-account economy transaction, not sequential debits/credits;
- permissions, player blocking, distance/world restrictions and audit receipts are complete.

### 2.6 World profiles and feature ownership

**Confirmed**
- World context is resolved fresh from the player's current world; the resolver intentionally has no player/session cache.
- Feature ownership resolution is most-specific-first: world, player/event scope, profile, then server.
- Missing ownership is empty and callers are instructed not to guess a provider.
- `ModuleContext` native-feature guards return false unless Platinum is explicitly assigned as provider.
- The current configuration audit found fallback profile `legacy`, no explicit world assignments and no feature-ownership rules.

**Implication**
This is a safe migration default for an existing server, but many native gameplay features will not be active until an owner deliberately configures the target world. A first-run setup wizard must preview and confirm ownership, not silently take over worlds.

**Required acceptance**
- World assignment changes are previewed, confirmed, backed up and audited.
- Exact world keys, not display names alone, are used.
- Ownership conflicts with external providers are surfaced.
- World changes, teleport, respawn and reconnect resolve fresh policy.
- No feature bypasses world border, protected region, dimension, safe-landing or world-specific progression rules.

### 2.7 Java/Bedrock and external integrations

**Confirmed foundation**
- Platform identity is provider-neutral and safely returns UNKNOWN when no provider can establish the client's platform.
- Optional identity providers are isolated; failures do not block login.
- Plugin inventory and legacy adapter inspection are read-only and isolated.
- ViaVersion observation is not equivalent to Bedrock identity or UI translation.
- Java/Bedrock resource-pack metadata/manifest generation exists in source, but does not establish full asset, interaction or UI parity.

**Not established**
- No complete native Bedrock Forms adapter or verified Geyser/Floodgate runtime bridge was confirmed.
- No full LuckPerms, Vault, WorldGuard, CoreProtect, Citizens, PlaceholderAPI, Discord or proxy/network adapter suite was confirmed by this audit.
- No cross-server authoritative profile/economy/friends/party/guild/event service was confirmed.
- No Folia/region-threaded compatibility claim is supported by this audit.

**Required acceptance**
- Every UI action has a Java inventory route and a documented Bedrock fallback or explicit unsupported label.
- Platform detection is sourced from an installed, tested provider; never inferred from usernames.
- Optional adapter absence/failure leaves native core safe and reports a clear status.
- Third-party data ownership and conflict precedence are explicit.
- Geyser/Floodgate, proxy and multi-server support are tested on an actual staging topology before being advertised.
- Folia remains unsupported/unverified until region-threading and entity/chunk access are deliberately audited.

### 2.8 Command/menu/NPC feature readiness and content access

NPCs, signs, commands and the Nether Star should be alternate entry points, not separate implementations. Current dialogue and spawn residents are partial foundations, not a complete reusable NPC framework. No generic NPC navigation/schedule/behaviour framework is confirmed.

Future action routing must support:
- one action ID and one authoritative service call;
- source context (menu, command, NPC, sign, API);
- module/feature readiness;
- capability and target permission;
- world/provider ownership;
- input validation and confirmation;
- audit and user-facing outcome.

### 2.9 Reconciliation of older audit documents

The following documents remain useful as historical/source-specific evidence but are not the canonical V2 roadmap:
- `PLAYER_DATA_AND_UI_AUDIT.md`
- `CONFIG_AND_FEATURE_MAP.md`
- `DEPENDENCY_AND_SOURCE_REGISTER.md`
- `MENU_ACTION_MATRIX.md`
- `GAMEPLAY_FEATURE_CHECKLIST_AUDIT_2026-11-12.md`
- `MASTER_FEATURE_GAP_REGISTER.md`
- `INTEGRATION_CAPABILITY_MATRIX.md`
- `LEGACY_PLUGIN_FEATURE_PARITY_AUDIT.md`

The V2 Universal Platform Plan and V2 Feature Register govern future scope. Older statements that narrow the product to an earlier sword/sleeve concept or include The 5 Sleeves as a future product mode are superseded. Preserve historical findings, dates and source baselines; do not erase them. Where an older status conflicts with current evidence, mark it stale and point to the newer V2 audit part.

## 3. Consolidated V2-01 feature readiness summary

| Area | Current source assessment | Must happen before release |
|---|---|---|
| Module lifecycle | Foundation implemented (unverified) | Audit every module resource; failure/disable/re-enable acceptance |
| Module dependencies | Declared graph exists | Validate actual service dependencies and optional adapters |
| Profiles/progression | Substantial source foundations | Main-thread I/O strategy, migration/restart and gameplay acceptance |
| Character builds/skills | Implemented foundations (unverified) | Full player journeys, award sources and save/restart tests |
| Professions | Partial | Real loop for every advertised profession and anti-farm review |
| Items/equipment | Identity foundation; feature breadth partial | Canonical lifecycle across craft, upgrade, trade, shop, mail and collection |
| Survival | Substantial but partial | Per-feature/world acceptance, balance, persistence and performance |
| Mobs/encounters | Scaling/encounter foundations | Complete archetypes, behaviours, loot, ecology and task cleanup |
| Quests/dialogue | Starter foundation | Authored campaigns, branching state, reset/reward recovery |
| NPCs | Partial guide/service residents | Reusable NPC framework and all access-route parity |
| Dungeons | Wave challenges only | Full room/instance lifecycle and reset/recovery |
| Exploration | Atlas bookmarks/discovery foundations | Platinum Wayfinder unlock/pay/return pipeline |
| Economy | Journalled native ledger foundation | End-to-end crash/concurrency tests and main-thread performance |
| Shop/marketplace | Significant transaction source | Full staging restart, dupe and concurrency acceptance |
| Player trade | Explicitly gated | Escrow verification; currency excluded until atomic transfer exists |
| Community/social | Significant foundations | Friends/blocking/DM/party/guild complete journeys and recovery |
| Property/protection | Claim/property foundation | Rollback, trust, region integration and full safety acceptance |
| Spawn/onboarding | Village editor foundation | First-run wizard, three spawn modes, preview and rollback |
| Events | Event Director foundation | More event content, reversible world state and recovery |
| Vehicles/adventure | Source exists but gated | Separate gameplay and safety acceptance before enablement |
| HUD/UI | Significant source | Menu click-through, channel arbitration, accessibility and Bedrock parity |
| Admin/security | Capability foundation | Complete per-action permission matrix and operational recovery |
| Developer API/content packs | Partial internal content registry | Stable versioned public contracts and pack validation/distribution |
| SQL/multi-server/Folia | Not established | Separate architecture and compatibility decisions |

## 4. V2-01 exit checklist

V2-01 is **not fully release-verified**. The static audit can be consolidated, but the following remain explicit acceptance gates:

- [ ] Every feature row in the V2 master catalogue has exact source/config/test evidence and an acceptance test.
- [ ] Every registered module's listeners, tasks, services and closeables are accounted for.
- [ ] Every command/menu/NPC/sign action has a capability/readiness/ownership mapping.
- [ ] Every persistent store has failure-mode coverage and bounded retention policy.
- [ ] Every multi-store transaction has crash/retry/concurrency acceptance.
- [ ] Java/Bedrock support is stated per feature, not as a blanket plugin claim.
- [ ] Optional adapter matrix is verified against actual installed integrations and staging tests.
- [ ] Stale audit documents are cross-linked and their superseded claims clearly labelled.
- [ ] No unfinished feature is presented as available merely because a menu page or config key exists.
- [ ] Build/JUnit checks are run only when the Owner authorises the separate verification phase.
- [ ] Disposable Paper staging and Java/Bedrock acceptance are completed before any live-server proposal.
- [ ] MineKeep installation, deployment, merge, migrations and live changes receive separate explicit approval.

## 5. Next phase recommendation

After the Owner authorises verification, use a disposable staging server to run the existing unit suite and build first, then a structured feature acceptance plan. Do not expand feature scope while foundational failures remain. The first practical staging gates should be: plugin startup/module state report; profile save/restart; economy journal/recovery; shop/marketplace settlement; menu click-through; teleport interruption/safe landing; quest/dungeon reward idempotency; shutdown cleanup; and Java/Bedrock route parity.

## 6. Final audit statement

This consolidated pass maps the principal remaining architectural, lifecycle, access-control, persistence, world-ownership and compatibility risks. It does not certify the plugin as build-clean, test-passing, Paper-runtime safe, Bedrock-compatible or ready for MineKeep. V2-01 should be recorded as **static audit consolidated; verification gates outstanding**, not as a completed release audit.
