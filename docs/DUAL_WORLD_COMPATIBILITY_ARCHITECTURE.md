# Dual-world and gradual legacy compatibility architecture

**Status:** Architecture foundation implementation in progress — runtime gameplay ownership remains unchanged  
**Branch:** `architecture/dual-world-legacy-compatibility`  
**Base:** `feature/standalone-core`  
**Owner decisions incorporated:** dual-world strategy; gradual legacy-plugin replacement; read-only/change-by-change approval.

## 1. Purpose

PlatinumBridge must support an existing established Minecraft world and a separate Platinum-native world on the same Paper server installation, using one PlatinumBridge JAR. The existing world and its builds, player experience and required legacy-plugin behaviour must be preserved while the new world can adopt native Platinum systems.

The migration is gradual. Existing plugins remain installed and operational while their required features are assessed, adapted, replaced and tested. A legacy plugin is not disabled, removed, reconfigured or bypassed automatically.

This document defines the architecture and acceptance sequence. It does not authorise runtime changes, live-server changes, world migration, plugin retirement, deployment or merge.

## 2. Confirmed product rules

1. **One installation, two world profiles.** The existing world uses a Legacy profile; the new world uses a Platinum-native profile.
2. **Preserve existing content.** Do not reset, regenerate, move, rename, modify or otherwise migrate the old world as part of initial setup.
3. **Separate progression by default.** Inventories, player progression, jobs, skills, economy balances, discoveries, quests and world-specific settings are isolated between profiles unless a future explicit decision opts a particular feature into sharing.
4. **Shared identity, not shared state by accident.** A player UUID can identify the same person in both worlds, but identity does not imply shared inventory, currency, progression or permissions.
5. **Gradual replacement.** Legacy plugins stay active during assessment and migration. Each native replacement is tested before ownership is deliberately transferred.
6. **No duplicate feature owners.** For each feature and scope, exactly one provider is authoritative at a time. Compatibility adapters must not silently run a second economy, skill, combat or menu implementation alongside the legacy provider.
7. **Respect global plugin scope.** Some plugins are server-wide and cannot be safely isolated by world. The architecture must detect and document this; it must not pretend a per-world toggle can isolate a global plugin.
8. **Specialist protection remains external.** Keep mature protection, rollback and permission infrastructure such as WorldGuard, CoreProtect and LuckPerms unless a complete equivalent is proven and separately approved.
9. **Fail safely.** An adapter failure must not prevent unrelated Platinum-native modules from starting. A failed ownership transition leaves the previous provider authoritative.
10. **Approval gates remain explicit.** No merge, live change, plugin disable/removal, player-data conversion or deployment without individual Owner approval.

## 3. World profiles

A world profile is a named policy context attached to a configured world or world group.

| Profile | Intended use | Default feature policy |
|---|---|---|
| `legacy` | Existing world and its established gameplay | Preserve legacy providers and existing world behaviour; Platinum features are opt-in and non-conflicting |
| `platinum` | New world for native Platinum gameplay | Native Platinum providers may be enabled by feature; legacy providers remain available only where safe and deliberately selected |

A profile is configuration, not a separate plugin installation. One server process and one PlatinumBridge JAR coordinate both profiles.

### 3.1 World assignment

- World names/identifiers are mapped explicitly to a profile.
- Unknown worlds use a safe configured fallback; they must not silently inherit the Platinum profile.
- A world must not be assigned to two profiles.
- World profile resolution is performed centrally and exposed through a stable service contract.
- The profile is resolved from the player's current world for world-scoped gameplay actions.
- Cross-world travel must trigger a context refresh before the destination world's gameplay actions are allowed.
- If the profile mapping is invalid or unavailable, profile-dependent features fail closed rather than guessing.

### 3.2 Data isolation

Use a stable player UUID plus profile/world scope for data that is intended to differ by world. Examples include:

- inventory and equipment policy (subject to Paper/server inventory handling design);
- Platinum level, skills, professions and ability unlocks;
- economy wallet and transaction ledger;
- quests, achievements and rewards;
- World Atlas discoveries and exploration rewards;
- homes, warps and world-specific settings;
- cooldowns and feature-specific progression.

The data model must distinguish at least:
- **global identity:** UUID and minimal account metadata;
- **profile-scoped state:** state shared by worlds deliberately grouped into the same profile;
- **world-scoped state:** state unique to an individual world;
- **server-global state:** genuinely global registries/settings, with explicit scope and ownership.

Do not copy legacy player data into native records merely because usernames match. Any conversion requires a source/target mapping, backup, idempotent migration, validation, rollback plan and separate approval.

### 3.3 Shared features

Cross-world sharing is opt-in per feature, not a global switch. A future shared feature must declare:
- what data is shared;
- which profiles/worlds participate;
- whether writes are global or scoped;
- how conflicting values are resolved;
- how rewards and transfers are protected against duplication;
- how the feature behaves when one profile is offline or unavailable.

## 4. Feature ownership and compatibility adapters

Each managed feature has a registry entry with:
- stable feature ID;
- scope: server, profile, world, player or event;
- selected provider: legacy plugin, Platinum-native, or explicitly external specialist;
- adapter ID and detected plugin/version (if applicable);
- availability/health status;
- data owner and persistence location;
- whether the feature is read-only, active or disabled;
- migration state and last validated version.

The ownership registry is the source of truth for PlatinumBridge decisions. It does not rewrite another plugin's configuration or disable its listeners. Resolution precedence is most-specific-first: WORLD, then the matching PLAYER or EVENT override when that context is supplied, then PROFILE, then SERVER. Missing rules remain unresolved.

### 4.1 Ownership states

1. **Observed:** plugin/version/API presence detected; no calls or behaviour changes.
2. **Read-only adapter:** PlatinumBridge can inspect or display data without becoming an authoritative writer.
3. **Legacy-owned:** the legacy plugin remains the authoritative provider; PlatinumBridge may expose a safe facade to other native modules.
4. **Native shadow/test:** native implementation runs only in an isolated test context or produces comparison results; it does not award or mutate live player state.
5. **Native-owned:** after acceptance and approval, PlatinumBridge becomes the sole authoritative provider for the selected scope.
6. **Retired:** legacy feature is no longer used for that scope, only after explicit approval and a rollback plan.

The transition from Legacy-owned to Native-owned is a deliberate operation, not an automatic consequence of installing or enabling PlatinumBridge.

### 4.2 Conflict prevention

- Do not register a native listener that duplicates a legacy reward/action while the legacy provider owns that feature.
- Adapters must be optional and isolated behind interfaces.
- Missing plugins, incompatible versions or adapter exceptions must be reported as integration health issues, not fatal core startup errors.
- A native feature may be enabled for the Platinum profile while a legacy provider remains authoritative in the Legacy profile only if the legacy plugin's actual scope permits that separation.
- If a plugin is server-global and cannot be scoped, it remains the single provider across both profiles until a safe configuration or replacement is proven.
- If ownership cannot be established confidently, the feature stays read-only/disabled in PlatinumBridge.

## 5. Scope compatibility matrix

Every candidate legacy plugin must be audited before it is assigned to a profile.

| Scope class | Meaning | Safe handling |
|---|---|---|
| World-aware | Plugin exposes documented per-world rules or APIs | May be configured differently per profile after tests confirm its actual behaviour |
| Context-aware | Plugin supports contexts such as world/group/player but has global core state | Use only documented contexts; test joins, teleports, respawns and offline actions |
| Server-global | One configuration/provider governs the whole server | Keep one provider for both profiles; do not claim isolation |
| Unknown | Scope or API behaviour has not been verified | Treat as global and preserve current behaviour until audited |

The audit records plugin name/version, configuration files, API availability, data format, event/listener behaviour, world-scope support, global side effects, performance impact and licence/provenance notes.

## 6. Candidate integration and replacement policy

Initial candidates, subject to source/config/version audit:

| Feature area | Legacy reference | Initial policy |
|---|---|---|
| Skills and progression | AuraSkills | Legacy-owned in old world; native implementation may be tested in the new world only if provider scope is safe |
| Economy/shop | Vault and EconomyShopGUI or other installed economy/shop provider | Identify the actual economy authority first; never run two wallets or duplicate transactions |
| Combat tags/rules | CelestCombat-Pro | Preserve current provider until native combat parity and logout/safe-zone tests pass |
| Mob levels | LevelledMobs | Keep existing provider where required; native mob profiles require bounded spawn, scaling and reward tests |
| Menus | DeluxeMenus | Preserve legacy menus; Platinum menus must not intercept or replace unrelated menu interactions |
| Homes/warps/utilities | EssentialsX | Retain required legacy utilities while native equivalents are built and tested |
| Permissions | LuckPerms | Keep as specialist permission authority; map Platinum capabilities through explicit permission checks |
| Placeholders | PlaceholderAPI | Optional interoperability only; internal Platinum placeholders remain native |
| Protection/history | WorldGuard/CoreProtect | Keep external; no replacement without proven claims, audit and rollback parity |
| Protocol/platform | ViaVersion, Geyser/Floodgate | Keep as infrastructure; Platinum remains server-authoritative and platform-aware |

The table is a review queue, not confirmation that every named plugin is currently installed or that any adapter already exists.

## 7. Shared service boundaries

Native modules should use versioned service contracts rather than directly calling each other's private implementation classes.

Required boundaries include:
- WorldProfileService — resolve profile and world scope;
- FeatureOwnershipService — provider selection, health and transition state;
- PlayerIdentityService — UUID identity and platform metadata;
- ProgressionService — profile/world-scoped XP, skills and professions;
- EconomyService — wallet scope, transaction IDs, idempotency and audit;
- PermissionService — capability checks with LuckPerms integration where available;
- UIService — central menu/HUD routing without taking ownership of legacy menus;
- DiscoveryService — World Atlas discoveries and anti-repeat reward records;
- AuditService — ownership changes, data migrations and privileged actions.

Contracts must define thread expectations, error handling, version compatibility and persistence ownership. No blocking database or file I/O may occur on the server tick thread.

## 8. World Atlas foundation

World Atlas is a future native service for discovering and recording:
- worlds, biomes and structures;
- caves, underground areas and points of interest;
- portals, dungeons, arenas and custom locations;
- first-discovery and collection progress.

Initial design constraints:
- no unbounded scan at server startup;
- no forced mass chunk generation;
- use bounded, incremental discovery/scan work with configurable budgets;
- respect world borders, protected regions and plugin protection APIs;
- store stable identifiers and coordinates, not only display names;
- make discovery rewards idempotent and profile/world scoped;
- never reveal protected or staff-private locations to ordinary players;
- support disabling scans and rewards independently.

World Atlas must not become an X-ray or protection bypass.

## 9. Explorer's Scope foundation

The Explorer's Scope is a controlled spyglass-based information tool. Planned capabilities include:
- identify visible mob type/name and health where permitted;
- estimate distance to visible targets;
- temporarily highlight visible hostile entities;
- provide contextual biome/structure hints and directional signals;
- support upgrades and unlocks through native progression.

Safety and fairness constraints:
- no unrestricted block X-ray;
- no locating hidden players or revealing protected player positions;
- no bypass of region visibility/protection rules;
- no persistent global entity tracking solely to power the scope;
- visibility and range are bounded and configurable;
- Java and Bedrock presentation differences must be tested.

## 10. Implementation batches

### Architecture Batch A — this document
- [x] Record the confirmed dual-world and gradual-replacement decisions.
- [x] Define world profiles, scope classes, feature ownership states and safety constraints.
- [x] Define candidate service boundaries and future Atlas/Scope requirements.
- [x] Review against current source/config and existing architecture documents.
- [x] Owner review before runtime implementation — dual-world and gradual-replacement decisions confirmed.

### Batch B — read-only inventory and scope audit
- [x] Inspect current plugin descriptor, configuration and available integration classes.
- [x] Record repository-visible legacy/reference plugins and historical integration findings.
- [x] Record data owners and conflict risks visible from current source.
- [x] Confirmed that actual MineKeep installed-plugin versions and real per-world/global scope remain unverified.
- [x] No plugin config or runtime changes.

See [Legacy Plugin Scope Audit](LEGACY_PLUGIN_SCOPE_AUDIT.md).

### Batch C — contracts and configuration design
- [x] Add immutable WorldProfile and FeatureOwnership models with SERVER, PROFILE, WORLD, PLAYER and EVENT scopes.
- [x] Add explicit world/profile/server provider resolution; missing ownership remains unresolved rather than guessed.
- [x] Add YAML parsing for profile definitions, world assignments and explicit provider rules.
- [x] Add safe packaged defaults: unassigned worlds fall back to legacy; no provider ownership is transferred.
- [x] Author tests for fallback, unknown profiles/providers, duplicate assignments/rules, scope validation, provider precedence, player UUID rules and YAML parsing.
- [ ] Run clean build and tests for the exact architecture branch (GitHub Actions currently fails before runner assignment; no compile/test result is available).
- [x] Load validated profiles during plugin startup; old config files without the new keys receive safe legacy defaults.
- [x] Expose current world profile and explicit ownership lookup to native code without caching stale world context.
- [x] Add an immutable per-player world context snapshot; callers request a fresh snapshot after world changes.
- [x] Add a stateless context resolver and tests for world travel, returning to the original world, respawn and reconnect.
- [x] Support canonical player UUIDs in player-scoped ownership rules.
- [x] Expose world profiles, player snapshots, and fail-closed provider guards through ModuleContext.
- [x] Add a fail-closed feature ownership service; native features remain off unless explicitly assigned to PLATINUM at the resolved scope.
- [x] Implement WORLD → PLAYER/EVENT → PROFILE → SERVER provider precedence and tests.
- [x] Add read-only `/platinum world` status for players and console.
- [x] No automatic provider switching.

### Batch D — one adapter proof of concept
- [x] Select ViaVersion as the first low-risk infrastructure observation adapter. A user-shared MineKeep console log previously reported ViaVersion 5.12.2; the full live plugin inventory is still not available through the current Termalin connection.
- [x] Add a provider-neutral, read-only adapter contract and Bukkit metadata lookup; no ViaVersion API dependency is introduced.
- [x] Add isolated detection for present, absent, disabled and failing adapters.
- [x] Wire the observation into startup logging; adapter failure is isolated and does not block core startup.
- [x] Keep the legacy protocol provider authoritative: no protocol settings, plugin configuration, listeners, rewards, player data or ownership are changed.
- [ ] Verify a clean build and startup on the target Paper server. GitHub Actions runner assignment is being skipped by Owner direction; no compile/test result is claimed.

### Batch E — dual-world staging proof
- [ ] Use a disposable staging server and copies/backups of worlds.
- [ ] Verify old world behaviour remains unchanged.
- [ ] Verify native features are restricted to the Platinum profile.
- [ ] Test teleport, respawn, reconnect, offline player and server restart transitions.
- [ ] Verify profile-scoped inventory/progression/economy isolation.
- [ ] No live MineKeep or existing-world changes.

### Batch F — Atlas and Scope vertical slices
- [x] Add a bounded, profile/world/player-isolated discovery journal with idempotent record results and a hard capacity ceiling.
- [x] Add conservative scan-budget policy (32 chunks/run, 2 chunks/tick, 250 ms/run) with force-loading explicitly prohibited.
- [x] Add visible-target inspection service with same-world, line-of-sight and range checks; player targets are never exposed.
- [x] Add the Explorer module and register it with the native module registry; player-facing features are opt-in and ownership-gated.
- [x] Author unit tests for idempotency, world/profile isolation, capacity handling and scan-budget enforcement.
- [x] Add bounded YAML persistence with atomic replacement, startup recovery and malformed-file preservation.
- [x] Add an incremental round-robin scheduler that processes only a snapshot of already-loaded chunks; per-tick, per-run and elapsed-time budgets are enforced.
- [x] Add a fail-closed protection boundary and wire the scheduler to Platinum-profile worlds with explicit `atlas.discovery` ownership only. The default protection gate denies every chunk, and no scan task is started.
- [ ] Connect a verified WorldGuard/protection adapter and add protected-region boundary tests before enabling scanning.
- [x] Add an explicit, bounded landmark catalogue (up to 500 configured points) and per-player proximity discovery records with durable persistence and duplicate suppression.
- [x] Add opt-in main-hand spyglass inspection for visible non-player living entities, with permission, range and cooldown checks. It remains disabled by default and still requires explicit `explorer.scope` ownership by Platinum.
- [x] Add `/atlas` as a personal journal for discoveries in the current world/profile, including the separate Atlas-points balance.
- [x] Add a durable, idempotent Atlas reward ledger with per-player/world/profile balances, atomic writes, capacity limits and restart recovery. Atlas points are not global currency or shared character XP.
- [x] Add persistent personal waypoints with per-player/world/profile isolation, 25-waypoint scope limit, strict name/coordinate validation, atomic writes, and `/atlas waypoint add|list|remove|compass` commands. Players can point their compass at a saved waypoint; waypoints never teleport players.
- [ ] Add automatic structure/landmark extraction after a verified protection adapter exists.
- [ ] Add Java/Bedrock presentation review and staging acceptance for the spyglass interaction.
- [ ] Test performance, permissions, Java/Bedrock and protected-region boundaries on a disposable staging server.

## 11. Acceptance gates

A batch is not complete because its document or classes exist. Each implementation batch requires:
- clean build and test output for the exact commit;
- focused unit/integration tests;
- startup and shutdown checks on the target Paper version;
- evidence for both world profiles;
- no duplicate provider or reward paths;
- data isolation and restart-recovery tests;
- clear known limitations and rollback notes;
- explicit Owner approval before any live action or provider ownership transfer.

## 12. Explicit non-goals

This architecture does not:
- merge or replace the Batch 6 compile-fix pull request;
- alter the current MineKeep server or its plugin directory;
- disable, remove, reconfigure or hijack any legacy plugin;
- migrate or edit the existing world;
- copy legacy plugin binaries or source into PlatinumBridge;
- promise that a server-global plugin can behave differently per world;
- replace LuckPerms, WorldGuard, CoreProtect, ViaVersion, Geyser/Floodgate or hosting infrastructure;
- activate World Atlas scans or Explorer's Scope gameplay;
- authorise a deployment, release, merge or data migration.

## 13. Next action

Batch C source implementation is retained with its clean build/test gate unverified by Owner direction. Batch D now contains a ViaVersion read-only observation proof of concept. Batch F now includes bounded per-player Atlas discovery records, atomic YAML persistence/recovery, a configurable landmark catalogue and proximity discovery, a separate durable Atlas-points reward ledger, a player journal and waypoint command set, persistent world-scoped personal waypoints, a round-robin loaded-chunk scheduler with time and tick budgets, a fail-closed protection boundary, and an opt-in spyglass inspection listener. The spyglass and landmark triggers are disabled by default and additionally require explicit Platinum feature ownership. Automatic chunk scanning remains inactive: no scheduled task is started and the default protection gate denies all chunks until a verified region-protection adapter is connected. Build/runtime verification remains outstanding. Batch E still requires a disposable dual-world staging proof. The full MineKeep plugin inventory and per-world/global scopes remain unverified. Do not change MineKeep, transfer feature ownership, merge or deploy.
